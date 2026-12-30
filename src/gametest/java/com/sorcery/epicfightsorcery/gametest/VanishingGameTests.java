package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Brawler's special out of a run with Focus: a sprinter's start, he is gone, and he comes out behind the first enemy ahead, where the uppercut and the
 * kick in the air follow by themselves. The two are tested in {@link BrawlerFormGameTests}; here it counts where he comes out and what it costs.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VanishingGameTests {

    private VanishingGameTests() {
    }

    private static final int LONG = 20;
    private static final float HEALTH = 400.0F;

    /** One vanishing, tick by tick. */
    private static final class Run {
        private final GameTestHelper helper;
        private final ServerPlayer player;
        private final ServerPlayerPatch patch;
        private final SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        private final List<Mob> mobs = new ArrayList<>();
        /** Where he was when he came out, and which way his body looked. */
        private Vec3 cameOut;
        private float looked;
        private boolean gone;
        private boolean uppercut;
        private boolean kicked;
        private boolean stopped;
        private boolean slid;
        private boolean hitWhileGone;
        /** How often the first one on his way has lost health. */
        private int blows;
        /** Whom he is after goes away while he is still in the start. */
        private boolean leavesInTheStart;
        private int openAtTheStart;
        private double lowest = SpecialMoveGameTests.RUNWAY.y;

        private Run(GameTestHelper helper, StyleStep step) {
            this.helper = helper;
            this.player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_vanishing", FightingStyle.STEP_IN);
            this.patch = SpecialMoveGameTests.patchOf(helper, player);
            DivergentFist.forgetAfterDeath(player);
            SorceryData data = SorceryPlayers.get(player);
            data.setStyleStep(step);
            data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
            data.setFocus(1.0F);
            player.setPos(SpecialMoveGameTests.RUNWAY);
            patch.setModelYRot(0.0F, false);
            patch.preTick();
        }

        /** Somebody on the way or beside it, who stands still. */
        private Mob with(EntityType<? extends Mob> type, double side, double ahead) {
            Mob mob = SpecialMoveGameTests.put(helper, type, 0.0);
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
            mob.setHealth(HEALTH);
            mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
            mob.setPos(SpecialMoveGameTests.RUNWAY.add(side, 0.0, ahead));
            mob.setOnGround(true);
            mobs.add(mob);
            return mob;
        }

        private Run play() {
            List<AnimationAccessor<? extends ActionAnimation>> clips = List.of(SorcerySpecials.SPRINT_START, SorcerySpecials.SPRINT_STOP,
                SorcerySpecials.SLIDE, SorcerySpecials.RISING_UPPERCUT, SorcerySpecials.AIR_KICK);
            SpecialMoves.start(patch, SpecialMove.SLIDE);
            for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE; tick++) {
                float health = mobs.isEmpty() ? 0.0F : mobs.getFirst().getHealth();
                patch.preTick();
                for (AnimationAccessor<? extends ActionAnimation> clip : clips) {
                    if (SpecialMoveGameTests.plays(patch, clip)) {
                        traveller.go(patch, clip.get());
                        break;
                    }
                }
                SpecialMoves.tick(patch);
                blows += !mobs.isEmpty() && mobs.getFirst().getHealth() < health ? 1 : 0;
                boolean safe = patch.getEntityState().attackResult(player.damageSources().generic()) != AttackResult.ResultType.SUCCESS;
                boolean goneNow = SpecialMoveGameTests.plays(patch, SorcerySpecials.SPRINT_GONE);
                gone |= goneNow;
                hitWhileGone |= goneNow && !safe;
                if (leavesInTheStart && SpecialMoveGameTests.plays(patch, SorcerySpecials.SPRINT_START)) {
                    mobs.forEach(Mob::discard);
                }
                openAtTheStart += SpecialMoveGameTests.plays(patch, SorcerySpecials.SPRINT_START) && !safe ? 1 : 0;
                stopped |= SpecialMoveGameTests.plays(patch, SorcerySpecials.SPRINT_STOP);
                slid |= SpecialMoveGameTests.plays(patch, SorcerySpecials.SLIDE);
                uppercut |= SpecialMoveGameTests.plays(patch, SorcerySpecials.RISING_UPPERCUT);
                kicked |= SpecialMoveGameTests.plays(patch, SorcerySpecials.AIR_KICK);
                if (cameOut == null && (SpecialMoveGameTests.plays(patch, SorcerySpecials.SPRINT_BEHIND) || stopped)) {
                    cameOut = player.position();
                    looked = Mth.wrapDegrees(patch.getYRot());
                    // As his own client turns the view to the enemy.
                    player.setYRot(patch.getYRot());
                }
                lowest = Math.min(lowest, player.getY());
                for (Mob mob : mobs) {
                    if (!mob.isRemoved()) {
                        EventHooks.fireEntityTickPre(mob);
                        mob.tick();
                        EventHooks.fireEntityTickPost(mob);
                    }
                }
            }
            return this;
        }

        /** Blocks ahead of the place where he began, when he came out. */
        private double came() {
            return cameOut == null ? Double.NaN : cameOut.z - SpecialMoveGameTests.RUNWAY.z;
        }

        private float focus() {
            return SorceryPlayers.get(player).getFocus();
        }

        private void leave() {
            mobs.forEach(Mob::discard);
            DivergentFist.forgetAfterDeath(player);
            player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
            SorceryPlayers.get(player).reset();
        }

        @Override
        public String toString() {
            return String.format(Locale.ROOT, "gone %s, came out %.2f ahead at %s looking %.0f, uppercut %s, kick %s, stopped %s, slid %s, "
                + "Focus %.2f, %d blows, open for %d ticks at the start, hit while gone %s", gone, came(), cameOut, looked, uppercut, kicked, stopped, slid, focus(), blows,
                openAtTheStart, hitWhileGone);
        }
    }

    private static void check(String what, boolean right, Run run, List<String> wrong) {
        if (!right) {
            wrong.add(what + ": " + run);
        }
        run.leave();
    }

    private static void succeed(GameTestHelper helper, List<String> wrong) {
        SpecialMoveGameTests.runway(helper, Blocks.AIR, LONG, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Near and far, and a little beside his way: he comes out behind the enemy, looks at the enemy, and the whole series follows with the Focus. */
    @GameTest(template = "empty")
    public static void heComesOutBehindTheFirstEnemyOnHisWay(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        List<String> wrong = new ArrayList<>();
        for (double away : new double[] {3.0, 7.0, 12.0}) {
            for (double side : new double[] {0.0, 0.7}) {
                Run run = new Run(helper, StyleStep.MASTERY);
                run.with(EntityType.HUSK, side, away);
                Mob next = run.with(EntityType.HUSK, side, Math.min(away + 4.0, 16.0));
                run.play();
                check("an enemy at " + away + ", " + side + " beside", run.gone && run.came() > away + 0.9 && run.came() < away + 2.2
                    && Math.abs(run.looked) > 120.0F && run.uppercut && run.kicked && !run.stopped && run.blows == 2
                    && TestPlayers.paid(run.focus(), 3) && !run.slid, run, wrong);
                if (next.getHealth() < HEALTH) {
                    wrong.add("the one behind was hit too");
                }
            }
        }
        succeed(helper, wrong);
    }

    /** With nobody ahead whom he could come out behind it is the slide, and nothing is taken. */
    @GameTest(template = "empty")
    public static void withNobodyThereItIsTheSlide(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        List<String> wrong = new ArrayList<>();
        Run alone = new Run(helper, StyleStep.MASTERY).play();
        check("nobody", alone.slid && !alone.gone && alone.focus() > 0.999F, alone, wrong);
        Run beside = new Run(helper, StyleStep.MASTERY);
        beside.with(EntityType.HUSK, 2.5, 7.0);
        beside.play();
        check("an enemy beside the way", beside.slid && !beside.gone && beside.focus() > 0.999F, beside, wrong);
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, 9);
        Run wall = new Run(helper, StyleStep.MASTERY);
        wall.with(EntityType.HUSK, 0.0, 11.0);
        wall.play();
        check("an enemy behind a wall", wall.slid && !wall.gone && wall.focus() > 0.999F, wall, wrong);
        SpecialMoveGameTests.runway(helper, Blocks.AIR, LONG, 9);
        succeed(helper, wrong);
    }

    /** Whom he was after is gone when he has run: he brakes and stands, and nothing is taken. */
    @GameTest(template = "empty")
    public static void whenTheEnemyIsGoneHeBrakes(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        List<String> wrong = new ArrayList<>();
        Run run = new Run(helper, StyleStep.MASTERY);
        run.with(EntityType.HUSK, 0.0, 9.0);
        run.leavesInTheStart = true;
        run.play();
        check("an enemy who leaves", run.stopped && !run.gone && !run.uppercut && run.focus() > 0.999F, run, wrong);
        succeed(helper, wrong);
    }

    /** Nothing holds a golem or throws it into the air, so there it is the slide with the late second impact. */
    @GameTest(template = "empty")
    public static void againstAGolemItIsTheSlideWithTheLateImpact(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        List<String> wrong = new ArrayList<>();
        Run run = new Run(helper, StyleStep.MASTERY);
        // One who is angry with him: any other is no enemy, and the run would not look at him at all.
        run.with(EntityType.IRON_GOLEM, 0.0, 6.0).setTarget(run.player);
        run.play();
        int impacts = DivergentFist.waiting(run.player);
        check(impacts + " late impacts", run.slid && !run.gone && impacts == 1 && TestPlayers.paid(run.focus(), 1), run, wrong);
        succeed(helper, wrong);
    }

    /** With a wall at the enemy's back there is no room behind: he comes out beside or in front, never in the wall, and the uppercut follows. */
    @GameTest(template = "empty")
    public static void withNoRoomBehindTheEnemyHeComesOutBeside(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, 9);
        Run run = new Run(helper, StyleStep.MASTERY);
        Mob enemy = run.with(EntityType.HUSK, 0.0, 8.0);
        run.play();
        check("an enemy at a wall", run.gone && run.uppercut && !run.stopped && run.came() < 8.25 && enemy.getHealth() < HEALTH, run, wrong);
        SpecialMoveGameTests.runway(helper, Blocks.AIR, LONG, 9);
        succeed(helper, wrong);
    }

    /** Before Mastery it is the slide. And only while he is gone no blow finds him: in the crouch it is his risk. */
    @GameTest(template = "empty")
    public static void itTakesMasteryAndTheStartIsOpen(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        List<String> wrong = new ArrayList<>();
        Run plain = new Run(helper, StyleStep.RHYTHM);
        plain.with(EntityType.HUSK, 0.0, 9.0);
        plain.play();
        check("before Mastery", plain.slid && !plain.gone && plain.focus() > 0.999F, plain, wrong);
        Run run = new Run(helper, StyleStep.MASTERY);
        run.with(EntityType.HUSK, 0.0, 9.0);
        run.play();
        check("the start", run.openAtTheStart > 10 && run.gone && !run.hitWhileGone, run, wrong);
        succeed(helper, wrong);
    }
}
