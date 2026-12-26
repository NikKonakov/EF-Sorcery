package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.FIELD;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.ZOMBIE_WALKS;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.patchOf;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.put;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.sorcerer;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.special.ChaseRules.Held;
import com.sorcery.epicfightsorcery.special.ChaseState;
import com.sorcery.epicfightsorcery.special.SpecialCast;
import com.sorcery.epicfightsorcery.special.SpecialCooldown;
import com.sorcery.epicfightsorcery.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import com.sorcery.epicfightsorcery.special.SpecialRules;
import com.sorcery.epicfightsorcery.special.SpecialRules.Situation;
import com.sorcery.epicfightsorcery.special.SpecialSlot;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the movement keys from standing (the author, Dec 26): to the side every style has the move that the same key gives in its series, and
 * "back" gives the Brawler and the Powerhouse their counter. Nobody has been hit before it, so nobody is held.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NeutralKeyGameTests {
    private NeutralKeyGameTests() {}

    /** What was measured stands in the log of the check, also when the test passes. */
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int TICKS = SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE;
    /** As near as a zombie comes. */
    private static final double AT_ARMS_LENGTH = 1.0;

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

    /**
     * Every style, every movement key: the slot shows the move, the press begins it, and while it has to wait the same key gives the special without
     * a key. Nobody to go round, or no stamina for the roll, does the same.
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
                boolean needsOne = expected.equals(Optional.of(SpecialMove.CHASE_ROUND));
                Optional<SpecialMove> alone = SpecialMoves.moveShown(patch, held);
                Mob enemy = zombie(helper, 2.4);
                Optional<SpecialMove> shown = SpecialMoves.moveShown(patch, held);
                boolean pressed = ChaseGameTests.press(patch, held);
                Optional<SpecialMove> began = SpecialMoves.moveRunning(player);
                boolean waits = expected.filter(SpecialCooldown.MOVES::contains).isPresent();
                Optional<SpecialMove> again = SpecialMoves.moveShown(patch, held);
                boolean paid = expected.equals(Optional.of(SpecialMove.BACK_KICK));
                patch.setStamina(0.0F);
                Optional<SpecialMove> tired = SpecialMoves.moveShown(patch, held);
                if (!alone.equals(needsOne ? plain : expected) || !shown.equals(expected) || !pressed || !began.equals(expected)
                        || !again.equals(waits ? plain : expected) || !tired.equals(waits || paid ? plain : expected)) {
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
        boolean begun = !afterAHit && ChaseGameTests.press(patch, Held.BACK);
        if (afterAHit) {
            Mob enemy = zombie(helper, 1.2);
            patch.playAnimationInstantly(hit);
            for (int tick = 0; tick < TICKS && plays(patch, hit) && !begun; tick++) {
                patch.preTick();
                SpecialMoves.tick(patch);
                begun = enemy.getHealth() < enemy.getMaxHealth() && ChaseGameTests.press(patch, Held.BACK);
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

    /** The author, Dec 26: from neutral an empty wait costs him something, about half a second in which he is open. In the series it goes on as before. */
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

    /**
     * A zombie comes towards him, wherever he goes, and nothing holds it: the move for the side meets it all the same. From as near as it comes to as
     * far as a blow of it reaches; further away the Brawler's short hook comes before the zombie does.
     */
    @GameTest(template = "empty")
    public static void theMovesForTheSideMeetWhoeverWalksTowardsHim(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SeriesSpecialGameTests.floor(helper, Blocks.STONE);
        for (FightingStyle style : FightingStyle.values()) {
            for (Held held : new Held[] {Held.LEFT, Held.RIGHT}) {
                for (double ahead : new double[] {1.0, 1.6, 2.2}) {
                    ServerPlayerPatch patch = stands(helper, style);
                    ServerPlayer player = patch.getOriginal();
                    Mob enemy = zombie(helper, ahead);
                    boolean pressed = ChaseGameTests.press(patch, held);
                    Optional<SpecialMove> move = SpecialMoves.moveRunning(player);
                    SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
                    int hitAfter = 0;
                    double nearest = ahead;
                    for (int tick = 1; tick <= TICKS && hitAfter == 0; tick++) {
                        patch.preTick();
                        if (patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof ActionAnimation clip) {
                            traveller.go(patch, clip);
                        }
                        SpecialMoves.tick(patch);
                        Vec3 way = player.position().subtract(enemy.position()).multiply(1.0, 0.0, 1.0);
                        nearest = Math.min(nearest, way.length());
                        enemy.setOldPosAndRot();
                        hitAfter = enemy.getHealth() < enemy.getMaxHealth() ? tick : 0;
                        if (hitAfter == 0 && way.length() > AT_ARMS_LENGTH) {
                            enemy.setPos(enemy.position().add(way.normalize().scale(ZOMBIE_WALKS)));
                        }
                    }
                    LOGGER.info("{} with {} at somebody who comes from {} blocks: hit after {} ticks, nearest {}", move.map(SpecialMove::id).orElse("nothing"), held, ahead,
                        hitAfter, nearest);
                    if (!pressed || !move.equals(SpecialRules.pick(style, Situation.STANDING, held)) || hitAfter == 0) {
                        wrong.add(style + " with " + held + " at one from " + ahead + " blocks: " + move + ", hit after " + hitAfter + " ticks, nearest " + nearest);
                    }
                    enemy.discard();
                    leave(patch);
                }
            }
        }
        SeriesSpecialGameTests.floor(helper, Blocks.AIR);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
