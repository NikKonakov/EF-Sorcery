package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.FIELD;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.patchOf;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.put;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.sorcerer;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Held;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Opening;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.Chasing;
import com.sorcery.epicfightsorcery.combat.special.FollowUps;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the specials after which the series goes on ({@link FollowUps#extendsTheSeries}), whichever they are: a new row in that table is tested
 * here by itself. That the click for the next hit is kept so long is decided on the player's own client ({@code client/EarlyPunch}) and shows
 * only in the game; here is what it goes by.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SeriesSpecialGameTests {
    private SeriesSpecialGameTests() {}

    /** What was measured stands in the log of the check, also when the test passes. */
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int TICKS = SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE;
    private static final int NEVER = -1;
    private static final float TICK = 0.05F;
    private static final String NAME = "sorcery_test_series_special";

    /** The ordinary hit that would come next without the special, counted from 0. */
    private static final int WITHOUT = 2;

    /** @param held the movement key with which the special follows a hit before the last one */
    private record Case(FightingStyle style, Held held, SpecialMove move) {}

    private static List<Case> cases() {
        List<Case> cases = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            for (Held held : Held.values()) {
                FollowUps.of(style, Opening.COMBO, held).filter(move -> FollowUps.extendsTheSeries(move, Opening.COMBO))
                    .ifPresent(move -> cases.add(new Case(style, held, move)));
            }
        }
        return cases;
    }

    static void floor(GameTestHelper helper, Block block) {
        BlockPos under = BlockPos.containing(FIELD).below();
        BlockPos.betweenClosed(under.offset(-8, 0, -3), under.offset(8, 0, 6)).forEach(pos ->
            helper.getLevel().setBlockAndUpdate(pos, block.defaultBlockState()));
    }

    /**
     * @param opened the hit before it has landed and the key has given the special
     * @param landed the tick in which the special has hit, counted from its beginning
     * @param free   the tick in which the next hit may begin
     * @param silent ticks between the two in which nothing said that the series goes on; a click would be forgotten there
     * @param still  it was said in the tick in which he was free too
     * @param next   the ordinary hit that comes then, counted from 0
     */
    private record Seen(boolean opened, int landed, int free, int silent, boolean still, int next) {}

    /** @param anew how the switch {@link TestSwitch#SERIES_ANEW} stands; it is turned here, because a new stand-in has them all as usual */
    private static Seen play(GameTestHelper helper, Case one, boolean anew) {
        ServerPlayer player = sorcerer(helper, NAME, one.style);
        if (TestSwitch.SERIES_ANEW.isOn(player) != anew) {
            TestSwitch.SERIES_ANEW.flip(player);
        }
        ServerPlayerPatch patch = patchOf(helper, player);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SpecialSlot.settle(player);
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        patch.preTick();
        Mob zombie = put(helper, EntityType.ZOMBIE, 1.2);
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        zombie.setHealth(400.0F);
        AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(one.style).combo().getFirst();
        patch.playAnimationInstantly(hit);
        SkillContainer punches = patch.getSkill(SkillSlots.COMBO_ATTACKS);
        if (punches.getSkill() == null) {
            punches.setSkill(EpicFightSkills.COMBO_ATTACKS.get());
        }
        Optional<SpecialMove> began = Optional.empty();
        for (int tick = 0; tick < TICKS && plays(patch, hit) && began.isEmpty(); tick++) {
            patch.preTick();
            SpecialMoves.tick(patch);
            punches.getDataManager().setData(EpicFightSkillDataKeys.COMBO_COUNTER, WITHOUT);
            began = ChaseGameTests.press(patch, one.held) ? SpecialMoves.moveRunning(player) : began;
        }
        zombie.setPos(FIELD.add(0.0, 0.0, 1.2));
        float before = zombie.getHealth();
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        int landed = NEVER;
        int free = NEVER;
        int silent = 0;
        boolean still = false;
        for (int tick = 0; tick < 2 * TICKS && free == NEVER; tick++) {
            patch.preTick();
            if (patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof ActionAnimation clip) {
                traveller.go(patch, clip);
            }
            SpecialMoves.tick(patch);
            landed = landed == NEVER && zombie.getHealth() < before ? tick : landed;
            if (landed != NEVER) {
                boolean said = Chasing.isInASpecialOfTheSeries(patch);
                if (patch.getEntityState().canBasicAttack()) {
                    free = tick;
                    still = said;
                } else {
                    silent += said ? 0 : 1;
                }
            }
        }
        zombie.discard();
        int next = punches.getDataManager().getDataValue(EpicFightSkillDataKeys.COMBO_COUNTER);
        // To the end of the clip: out of the middle of it the next one of this stand-in would begin wrongly.
        for (int tick = 0; tick < TICKS; tick++) {
            patch.preTick();
            SpecialMoves.tick(patch);
        }
        boolean over = !Chasing.isInASpecialOfTheSeries(patch);
        DivergentFist.forgetAfterDeath(player);
        SpecialCooldowns.clear(player);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        player.moveTo(FIELD.x, FIELD.y, FIELD.z, 0.0F, 0.0F);
        SorceryPlayers.get(player).reset();
        return new Seen(began.equals(Optional.of(one.move)) && over, landed, free, silent, still, next);
    }

    /** With the switch off the series goes on where it was. */
    @GameTest(template = "empty")
    public static void withTheSwitchOffTheSeriesGoesOnWhereItWas(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        List<Case> cases = cases();
        floor(helper, Blocks.STONE);
        for (Case one : cases) {
            Seen seen = play(helper, one, false);
            if (!seen.opened || seen.landed == NEVER || seen.next != WITHOUT) {
                wrong.add(one + ": " + seen);
            }
        }
        floor(helper, Blocks.AIR);
        helper.assertTrue(!cases.isEmpty() && wrong.isEmpty(), cases.size() + " cases; " + String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * From the hit of the special until the next hit may begin, and in that moment, it is said that the series goes on. When the clip is over it is not.
     * The hit that comes then is the first one of the series.
     */
    @GameTest(template = "empty")
    public static void theClickForTheNextHitKnowsWhatItWaitsFor(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        List<Case> cases = cases();
        floor(helper, Blocks.STONE);
        for (Case one : cases) {
            Seen seen = play(helper, one, true);
            LOGGER.info("{} with {}: he is free {} s after its hit", one.move.id(), one.held, (seen.free - seen.landed) * TICK);
            if (!seen.opened || seen.landed == NEVER || seen.free <= seen.landed || seen.silent > 0 || !seen.still || seen.next != 0) {
                wrong.add(one + ": " + seen);
            }
        }
        floor(helper, Blocks.AIR);
        helper.assertTrue(!cases.isEmpty() && wrong.isEmpty(), cases.size() + " cases; " + String.join("; ", wrong));
        helper.succeed();
    }
}
