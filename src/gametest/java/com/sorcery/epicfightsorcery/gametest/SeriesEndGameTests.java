package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.RUNWAY;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.patchOf;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.runway;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.sorcerer;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.fist.SeriesEnd;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of what the last hit of a series costs ({@link SeriesEnd}, the author's wish). That a click made in it
 * begins nothing afterwards is decided on the player's own client ({@code client/EarlyPunch}) and shows only in the game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SeriesEndGameTests {
    private SeriesEndGameTests() {}

    /** What was measured stands in the log of the check, also when the test passes. */
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int TICKS = 60;
    private static final int LENGTH = 12;
    private static final float TICK = 0.05F;

    /**
     * @param landed   it has hurt somebody
     * @param free     seconds from the contact, or with nobody there from the opening of the hit window, until he can punch, dodge and walk
     * @param enemy    seconds from the contact until the enemy can act; 0 with nobody there
     * @param halfFree one of these was allowed before the others
     * @param special  the special that began before he was free, when the key was pressed in every tick
     */
    private record Seen(boolean landed, float free, float enemy, boolean halfFree, Optional<SpecialMove> special) {}

    private static void leave(ServerPlayer player) {
        DivergentFist.forgetAfterDeath(player);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SorceryPlayers.get(player).reset();
    }

    /** Plays the last hit of the style, at somebody or at nobody. @param presses he presses the special key in every tick */
    private static Seen lastHit(GameTestHelper helper, FightingStyle style, boolean atSomebody, boolean presses) {
        runway(helper, Blocks.STONE, LENGTH, null);
        ServerPlayer player = sorcerer(helper, "sorcery_test_series_end", style);
        ServerPlayerPatch patch = patchOf(helper, player);
        SpecialSlot.settle(player);
        player.setPos(RUNWAY);
        Mob enemy = atSomebody ? DropkickChaseGameTests.husk(helper, 1.1) : null;
        AnimationAccessor<ComboAttackAnimation> hit = SorceryStyleHits.of(style).combo().getLast();
        // Within one test the clock of the world stands still, and the hold on the enemy counts by it.
        ServerLevelData clock = (ServerLevelData) helper.getLevel().getLevelData();
        long now = clock.getGameTime();
        int struck = -1;
        int free = -1;
        int acts = -1;
        boolean halfFree = false;
        Optional<SpecialMove> special = Optional.empty();
        patch.preTick();
        patch.playAnimationInstantly(hit);
        for (int tick = 0; tick < TICKS && (free < 0 || enemy != null && acts < 0) && special.isEmpty(); tick++) {
            clock.setGameTime(clock.getGameTime() + 1L);
            float health = enemy == null ? 0.0F : enemy.getHealth();
            patch.preTick();
            SpecialMoves.tick(patch);
            boolean contact = enemy == null ? patch.getAnimator().getPlayerFor(null).getElapsedTime() >= hit.get().phases[0].preDelay
                : enemy.getHealth() < health;
            struck = struck < 0 && contact ? tick : struck;
            if (enemy != null) {
                DropkickChaseGameTests.tick(enemy);
                acts = acts < 0 && struck >= 0 && tick > struck && !TrainingDummy.isStunned(enemy) ? tick : acts;
            }
            EntityState state = patch.getEntityState();
            if (struck >= 0 && free < 0) {
                // Asked before the press: a special in the tick in which he is free again has waited.
                if (state.canBasicAttack() && state.canUseSkill() && !state.movementLocked() && !state.inaction()) {
                    free = tick;
                } else if (presses && ChaseGameTests.press(patch)) {
                    special = SpecialMoves.moveRunning(player);
                } else {
                    halfFree |= state.canBasicAttack() || state.canUseSkill() || !state.movementLocked() || !state.inaction();
                }
            }
        }
        if (enemy != null) {
            enemy.discard();
        }
        // To the end of the clip: out of the middle of it the next hit of this stand-in would meet nobody.
        for (int tick = 0; tick < 2 * TICKS; tick++) {
            patch.preTick();
            SpecialMoves.tick(patch);
        }
        leave(player);
        clock.setGameTime(now);
        runway(helper, Blocks.AIR, LENGTH, null);
        return new Seen(struck >= 0, (free - struck) * TICK, acts < 0 ? 0.0F : (acts - struck) * TICK, halfFree, special);
    }

    private static <T> T with(double endlag, Supplier<T> what) {
        double before = SorceryConfig.STYLE.seriesEndlagSeconds.get();
        SorceryConfig.STYLE.seriesEndlagSeconds.set(endlag);
        try {
            return what.get();
        } finally {
            SorceryConfig.STYLE.seriesEndlagSeconds.set(before);
        }
    }

    /**
     * After the last hit he can do nothing for as long as the setting says, and with nobody there just as long. Whoever was hit
     * is not free before him, so hitting is no mistake. At 0 he is free where he was before.
     */
    @GameTest(template = "empty")
    public static void theLastHitCostsHimAMomentButNotHisTurn(GameTestHelper helper) {
        double wanted = SorceryConfig.STYLE.seriesEndlagSeconds.get();
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            Seen without = with(0.0, () -> lastHit(helper, style, true, false));
            Seen landed = lastHit(helper, style, true, false);
            Seen missed = lastHit(helper, style, false, false);
            LOGGER.info("The last hit of {}, from the contact until he is free: {} s, before {} s, at nobody {} s; the enemy can act after {} s",
                style.id(), landed.free, without.free, missed.free, landed.enemy);
            float longer = landed.free - without.free;
            if (!without.landed || !landed.landed || landed.halfFree || missed.halfFree || Math.abs(longer - wanted) > 1.6F * TICK
                    || missed.free < landed.free - 1.6F * TICK || landed.enemy < landed.free) {
                wrong.add(style.id() + ": without " + without + ", landed " + landed + ", missed " + missed);
            }
        }
        helper.assertTrue(wanted > 0.0 && wrong.isEmpty(), wanted + " s wanted; " + String.join("; ", wrong));
        helper.succeed();
    }

    /** The special that follows a last hit that landed comes all the same, before he is free. After a miss the key gives nothing. */
    @GameTest(template = "empty")
    public static void onlyTheSpecialThatFollowsTheLastHitDoesNotWait(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            Seen landed = lastHit(helper, style, true, true);
            Seen missed = lastHit(helper, style, false, true);
            if (!landed.landed || landed.special.isEmpty() || missed.special.isPresent()) {
                wrong.add(style.id() + ": landed " + landed + ", missed " + missed);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Epic Fight, asked as its client asks, refuses a punch and a dodge in it, and gives both right after it. */
    @GameTest(template = "empty")
    public static void aPunchAndADodgeWait(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            for (boolean dodges : new boolean[] {false, true}) {
                ServerPlayer player = sorcerer(helper, "sorcery_test_series_waits", style);
                ServerPlayerPatch patch = patchOf(helper, player);
                SkillContainer slot = patch.getSkill(dodges ? SkillSlots.DODGE : SkillSlots.COMBO_ATTACKS);
                slot.setSkill(null);
                slot.setSkill(dodges ? EpicFightSkills.ROLL.get() : EpicFightSkills.COMBO_ATTACKS.get());
                patch.setStamina(patch.getMaxStamina());
                patch.toEpicFightMode(false);
                AnimationAccessor<ComboAttackAnimation> hit = SorceryStyleHits.of(style).combo().getLast();
                patch.preTick();
                patch.playAnimationInstantly(hit);
                int began = -1;
                int free = -1;
                for (int tick = 0; tick < TICKS && began < 0 && plays(patch, hit); tick++) {
                    patch.preTick();
                    free = free < 0 && patch.getEntityState().canBasicAttack() ? tick : free;
                    CompoundTag forward = new CompoundTag();
                    forward.putInt("direction", 0);
                    forward.putFloat("yRot", 0.0F);
                    began = slot.requestCasting(patch, dodges ? forward : new CompoundTag()) ? tick : -1;
                }
                if (began < 0 || began != free) {
                    wrong.add(style.id() + (dodges ? ", dodge" : ", punch") + ": began in tick " + began + ", free in tick " + free);
                }
                if (dodges) {
                    slot.setSkill(null);
                }
                for (int tick = 0; tick < 2 * TICKS; tick++) {
                    patch.preTick();
                }
                leave(player);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
