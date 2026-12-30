package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.FIELD;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.patchOf;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.put;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.sorcerer;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.DefenseMove;
import com.sorcery.epicfightsorcery.combat.defense.DefenseStep;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Held;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules.Situation;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.combat.special.TurnRound;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.registry.SpecialClips;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the special to the side out of a dodge ({@code combat/special/SideAfterDodge}): a dodge to the left or right, then the
 * special key with no direction, and the blow comes at once and at the enemy he has dodged.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AfterDodgeGameTests {
    private AfterDodgeGameTests() {}

    /** What was measured stands in the log of the check, also when the test passes. */
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int TICKS = SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE;
    private static final int NEVER = -1;
    /** In front of him before the dodge: as near as a zombie comes, and as far as a blow of it reaches. */
    private static final double[] AHEAD = {1.0, 1.6, 2.2};

    /**
     * @param move      what the key has begun
     * @param waited    ticks from the beginning of the dodge until the move began
     * @param hit       ticks from its beginning until the enemy was hurt
     * @param isSafe    something protected him while it played
     * @param stepped   blocks he went until then
     * @param behind    and how far he was behind the enemy then, on the line between the two
     * @param beside    and to the side of that line
     * @param looksPast degrees between the way his body has turned at the end and the enemy
     */
    private record Seen(Optional<SpecialMove> move, int waited, int hit, boolean isSafe, double stepped, double behind, double beside, double looksPast) {

        /** The Trickster has gone all the way round then, and the Brawler stands straight beside him, wherever that one stood. */
        private boolean isWhereItEnds() {
            return move.equals(Optional.of(SpecialMove.CHASE_ROUND)) ? Math.abs(behind - SpecialPaths.BEHIND_THE_ENEMY) < 0.25 && beside < 0.4
                : !move.equals(Optional.of(SpecialMove.LIVER_BLOW)) || Math.abs(behind) < 0.4 && Math.abs(beside - 0.95) < 0.3;
        }
    }

    /**
     * Dodges with the enemy straight ahead, and presses the key in every tick from so many ticks after the beginning of the dodge on.
     *
     * @param spoils changes something before the first press
     */
    private static Seen dodgeAndPress(GameTestHelper helper, FightingStyle style, boolean left, double ahead, int pressesFrom, Held held, Consumer<ServerPlayerPatch> spoils) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_after_dodge", style);
        TestPlayers.weighsLikeAPlayer(player);
        SpecialSlot.settle(player);
        ServerPlayerPatch patch = patchOf(helper, player);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SpecialCooldowns.clear(player);
        player.moveTo(FIELD.x, FIELD.y, FIELD.z, 0.0F, 0.0F);
        player.setOnGround(true);
        patch.setStamina(patch.getMaxStamina());
        patch.setModelYRot(0.0F, false);
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        patch.preTick();
        Mob enemy = put(helper, EntityType.ZOMBIE, ahead);
        enemy.setNoAi(true);
        enemy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        enemy.setHealth(400.0F);
        // Within one test the clock of the world stands still, and the moment after a dodge is counted by it.
        ServerLevelData clock = (ServerLevelData) helper.getLevel().getLevelData();
        long before = clock.getGameTime();
        AnimationAccessor<DefenseStep> dodge = SorceryDefense.of(style).step(left ? DefenseMove.LEFT : DefenseMove.RIGHT);
        patch.playAnimationSynchronized(dodge, 0.0F);
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        int began = NEVER;
        int hit = NEVER;
        boolean isSafe = false;
        Optional<SpecialMove> move = Optional.empty();
        Vec3 stood = player.position();
        double stepped = 0.0;
        double behind = 0.0;
        double beside = 0.0;
        for (int tick = 0; tick < TICKS && hit == NEVER; tick++) {
            clock.setGameTime(clock.getGameTime() + 1L);
            patch.preTick();
            if (patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof ActionAnimation clip) {
                traveller.go(patch, clip);
                isSafe |= began != NEVER && clip instanceof SpecialAnimation
                    && clip.getState(EntityState.ATTACK_RESULT, patch, patch.getAnimator().getPlayerFor(null).getElapsedTime()) != EntityState.ATTACK_RESULT.defaultValue();
            }
            SpecialMoves.tick(patch);
            if (enemy.getHealth() < enemy.getMaxHealth()) {
                hit = tick - began;
                stepped = player.position().subtract(stood).horizontalDistance();
                Vec3 line = enemy.position().subtract(stood).multiply(1.0, 0.0, 1.0).normalize();
                Vec3 past = player.position().subtract(enemy.position());
                behind = past.dot(line);
                beside = Math.abs(past.dot(new Vec3(-line.z, 0.0, line.x)));
            }
            if (began == NEVER && tick >= pressesFrom) {
                if (tick == pressesFrom) {
                    spoils.accept(patch);
                }
                if (ChaseGameTests.press(patch, held)) {
                    began = tick;
                    stood = player.position();
                    move = SpecialMoves.moveRunning(player);
                }
            }
        }
        clock.setGameTime(before);
        // The back kick sends him flying, and Base turns to where he is then.
        boolean flies = move.equals(Optional.of(SpecialMove.BACK_KICK));
        if (flies) {
            enemy.goalSelector.removeAllGoals(goal -> true);
            enemy.targetSelector.removeAllGoals(goal -> true);
            enemy.setNoAi(false);
        }
        for (int tick = 0; tick < TICKS && hit != NEVER && !TurnRound.hasTurned(patch); tick++) {
            if (flies) {
                EventHooks.fireEntityTickPre(enemy);
                enemy.tick();
                EventHooks.fireEntityTickPost(enemy);
            }
            patch.preTick();
            if (patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof ActionAnimation clip) {
                traveller.go(patch, clip);
            }
            SpecialMoves.tick(patch);
        }
        double looksPast = Math.abs(Mth.wrapDegrees(TurnRound.yawTo(player.position(), enemy.position()) - patch.getYRot()));
        enemy.discard();
        // To the end of the clip: out of the middle of it the next one of this stand-in would begin wrongly.
        for (int tick = 0; tick < TICKS; tick++) {
            patch.preTick();
            SpecialMoves.tick(patch);
        }
        DivergentFist.forgetAfterDeath(player);
        SpecialCooldowns.clear(player);
        player.moveTo(FIELD.x, FIELD.y, FIELD.z, 0.0F, 0.0F);
        SorceryPlayers.get(player).reset();
        return new Seen(move, began, hit, isSafe, stepped, behind, beside, looksPast);
    }

    /** The press in the dodge counts, he is not safe, and the blow meets whoever stood in front of him, near and far. */
    @GameTest(template = "empty")
    public static void theSpecialToThatSideComesAtOnceAndMeetsHim(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SeriesSpecialGameTests.floor(helper, Blocks.STONE);
        for (FightingStyle style : FightingStyle.values()) {
            for (boolean left : new boolean[] {true, false}) {
                Optional<SpecialMove> expected = SpecialRules.toTheSide(style);
                float free = SorceryDefense.of(style).step(left ? DefenseMove.LEFT : DefenseMove.RIGHT).get().free();
                // Up to the enemy and not through him. The Trickster and the Brawler go round him.
                boolean goesRound = expected.equals(Optional.of(SpecialMove.CHASE_ROUND)) || expected.equals(Optional.of(SpecialMove.LIVER_BLOW));
                double most = 1.0 + (goesRound ? SorceryConfig.SPECIAL.roundReach : SorceryConfig.SPECIAL.afterDodgeStep).get();
                for (double ahead : AHEAD) {
                    // The Brawler's way is in a track that a dedicated server does not load.
                    Seen seen = SpecialMoveGameTests.withItsWay(SpecialClips.sideOf(SpecialMove.LIVER_BLOW, left).kick(),
                        () -> dodgeAndPress(helper, style, left, ahead, 0, Held.NONE, patch -> { }));
                    LOGGER.info("{} dodges to the {}, a zombie {} blocks ahead: {}", style.id(), left ? "left" : "right", ahead, seen);
                    // With the blend into the dodge and the tick in which the state is worked out.
                    boolean atOnce = seen.waited != NEVER && seen.waited <= Math.ceil(free * 20.0F) + 3;
                    // The sweep sends him off to the side, so its turn is the drawing's; and whoever the back kick throws flies a little aside.
                    boolean isThere = seen.isWhereItEnds() && seen.looksPast < (style == FightingStyle.BRACED ? 30.0 : style == FightingStyle.DIVERGENT ? 15.0 : 10.0);
                    if (!seen.move.equals(expected) || !isThere || !atOnce || seen.hit == NEVER || seen.isSafe || seen.stepped > most) {
                        wrong.add(style.id() + " to the " + (left ? "left" : "right") + ", " + ahead + " ahead, expected " + expected + ": " + seen);
                    }
                }
            }
        }
        SeriesSpecialGameTests.floor(helper, Blocks.AIR);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Too late, with "back" or the key for the stance held, while it cools down and without stamina the key gives what it always gives. */
    @GameTest(template = "empty")
    public static void otherwiseTheKeyGivesWhatItAlwaysGives(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SeriesSpecialGameTests.floor(helper, Blocks.STONE);
        for (FightingStyle style : FightingStyle.values()) {
            SpecialMove side = SpecialRules.toTheSide(style).orElseThrow();
            Optional<SpecialMove> plain = SpecialRules.pick(style, Situation.STANDING);
            float free = SorceryDefense.of(style).step(DefenseMove.LEFT).get().free();
            int tooLate = Math.round((free + SorceryConfig.SPECIAL.afterDodgeSeconds.get().floatValue()) * 20.0F) + 3;
            Seen late = dodgeAndPress(helper, style, true, 1.6, tooLate, Held.NONE, patch -> { });
            Seen back = dodgeAndPress(helper, style, true, 1.6, 0, Held.BACK, patch -> { });
            Seen waits = dodgeAndPress(helper, style, true, 1.6, 0, Held.NONE, patch -> {
                if (side == SpecialMove.BACK_KICK) {
                    patch.setStamina(0.0F);
                } else {
                    SpecialCooldowns.begins(patch.getOriginal(), side);
                }
            });
            Seen sneaks = dodgeAndPress(helper, style, true, 1.6, 0, Held.SNEAK, patch -> { });
            // An empty bar is in the way of every special, a cooldown only of the one.
            Optional<SpecialMove> insteadOfIt = side == SpecialMove.BACK_KICK ? Optional.empty() : plain;
            Optional<SpecialMove> stance = SpecialRules.pick(style, Situation.STANDING, Held.SNEAK);
            if (!late.move.equals(plain) || !back.move.equals(plain) || !sneaks.move.equals(stance.equals(plain) ? Optional.of(side) : stance) || !waits.move.equals(insteadOfIt)) {
                wrong.add(style.id() + ": too late " + late.move + ", with back " + back.move + ", sneaking " + sneaks.move + ", while it waits " + waits.move);
            }
        }
        SeriesSpecialGameTests.floor(helper, Blocks.AIR);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
