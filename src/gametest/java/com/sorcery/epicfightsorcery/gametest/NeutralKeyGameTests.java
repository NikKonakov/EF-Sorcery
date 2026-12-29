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
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldown;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules.Situation;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the movement keys from standing: "sneak" gives Base, the Brawler and the Powerhouse their counter, and
 * "back" and a side key give everybody the special without a key.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NeutralKeyGameTests {
    private NeutralKeyGameTests() {}

    /** What was measured stands in the log of the check, also when the test passes. */
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int TICKS = SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE;

    /** He stands on the field, and nothing has happened yet. */
    private static ServerPlayerPatch stands(GameTestHelper helper, FightingStyle style) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_neutral_key", style);
        TestPlayers.weighsLikeAPlayer(player);
        ServerPlayerPatch patch = patchOf(helper, player);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SpecialCooldowns.clear(player);
        SpecialSlot.settle(player);
        patch.setStamina(patch.getMaxStamina());
        patch.setModelYRot(0.0F, false);
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        patch.preTick();
        return patch;
    }

    private static void leave(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        player.moveTo(FIELD.x, FIELD.y, FIELD.z, 0.0F, 0.0F);
        // To the end of the clip: out of the middle of it the next one of this stand-in would begin wrongly.
        for (int tick = 0; tick < TICKS; tick++) {
            patch.preTick();
            SpecialMoves.tick(patch);
        }
        DivergentFist.forgetAfterDeath(player);
        SpecialCooldowns.clear(player);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        player.moveTo(FIELD.x, FIELD.y, FIELD.z, 0.0F, 0.0F);
        SorceryPlayers.get(player).reset();
    }

    private static Mob zombie(GameTestHelper helper, double ahead) {
        Mob zombie = put(helper, EntityType.ZOMBIE, ahead);
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        zombie.setHealth(400.0F);
        return zombie;
    }

    /** The three that wait for a blow. */
    private static Optional<SpecialMove> theirs(FightingStyle style, Held held) {
        return held != Held.SNEAK ? Optional.empty() : switch (style) {
            case STEP_IN -> Optional.of(SpecialMove.COUNTER_BARRAGE);
            case BRACED -> Optional.of(SpecialMove.BRACE_ANSWER);
            case DIVERGENT -> Optional.of(SpecialMove.ANSWER_STANCE);
            case FOLDING -> Optional.empty();
        };
    }

    /**
     * Every style, every movement key: the slot shows the move, the press begins it, and while it has to wait the same key gives the special without
     * a key. Only "sneak" has a move of its own, in three styles: whoever walks round his enemy or away from him gets the special he always has.
     */
    @GameTest(template = "empty")
    public static void aKeyHasItsMoveFromStandingAndIsNeverADeadKey(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SeriesSpecialGameTests.floor(helper, Blocks.STONE);
        for (FightingStyle style : FightingStyle.values()) {
            for (Held held : Held.values()) {
                Optional<SpecialMove> expected = SpecialRules.pick(style, Situation.STANDING, held);
                Optional<SpecialMove> plain = SpecialRules.pick(style, Situation.STANDING);
                ServerPlayerPatch patch = stands(helper, style);
                ServerPlayer player = patch.getOriginal();
                Optional<SpecialMove> alone = SpecialPress.moveShown(patch, held);
                Mob enemy = zombie(helper, 2.4);
                Optional<SpecialMove> shown = SpecialPress.moveShown(patch, held);
                boolean pressed = ChaseGameTests.press(patch, held);
                Optional<SpecialMove> began = SpecialMoves.moveRunning(player);
                boolean waits = expected.filter(SpecialCooldown::rests).isPresent();
                Optional<SpecialMove> again = SpecialPress.moveShown(patch, held);
                patch.setStamina(0.0F);
                Optional<SpecialMove> tired = SpecialPress.moveShown(patch, held);
                if (!alone.equals(expected) || !expected.equals(theirs(style, held).or(() -> plain)) || !shown.equals(expected) || !pressed || !began.equals(expected)
                        || !again.equals(waits ? plain : expected) || !tired.equals(waits ? plain : expected)) {
                    wrong.add(style + " with " + held + ", expected " + expected + ": with nobody there " + alone + ", shown " + shown + ", pressed " + pressed + ", began "
                        + began + ", right after it " + again + ", without stamina " + tired);
                }
                enemy.discard();
                patch.setStamina(patch.getMaxStamina());
                leave(patch);
            }
        }
        SeriesSpecialGameTests.floor(helper, Blocks.AIR);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Nobody strikes at the Powerhouse. @param afterAHit he has hit somebody before it @return ticks from the press until he may do something else, 0 = the press gave no stand */
    private static int ticksOfTheStand(GameTestHelper helper, boolean afterAHit) {
        ServerPlayerPatch patch = stands(helper, FightingStyle.BRACED);
        AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.BRACED).combo().getFirst();
        boolean begun = !afterAHit && ChaseGameTests.press(patch, Held.SNEAK);
        if (afterAHit) {
            Mob enemy = zombie(helper, 1.2);
            patch.playAnimationInstantly(hit);
            for (int tick = 0; tick < TICKS && plays(patch, hit) && !begun; tick++) {
                patch.preTick();
                SpecialMoves.tick(patch);
                begun = enemy.getHealth() < enemy.getMaxHealth() && ChaseGameTests.press(patch, Held.SNEAK);
            }
            enemy.discard();
        }
        int ticks = 0;
        boolean stands = begun && SpecialMoves.moveRunning(patch.getOriginal()).equals(Optional.of(SpecialMove.BRACE_ANSWER));
        for (boolean free = false; stands && !free && ticks < TICKS; ticks++) {
            patch.preTick();
            SpecialMoves.tick(patch);
            free = !plays(patch, SorcerySpecials.BRACE) || patch.getEntityState().canUseSkill();
        }
        leave(patch);
        return stands ? ticks : 0;
    }

    /** From neutral an empty wait costs him something, about half a second in which he is open. In the series it goes on as before. */
    @GameTest(template = "empty")
    public static void anEmptyWaitFromNeutralLeavesThePowerhouseOpen(GameTestHelper helper) {
        int inTheSeries = ticksOfTheStand(helper, true);
        int fromNeutral = ticksOfTheStand(helper, false);
        LOGGER.info("The Powerhouse waits for a blow that never comes: free after {} ticks in the series, {} from neutral", inTheSeries, fromNeutral);
        // A quarter of a second against half a second.
        helper.assertTrue(inTheSeries > 0 && fromNeutral - inTheSeries >= 3 && fromNeutral - inTheSeries <= 7,
            "free after " + inTheSeries + " ticks in the series, " + fromNeutral + " from neutral");
        helper.succeed();
    }
}
