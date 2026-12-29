package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.flash.FlashHold;
import com.sorcery.epicfightsorcery.combat.flash.FlashModel;
import com.sorcery.epicfightsorcery.combat.flash.FlashTuning;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The other answer of the Brawler's stance with Focus: he lets a shot go past, is gone, and comes out behind whoever shot with a far lunge. What a blow
 * from close by sets off is in {@code CounterGameTests}.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShotAnswerGameTests {

    private ShotAnswerGameTests() {
    }

    private static final int LONG = 20;
    private static final float HEALTH = 200.0F;
    /** In the stance, while it listens. */
    private static final float LISTENS = 0.40F;

    /** One stance and one shot at it, tick by tick. */
    private static final class Run {
        private final GameTestHelper helper;
        private final ServerPlayer player;
        private final ServerPlayerPatch patch;
        private final SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        @Nullable
        private Mob shooter;
        @Nullable
        private Arrow arrow;
        /** The shot comes only after so many ticks. */
        private int shotAfter;
        private boolean slipped;
        private boolean gone;
        private boolean lunged;
        /** The blow of a Black Flash in place of the lunge. */
        private boolean hooked;
        private boolean wasABlackFlash;
        private boolean wasHit;
        private Vec3 cameOut = Vec3.ZERO;
        private float gaugeLeft;
        /** Ticks between the moment he has come out and his blow, and in how many of them something could have broken it off. */
        private int onHisWay;
        private int couldBeStopped;

        private Run(GameTestHelper helper, StyleStep step) {
            this.helper = helper;
            this.player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_shot", FightingStyle.STEP_IN);
            this.patch = SpecialMoveGameTests.patchOf(helper, player);
            // A stand-in cannot be hurt for real, but what is asked before the damage is asked all the same.
            player.getAbilities().invulnerable = false;
            DivergentFist.forgetAfterDeath(player);
            SorceryData data = SorceryPlayers.get(player);
            data.setStyleStep(step);
            data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
            data.setFocus(1.0F);
            player.setPos(SpecialMoveGameTests.RUNWAY);
            patch.setModelYRot(0.0F, false);
            patch.preTick();
        }

        private Run shooterAt(double ahead, double up) {
            shooter = SpecialMoveGameTests.put(helper, EntityType.HUSK, 0.0);
            shooter.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
            shooter.setHealth(HEALTH);
            shooter.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
            shooter.setPos(SpecialMoveGameTests.RUNWAY.add(0.0, up, ahead));
            shooter.setNoGravity(up > 0.0 || ahead > LONG);
            shooter.setOnGround(up == 0.0);
            return this;
        }

        /** The stance, and as soon as it listens the shot: an arrow that is there at once, or one that flies at him from this far away. */
        private Run play(double fliesFrom) {
            return SpecialMoveGameTests.withItsWay(SorcerySpecials.COUNTER_LUNGE, () -> plays(fliesFrom));
        }

        private Run plays(double fliesFrom) {
            arrow = EntityType.ARROW.create(helper.getLevel());
            helper.assertTrue(arrow != null, "no arrow could be made");
            arrow.setOwner(shooter);
            arrow.setPos(SpecialMoveGameTests.RUNWAY.add(0.0, 1.2, Math.abs(fliesFrom)));
            arrow.setNoGravity(true);
            arrow.setDeltaMovement(0.0, 0.0, fliesFrom < 0.0 ? 1.5 : -1.5);
            SpecialMoves.start(patch, SpecialMove.COUNTER_BARRAGE);
            boolean shot = false;
            for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE; tick++) {
                patch.preTick();
                AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
                if (!shot && tick >= shotAfter && !playing.getAnimation().get().isLinkAnimation() && playing.getElapsedTime() >= LISTENS) {
                    shot = true;
                    if (Math.abs(fliesFrom) > 1.0) {
                        helper.getLevel().addFreshEntity(arrow);
                    } else {
                        DamageSource source = player.damageSources().arrow(arrow, shooter);
                        wasHit = patch.tryHurt(source, 3.0F).resultType.dealtDamage();
                    }
                }
                if (SpecialMoveGameTests.plays(patch, SorcerySpecials.COUNTER_LUNGE)) {
                    if (!lunged) {
                        cameOut = player.position();
                    }
                    lunged = true;
                    traveller.go(patch, SorcerySpecials.COUNTER_LUNGE.get());
                }
                if (SpecialMoveGameTests.plays(patch, SorcerySpecials.COUNTER_BEHIND_HOOK)) {
                    if (!hooked) {
                        cameOut = player.position();
                    }
                    hooked = true;
                    traveller.go(patch, SorcerySpecials.COUNTER_BEHIND_HOOK.get());
                }
                if ((lunged || hooked) && taken() == 0.0F && !SpecialMoves.moveRunning(player).isEmpty()) {
                    onHisWay++;
                    EntityState state = patch.getEntityState();
                    boolean open = SpecialMoveGameTests.stunsHim(patch) || patch.tryHurt(player.damageSources().generic(), 1.0F).resultType.dealtDamage()
                        || !state.movementLocked() || state.canUseSkill() || state.canBasicAttack();
                    couldBeStopped += open ? 1 : 0;
                }
                wasABlackFlash |= shooter != null && FlashHold.isHeld(shooter);
                SpecialMoves.tick(patch);
                slipped |= SpecialMoveGameTests.plays(patch, SorcerySpecials.COUNTER_SLIPS_A_SHOT);
                gone |= SpecialMoveGameTests.plays(patch, SorcerySpecials.SPRINT_GONE);
                if (shooter != null) {
                    EventHooks.fireEntityTickPre(shooter);
                    shooter.tick();
                    EventHooks.fireEntityTickPost(shooter);
                }
            }
            return this;
        }

        private double came() {
            return cameOut.z - SpecialMoveGameTests.RUNWAY.z;
        }

        private float taken() {
            return shooter == null ? 0.0F : HEALTH - shooter.getHealth();
        }

        private float focus() {
            return SorceryPlayers.get(player).getFocus();
        }

        private void leave() {
            if (shooter != null) {
                shooter.discard();
            }
            if (arrow != null) {
                arrow.discard();
            }
            DivergentFist.forgetAfterDeath(player);
            player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
            SorceryPlayers.get(player).reset();
        }

        @Override
        public String toString() {
            return String.format(Locale.ROOT, "hit %s, slipped %s, gone %s, lunged %s, hooked %s, a Black Flash %s, from %.2f ahead, the shooter lost %.1f and stands at %s, Focus %.2f, over %s",
                wasHit, slipped, gone, lunged, hooked, wasABlackFlash, came(), taken(), shooter == null ? "none" : shooter.position(), focus(), SpecialMoves.moveRunning(player).isEmpty());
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

    /** Near and far: the arrow does nothing, he comes out behind the shooter, the fist arrives with the Focus and throws the shooter back where he came from. */
    @GameTest(template = "empty")
    public static void aShotBringsHimBehindTheShooter(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        List<String> wrong = new ArrayList<>();
        for (double away : new double[] {4.0, 8.0, 11.0}) {
            Run run = new Run(helper, StyleStep.MASTERY).shooterAt(away, 0.0).play(0.5);
            check("from " + away, !run.wasHit && run.slipped && run.gone && run.lunged && run.came() > away + 3.2 && run.came() < away + 3.8
                && run.taken() > 0.0F && run.shooter.getZ() - SpecialMoveGameTests.RUNWAY.z < away - 1.0 && run.focus() < 0.002F, run, wrong);
        }
        succeed(helper, wrong);
    }

    /** From the moment he has come out until the blow has landed nothing breaks it off: no blow at him, and none of his own keys. With a full gauge neither. */
    @GameTest(template = "empty")
    public static void onceHeHasComeOutTheBlowComes(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        List<String> wrong = new ArrayList<>();
        Run lunge = new Run(helper, StyleStep.MASTERY).shooterAt(8.0, 0.0).play(0.5);
        check("the lunge, open in " + lunge.couldBeStopped + " of " + lunge.onHisWay + " ticks", lunge.lunged && lunge.onHisWay > 4 && lunge.couldBeStopped == 0
            && lunge.taken() > 0.0F, lunge, wrong);
        Run hook = withAFullGauge(helper, StyleStep.BLACK_FLASH, true, 0);
        check("the hook, open in " + hook.couldBeStopped + " of " + hook.onHisWay + " ticks", hook.hooked && hook.onHisWay > 4 && hook.couldBeStopped == 0
            && hook.taken() > 0.0F, hook, wrong);
        succeed(helper, wrong);
    }

    /** An arrow in flight: he drops under it before it is there, and it takes nothing. */
    @GameTest(template = "empty")
    public static void heSeesAnArrowComing(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        List<String> wrong = new ArrayList<>();
        Run run = new Run(helper, StyleStep.MASTERY).shooterAt(9.0, 0.0).play(2.5);
        check("an arrow two and a half blocks away", run.slipped && run.lunged && run.taken() > 0.0F, run, wrong);
        Run away = new Run(helper, StyleStep.MASTERY).shooterAt(9.0, 0.0).play(-2.5);
        check("an arrow that flies away from him", !away.slipped && away.focus() > 0.999F, away, wrong);
        succeed(helper, wrong);
    }

    /** Without the Mastery step the special is plain, and a shot hits him as it always did. */
    @GameTest(template = "empty")
    public static void aPlainStanceStopsNoShot(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        List<String> wrong = new ArrayList<>();
        Run run = new Run(helper, StyleStep.RHYTHM).shooterAt(8.0, 0.0).play(0.5);
        check("before Mastery", run.wasHit && !run.slipped && !run.lunged && run.focus() > 0.999F, run, wrong);
        succeed(helper, wrong);
    }

    /** Nobody to go to: the shot goes past all the same, he stands free, and the Focus stays. */
    @GameTest(template = "empty")
    public static void withoutAShooterToReachHeOnlySlips(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        List<String> wrong = new ArrayList<>();
        Run dispenser = new Run(helper, StyleStep.MASTERY).play(0.5);
        check("a dispenser", onlySlipped(dispenser), dispenser, wrong);
        Run far = new Run(helper, StyleStep.MASTERY).shooterAt(SorceryConfig.STRENGTHENED.shotBlocks.get() + 1.0, 0.0).play(0.5);
        check("somebody too far away", onlySlipped(far), far, wrong);
        Run flying = new Run(helper, StyleStep.MASTERY).shooterAt(8.0, 4.0).play(0.5);
        check("somebody in the air", onlySlipped(flying), flying, wrong);
        succeed(helper, wrong);
    }

    private static boolean onlySlipped(Run run) {
        return !run.wasHit && run.slipped && !run.gone && !run.lunged && run.taken() == 0.0F && run.focus() > 0.999F
            && SpecialMoves.moveRunning(run.player).isEmpty() && run.patch.getEntityState().canBasicAttack();
    }

    /** A wall three blocks behind the shooter: he comes out nearer to him, and the shorter step still arrives. */
    @GameTest(template = "empty")
    public static void withLessRoomBehindTheShooterTheStepIsShorter(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, 11);
        Run run = new Run(helper, StyleStep.MASTERY).shooterAt(8.0, 0.0).play(0.5);
        check("a wall", run.lunged && run.came() > 9.2 && run.came() < 10.6 && run.taken() > 0.0F, run, wrong);
        SpecialMoveGameTests.runway(helper, Blocks.AIR, LONG, 11);
        succeed(helper, wrong);
    }

    /** Two seconds into the stance the plain one is over. With Focus he still waits, and the shot is answered. */
    @GameTest(template = "empty")
    public static void withFocusHeWaitsLonger(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        List<String> wrong = new ArrayList<>();
        Run run = new Run(helper, StyleStep.MASTERY).shooterAt(8.0, 0.0);
        run.shotAfter = 40;
        run.play(0.5);
        check("a shot after two seconds", !run.wasHit && run.lunged && run.taken() > 0.0F && run.focus() < 0.002F, run, wrong);
        succeed(helper, wrong);
    }

    /**
     * With a full gauge the answer is a Black Flash: he comes out within one step, the shooter turns round, takes the hook and flies, the gauge is
     * empty, and the Focus stays. Before the step Black Flash, with it switched off for a tester, and when the lock would be over before the hook,
     * it is the lunge, and the gauge stays as it is.
     */
    @GameTest(template = "empty")
    public static void withAFullGaugeTheAnswerToAShotIsABlackFlash(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        List<String> wrong = new ArrayList<>();
        Run flash = withAFullGauge(helper, StyleStep.BLACK_FLASH, true, 0);
        check("a full gauge, " + flash.gaugeLeft + " left, turned by " + flash.shooter.getYRot(), !flash.wasHit && flash.gone && flash.hooked && !flash.lunged
            && flash.wasABlackFlash && flash.came() > 9.6 && flash.came() < 10.0 && flash.taken() > 0.0F && flash.gaugeLeft < 0.999F && flash.focus() > 0.999F
            && flash.shooter.getZ() - SpecialMoveGameTests.RUNWAY.z < 6.0 && Math.abs(Mth.wrapDegrees(flash.shooter.getYRot())) < 45.0F, flash, wrong);
        Run early = withAFullGauge(helper, StyleStep.MASTERY, true, 0);
        check("before the step, " + early.gaugeLeft + " left", early.lunged && !early.hooked && !early.wasABlackFlash && early.taken() > 0.0F
            && early.gaugeLeft > 0.999F && early.focus() < 0.002F, early, wrong);
        Run off = withAFullGauge(helper, StyleStep.BLACK_FLASH, false, 0);
        check("switched off, " + off.gaugeLeft + " left", off.lunged && !off.hooked && !off.wasABlackFlash && off.taken() > 0.0F && off.gaugeLeft > 0.999F, off, wrong);
        // Ten ticks are fewer than he needs until the fist is there: then it is the lunge, which costs its Focus.
        Run late = withAFullGauge(helper, StyleStep.BLACK_FLASH, true, FlashModel.lockTicks(SorceryConfig.FLASH.gaugeTuning()) - 10);
        check("the lock nearly over", late.lunged && !late.hooked && !late.wasABlackFlash && late.taken() > 0.0F && late.focus() < 0.002F, late, wrong);
        succeed(helper, wrong);
    }

    /** The lunge that lands fills the gauge of Black Flash as no other blow does; when he only slips, nothing does. */
    @GameTest(template = "empty")
    public static void theLungeAtAShooterFillsTheGauge(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        List<String> wrong = new ArrayList<>();
        FlashTuning tuning = SorceryConfig.FLASH.gaugeTuning();
        Run lunge = withAnEmptyGauge(new Run(helper, StyleStep.BLACK_FLASH).shooterAt(8.0, 0.0));
        check("the lunge, the gauge " + lunge.gaugeLeft, lunge.lunged && lunge.taken() > 0.0F
            && Math.abs(lunge.gaugeLeft - tuning.pieceShotAnswer() / tuning.piecesToFull()) < 0.001F, lunge, wrong);
        Run slip = withAnEmptyGauge(new Run(helper, StyleStep.BLACK_FLASH));
        check("a dispenser, the gauge " + slip.gaugeLeft, slip.slipped && slip.gaugeLeft == 0.0F, slip, wrong);
        succeed(helper, wrong);
    }

    private static Run withAnEmptyGauge(Run run) {
        run.patch.toEpicFightMode(false);
        FlashGauge.forget(run.player);
        SorceryPlayers.get(run.player).setFlow(0.0F);
        run.play(0.5);
        run.gaugeLeft = SorceryPlayers.get(run.player).getFlow();
        run.patch.toVanillaMode(false);
        FlashGauge.forget(run.player);
        return run;
    }

    /** @param lockedFor ticks for which the gauge has been full already */
    private static Run withAFullGauge(GameTestHelper helper, StyleStep step, boolean on, int lockedFor) {
        Run run = new Run(helper, step).shooterAt(8.0, 0.0);
        run.patch.toEpicFightMode(false);
        FlashGauge.forget(run.player);
        SorceryPlayers.get(run.player).setFlow(1.0F);
        for (int tick = 0; tick < 2 + lockedFor; tick++) {
            FlashGauge.tick(run.player);
        }
        if (!on) {
            TestSwitch.SHOT_FLASH.flip(run.player);
        }
        run.play(0.5);
        if (!on) {
            TestSwitch.SHOT_FLASH.flip(run.player);
        }
        run.gaugeLeft = SorceryPlayers.get(run.player).getFlow();
        run.patch.toVanillaMode(false);
        FlashGauge.forget(run.player);
        return run;
    }
}
