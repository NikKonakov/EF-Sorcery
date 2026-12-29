package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.RUNWAY;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.patchOf;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.runway;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.sorcerer;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.guard.CeGuardSkill;
import com.sorcery.epicfightsorcery.combat.guard.SorcererSkills;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.SpecialEffects;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Powerhouse's dropkick breaks a block, he runs after the enemy by himself and strikes from above; and all the
 * cases in which he does not ({@code combat/special/RunsAfter}). The player and the enemy both move, as in the game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DropkickChaseGameTests {
    private DropkickChaseGameTests() {}

    /** What was measured stands in the log of the check, also when the test passes. */
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int TICKS = 130;
    private static final int LENGTH = 24;
    /** Blocks between the two at the press. */
    private static final double AWAY = 4.0;

    /** What the enemy does against the kick. */
    private enum Guard { NONE, SHIELD, HOLDS }

    /** What happens after the kick. */
    private enum Meanwhile {
        NOTHING,
        /** A wall, or a hole three blocks deep, comes between the two while he rolls. */
        WALL, HOLE,
        /** The enemy is far off when the run would begin. */
        FAR,
        /** He dies in the run; he is put aside while the Powerhouse raises his fists; he steps a little aside at the beginning. */
        DIES, GONE, STEPS_ASIDE,
        /** A wall stands behind the enemy from the beginning, so that a kick does not throw him far away. */
        BACK_TO_A_WALL
    }

    /**
     * What came of it.
     *
     * @param blows     how often the enemy lost health
     * @param between   ticks from the first blow to the second
     * @param went      how far the enemy was from his place at the second blow, or at the end
     * @param gap       blocks between the two at the second blow
     * @param heldGaps  ticks between the two blows in which the enemy could act or block
     * @param besides   what somebody lost who stood 1.6 blocks beside the enemy at the second blow
     * @param lookedPast degrees between his look and the enemy at the second blow
     */
    private record Seen(boolean ran, boolean missed, int blows, int between, double went, double gap, int heldGaps, boolean fell, float besides,
                        double lookedPast, List<String> run) {}

    static Mob husk(GameTestHelper helper, double ahead) {
        Mob husk = SpecialMoveGameTests.put(helper, EntityType.HUSK, 0.0);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        husk.setHealth(400.0F);
        husk.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        // Nor does he look round: a shield only stops what comes from where he looks.
        husk.goalSelector.removeAllGoals(goal -> true);
        husk.targetSelector.removeAllGoals(goal -> true);
        husk.setPos(RUNWAY.add(0.0, 0.0, ahead));
        // He stands still: how fast somebody goes is asked from where he was a tick ago.
        husk.setOldPosAndRot();
        husk.setOnGround(true);
        return husk;
    }

    static void tick(Mob mob) {
        // As the level does before every tick: how fast he staggers is asked from where he was.
        mob.setOldPosAndRot();
        EventHooks.fireEntityTickPre(mob);
        mob.tick();
        EventHooks.fireEntityTickPost(mob);
    }

    /** He stands so far ahead on the runway and holds a shield against whoever comes from its beginning. */
    static void raisesAShield(GameTestHelper helper, Mob enemy, double ahead) {
        enemy.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        enemy.startUsingItem(InteractionHand.OFF_HAND);
        for (int tick = 0; tick < 6; tick++) {
            enemy.tick();
        }
        enemy.setPos(RUNWAY.add(0.0, 0.0, ahead));
        enemy.setDeltaMovement(Vec3.ZERO);
        enemy.setYRot(180.0F);
        enemy.setYHeadRot(180.0F);
        helper.assertTrue(enemy.isBlocking(), "the husk does not hold its shield up");
    }

    private static Seen kick(GameTestHelper helper, Guard guard, Meanwhile meanwhile) {
        runway(helper, Blocks.STONE, LENGTH, null);
        ServerPlayer player = sorcerer(helper, "sorcery_test_dropkick_chase", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        player.setPos(RUNWAY);
        Mob enemy = husk(helper, AWAY);
        Mob other = husk(helper, -1.9);
        if (meanwhile == Meanwhile.BACK_TO_A_WALL) {
            row(helper, (int) AWAY + 2, 1, 3, true);
        }
        if (guard == Guard.SHIELD) {
            raisesAShield(helper, enemy, AWAY);
        } else if (guard == Guard.HOLDS) {
            SpecialMoveGameTests.blocksEverything(enemy);
        }
        patch.preTick();
        SpecialMoves.start(patch, SpecialMove.DROPKICK);
        Seen seen = SpecialMoveGameTests.withItsWays(SorcerySpecials.DROPKICK, SpecialPhases.DROPKICK,
            () -> play(helper, patch, enemy, other, meanwhile));
        enemy.discard();
        other.discard();
        SorceryPlayers.get(player).reset();
        runway(helper, Blocks.AIR, LENGTH, null);
        for (int ahead = 0; ahead <= LENGTH; ahead++) {
            row(helper, ahead, 1, 3, false);
        }
        return seen;
    }

    /** One row across the runway, from a height to a height over its floor. */
    private static void row(GameTestHelper helper, int ahead, int from, int to, boolean stone) {
        BlockPos start = BlockPos.containing(RUNWAY).below();
        for (int side = -2; side <= 2; side++) {
            for (int up = from; up <= to; up++) {
                helper.getLevel().setBlockAndUpdate(start.offset(side, up, ahead), (stone ? Blocks.STONE : Blocks.AIR).defaultBlockState());
            }
        }
    }

    private static Seen play(GameTestHelper helper, ServerPlayerPatch patch, Mob enemy, Mob other, Meanwhile meanwhile) {
        ServerPlayer player = patch.getOriginal();
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        List<String> run = new ArrayList<>();
        boolean ran = false;
        boolean missed = false;
        boolean fell = false;
        boolean happened = false;
        int blows = 0;
        int firstBlow = -1;
        int between = -1;
        int heldGaps = 0;
        double gap = -1.0;
        double lookedPast = -1.0;
        double went = 0.0;
        for (int tick = 0; tick < TICKS; tick++) {
            float health = enemy.getHealth();
            patch.preTick();
            if (playing.getRealAnimation().get() instanceof ActionAnimation clip && SpecialMoves.isUnderWay(player)) {
                traveller.go(patch, clip);
            }
            SpecialMoves.tick(patch);
            if (enemy.isAlive() && enemy.getHealth() < health) {
                blows++;
                if (blows == 1) {
                    firstBlow = tick;
                } else {
                    between = tick - firstBlow;
                    gap = enemy.position().subtract(player.position()).horizontalDistance();
                    fell = Stuns.isKnockedDown(enemy);
                    Vec3 way = enemy.position().subtract(player.position());
                    lookedPast = Math.abs(Mth.wrapDegrees(Math.toDegrees(Math.atan2(-way.x, way.z)) - patch.getYRot()));
                }
            }
            float time = playing.getElapsedTime();
            boolean kicks = SpecialMoveGameTests.runsWith(patch, SorcerySpecials.DROPKICK, SpecialPhases.DROPKICK);
            boolean runs = plays(patch, SorcerySpecials.DROPKICK_CHASE);
            ran |= runs;
            missed |= plays(patch, SorcerySpecials.DROPKICK_CHASE_MISS);
            if (runs && blows == 1) {
                run.add(String.format(Locale.ROOT, "%.2f: %.1f/%.1f", time, player.getZ() - RUNWAY.z, enemy.getZ() - RUNWAY.z));
            }
            if (!happened) {
                int ahead = (int) Math.round(player.getZ() - RUNWAY.z) + 2;
                switch (meanwhile) {
                    case WALL -> {
                        if (happened = kicks && time > 1.90F) {
                            row(helper, ahead, 1, 3, true);
                        }
                    }
                    case HOLE -> {
                        if (happened = kicks && time > 1.90F) {
                            row(helper, ahead, 0, 0, false);
                            row(helper, ahead + 1, 0, 0, false);
                        }
                    }
                    case FAR -> {
                        if (happened = kicks && time > 1.95F) {
                            enemy.setPos(player.position().add(0.0, 0.0, 9.0));
                            enemy.setDeltaMovement(Vec3.ZERO);
                        }
                    }
                    case DIES -> {
                        if (happened = runs && time > 0.30F) {
                            enemy.setHealth(0.0F);
                        }
                    }
                    case GONE -> {
                        if (happened = runs && time > 0.72F) {
                            enemy.setPos(enemy.position().add(0.0, 0.0, 5.0));
                        }
                    }
                    case STEPS_ASIDE -> {
                        if (happened = runs && time > 0.10F) {
                            enemy.setPos(enemy.position().add(1.8, 0.0, 0.0));
                        }
                    }
                    case NOTHING, BACK_TO_A_WALL -> { }
                }
            }
            if (runs && time > 0.80F && blows == 1 && meanwhile == Meanwhile.NOTHING) {
                other.setPos(enemy.position().add(1.6, 0.0, 0.0));
            }
            if (enemy.isAlive()) {
                tick(enemy);
            }
            if (ran && blows == 1 && !missed && meanwhile == Meanwhile.NOTHING && (!TrainingDummy.isStunned(enemy) || enemy.isBlocking())) {
                heldGaps++;
            }
            if (blows < 2) {
                went = enemy.getZ() - RUNWAY.z - AWAY;
            }
        }
        return new Seen(ran, missed, blows, between, went, gap, heldGaps, fell, other.getMaxHealth() - other.getHealth(), lookedPast, run);
    }

    /** The whole of it: he staggers far back on his feet, the Powerhouse is there before he stands firmly again, and he lies. Whoever stands beside feels it less. */
    @GameTest(template = "empty")
    public static void theDropkickThatBreaksABlockIsFollowedByARunAndABlow(GameTestHelper helper) {
        Seen seen = kick(helper, Guard.SHIELD, Meanwhile.NOTHING);
        LOGGER.info("The dropkick through a block: {}", seen);
        helper.assertTrue(seen.ran && !seen.missed && seen.blows == 2 && seen.fell, "no second blow: " + seen);
        // A mob is held until the blow comes. A player only staggers for the time in the config, and he must not be free before it either.
        float staggers = SorceryConfig.SPECIAL.brokenBlockSeconds(SpecialHit.DROPKICK) * 20.0F;
        helper.assertTrue(seen.between >= 34 && seen.between < staggers, "the second blow comes too early or too late: " + seen);
        helper.assertTrue(seen.went > 6.5 && seen.went < 10.5, "he staggers too far or not far enough: " + seen);
        helper.assertTrue(seen.gap > 0.6 && seen.gap < 1.9, "Todo is not in front of him: " + seen);
        helper.assertTrue(seen.heldGaps == 0, "he can act or block before the second blow: " + seen);
        helper.assertTrue(seen.besides > 0.5F && seen.besides < 5.0F, "whoever stands beside: " + seen);
        helper.succeed();
    }

    /** He steps aside: the Powerhouse turns after him and strikes all the same. */
    @GameTest(template = "empty")
    public static void heTurnsAfterAnEnemyWhoStepsAside(GameTestHelper helper) {
        Seen seen = kick(helper, Guard.SHIELD, Meanwhile.STEPS_ASIDE);
        helper.assertTrue(seen.ran && !seen.missed && seen.blows == 2, seen.toString());
        helper.assertTrue(seen.lookedPast < 20.0, "he strikes past him: " + seen);
        helper.succeed();
    }

    /** The block holds, or there is none: nothing follows, also when a wall keeps the enemy as near as one whose block breaks. */
    @GameTest(template = "empty")
    public static void withoutABrokenBlockNothingFollowsTheDropkick(GameTestHelper helper) {
        Seen thrown = kick(helper, Guard.NONE, Meanwhile.NOTHING);
        Seen stays = kick(helper, Guard.NONE, Meanwhile.BACK_TO_A_WALL);
        Seen held = kick(helper, Guard.HOLDS, Meanwhile.NOTHING);
        helper.assertTrue(!thrown.ran && thrown.blows == 1 && thrown.went > 4.0, "no block: " + thrown);
        helper.assertTrue(!stays.ran && stays.blows == 1 && stays.went < 2.5, "no block, and a wall behind him: " + stays);
        helper.assertTrue(!held.ran && held.blows == 0, "the block held: " + held);
        helper.succeed();
    }

    /** A wall or a hole in between, or an enemy too far away: he ends the roll as after every dropkick. */
    @GameTest(template = "empty")
    public static void heDoesNotRunWhereHeCannotGetTo(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Meanwhile meanwhile : List.of(Meanwhile.WALL, Meanwhile.HOLE, Meanwhile.FAR)) {
            Seen seen = kick(helper, Guard.SHIELD, meanwhile);
            if (seen.ran || seen.blows != 1) {
                wrong.add(meanwhile + ": " + seen);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The enemy dies in the run, or he is gone when the fists are up: he runs on all the same, and they hit the floor (a second part always plays). */
    @GameTest(template = "empty")
    public static void theRunPlaysToItsEndAlsoWithNobodyThere(GameTestHelper helper) {
        Seen dies = kick(helper, Guard.SHIELD, Meanwhile.DIES);
        Seen gone = kick(helper, Guard.SHIELD, Meanwhile.GONE);
        helper.assertTrue(dies.ran && dies.missed && dies.blows == 1, "he died: " + dies);
        helper.assertTrue(gone.ran && gone.missed && gone.blows == 1, "he was gone: " + gone);
        helper.succeed();
    }

    /** A player's guard goes down too, and he staggers on his feet. A stand-in cannot be hit, so only that part is played. */
    @GameTest(template = "empty")
    public static void aPlayerWhoseGuardTheDropkickBreaksStaggers(GameTestHelper helper) {
        ServerPlayer blocker = sorcerer(helper, "sorcery_test_guard_staggers", FightingStyle.DIVERGENT);
        ServerPlayerPatch guard = patchOf(helper, blocker);
        SorceryPlayers.get(blocker).unlockCeStep(CeStep.CE_GUARD);
        SorcererSkills.settle(blocker);
        blocker.getAbilities().invulnerable = false;
        guard.toEpicFightMode(false);
        guard.preTick();
        CeGuardSkill.announce(blocker, true);
        boolean up = guard.getSkill(SkillSlots.GUARD).requestHold(guard, null) && guard.isHoldingAny();
        SpecialEffects.staysOnTheSpot(blocker, SpecialHit.DROPKICK);
        guard.preTick();
        boolean holds = guard.isHoldingAny();
        boolean staggers = plays(guard, SorcerySpecials.STAGGERED);
        SorceryPlayers.get(blocker).reset();
        SorcererSkills.settle(blocker);
        helper.assertTrue(up && !holds && staggers, "guard up before: " + up + ", after: " + holds + ", he staggers: " + staggers);
        helper.succeed();
    }
}
