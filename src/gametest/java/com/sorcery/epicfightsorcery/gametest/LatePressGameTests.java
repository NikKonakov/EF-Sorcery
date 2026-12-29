package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.LatePress;
import com.sorcery.epicfightsorcery.combat.special.LeapsGoOn;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.combat.special.StrengthenedRules;
import com.sorcery.epicfightsorcery.combat.special.WhenFocusCounts;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusGain;
import com.sorcery.epicfightsorcery.energy.focus.FocusSignals;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/** GameTests of Focus pressed when the special runs already ({@link LatePress}). */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LatePressGameTests {
    private LatePressGameTests() {}

    private static final int NEVER = -1;
    /** The special has begun, and no blow comes so soon. */
    private static final int EARLY = 2;
    private static final float CLOSE = 0.002F;

    /** Ready to pay, one enemy in front of him, and the key is up. */
    private static FormFight fight(GameTestHelper helper, FightingStyle style) {
        return fight(helper, style, EntityType.HUSK);
    }

    private static FormFight fight(GameTestHelper helper, FightingStyle style, EntityType<? extends Mob> type) {
        FormFight fight = new FormFight(helper, "sorcery_test_late_press", style);
        TestPlayers.letTheEnergyKeyGo(fight.player);
        fight.player.setData(SorceryAttachments.CHASE, new ChaseState());
        SpecialCooldowns.clear(fight.player);
        FocusSignals.forget(fight.player);
        fight.with(type, 0.8, 0.0);
        return fight;
    }

    /** So near that a Focus which takes its quarter of a second comes after it. */
    private static boolean isTheFirstBlowNear(ServerPlayerPatch patch) {
        AnimationPlayer plays = patch.getAnimator().getPlayerFor(null);
        return plays.getAnimation().get() instanceof AttackAnimation clip && plays.getElapsedTime() >= clip.phases[0].contact - 0.15F;
    }

    private static void pressesAt(FormFight fight, SpecialMove move, int pressedAt) {
        fight.starts(move).goesOn(FormFight.TICKS, tick -> {
            if (tick == pressedAt) {
                FocusCharge.setKeyHeld(fight.player, true);
            }
        });
    }

    /** The same as it was before Focus counted by the kind of the move. */
    private static void withoutTheRule(FormFight fight, SpecialMove move, int pressedAt) {
        WhenFocusCounts.toggleForTest(fight.player);
        pressesAt(fight, move, pressedAt);
        WhenFocusCounts.toggleForTest(fight.player);
    }

    /** One without a new part: early on the press gives it the late second impact. After the blow the key waits for what follows. With the switch off it always does. */
    @GameTest(template = "empty")
    public static void everySpecialTakesAPressUntilItsBlow(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : new SpecialMove[] {SpecialMove.FLYING_KICK, SpecialMove.SHOULDER_SHOVE}) {
            FightingStyle style = move == SpecialMove.FLYING_KICK ? FightingStyle.DIVERGENT : FightingStyle.BRACED;
            FormFight late = fight(helper, style);
            pressesAt(late, move, EARLY);
            late.isOver(move + ", pressed in the middle", late.impacts() == 1 && late.focus() < CLOSE, wrong);

            FormFight tooLate = fight(helper, style);
            tooLate.starts(move).goesOn(FormFight.TICKS, tick -> {
                if (!tooLate.losses.getFirst().isEmpty()) {
                    FocusCharge.setKeyHeld(tooLate.player, true);
                }
            });
            tooLate.isOver(move + ", pressed after the blow", tooLate.impacts() == 0 && tooLate.focus() > 1.0F - CLOSE && FocusCharge.asksEnergy(tooLate.player), wrong);

            FormFight off = fight(helper, style);
            LatePress.toggleForTest(off.player);
            pressesAt(off, move, EARLY);
            LatePress.toggleForTest(off.player);
            off.isOver(move + ", switched off", off.impacts() == 0 && off.focus() > 1.0F - CLOSE, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /**
     * The Trickster's blow with his head: before it a third of the Focus, and until it lands the same. As long as every late press cost more it took two, and with
     * half a Focus it was refused, and he was told how much it needs.
     */
    @GameTest(template = "empty")
    public static void aPressBeforeTheBlowHasTheUsualPrice(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float share = SorceryConfig.SPECIAL.chaseLimits().focusShare();
        FormFight inTime = fight(helper, FightingStyle.FOLDING);
        FocusCharge.setKeyHeld(inTime.player, true);
        pressesAt(inTime, SpecialMove.CHASE_HEADBUTT, NEVER);
        inTime.isOver("pressed before it", Math.abs(inTime.focus() - (1.0F - share)) < CLOSE, wrong);

        FormFight late = fight(helper, FightingStyle.FOLDING);
        pressesAt(late, SpecialMove.CHASE_HEADBUTT, EARLY);
        late.isOver("pressed in the middle", Math.abs(late.focus() - (1.0F - share)) < CLOSE, wrong);

        FormFight dearer = fight(helper, FightingStyle.FOLDING);
        withoutTheRule(dearer, SpecialMove.CHASE_HEADBUTT, EARLY);
        dearer.isOver("the same with the rule off", Math.abs(dearer.focus() - (1.0F - 2.0F * share)) < CLOSE, wrong);

        FormFight half = fight(helper, FightingStyle.FOLDING);
        SorceryPlayers.get(half.player).setFocus(0.5F);
        withoutTheRule(half, SpecialMove.CHASE_HEADBUTT, EARLY);
        float told = FocusSignals.lastTooLittle(half.player);
        half.isOver("half a Focus with the rule off, told of " + told, half.focus() >= 0.5F - CLOSE && half.impacts() == 0 && Math.abs(told - 2.0F * share) < CLOSE, wrong);
        FormFight.done(helper, wrong);
    }

    /** A leap that another one follows, one tap: before its blow it is for this leap and for the next one, each for its price; after it for the next one alone, for twice as much. */
    @GameTest(template = "empty")
    public static void aTapInALeapBringsTheNextOneToo(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float share = SorceryConfig.SPECIAL.chaseLimits().focusShare();
        for (boolean afterTheHit : new boolean[] {false, true}) {
            FormFight fight = fight(helper, FightingStyle.FOLDING);
            LeapsGoOn.switchForTest(fight.player, true);
            float[] atTheHit = {NEVER};
            boolean[] goesOn = {false};
            int[] pressedAt = {NEVER};
            fight.starts(SpecialMove.CHASE_FORWARD).goesOn(FormFight.TICKS, tick -> {
                Mob husk = fight.mobs.getFirst();
                husk.setPos(SpecialMoveGameTests.RUNWAY.add(0.0, 0.0, 0.8));
                husk.setDeltaMovement(Vec3.ZERO);
                boolean hasHit = !fight.losses.getFirst().isEmpty();
                // In the very tick of the hit a press still counts as one before it.
                if (pressedAt[0] == NEVER && (afterTheHit ? atTheHit[0] != NEVER : tick == EARLY)) {
                    pressedAt[0] = tick;
                    FocusCharge.setKeyHeld(fight.player, true);
                } else if (tick == pressedAt[0] + 1) {
                    FocusCharge.setKeyHeld(fight.player, false);
                }
                atTheHit[0] = atTheHit[0] == NEVER && hasHit ? fight.focus() : atTheHit[0];
                goesOn[0] |= SpecialMoveGameTests.plays(fight.patch, SorcerySpecials.CHASE_UP);
            });
            LeapsGoOn.switchForTest(fight.player, false);
            // What each blow fills comes on top.
            float gains = 2.0F * SorceryConfig.ENERGY.focusGainTuning().blow();
            boolean paid = fight.focus() >= 1.0F - 2.0F * share - CLOSE && fight.focus() <= 1.0F - 2.0F * share + gains + CLOSE;
            fight.isOver("after the hit " + afterTheHit + ", Focus at the hit " + atTheHit[0] + ", goes on " + goesOn[0],
                goesOn[0] && paid && atTheHit[0] > 1.0F - 0.5F * share == afterTheHit, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** The dearer price buys nothing more: the enemy loses the same, whether Focus was pressed before the special or in the middle. */
    @GameTest(template = "empty")
    public static void aLatePressHitsNoHarder(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : new SpecialMove[] {SpecialMove.CHASE_HEADBUTT, SpecialMove.CHASE_ROUND}) {
            double[] lost = new double[2];
            for (int pressedAt : new int[] {NEVER, EARLY}) {
                FormFight fight = fight(helper, FightingStyle.FOLDING);
                if (move == SpecialMove.CHASE_ROUND) {
                    // His way round would have left that one there.
                    fight.mobs.getFirst().setPos(SpecialMoveGameTests.RUNWAY.add(0.0, 0.0, -SpecialPaths.BEHIND_THE_ENEMY));
                }
                FocusCharge.setKeyHeld(fight.player, pressedAt == NEVER);
                pressesAt(fight, move, pressedAt);
                double all = fight.losses.getFirst().stream().mapToDouble(Float::doubleValue).sum();
                lost[pressedAt == NEVER ? 0 : 1] = all;
                fight.isOver(move + ", pressed at " + pressedAt + ", he lost " + all, all > 0.0, wrong);
            }
            if (Math.abs(lost[0] - lost[1]) > 0.05) {
                wrong.add(move + ": in time " + lost[0] + ", late " + lost[1]);
            }
        }
        FormFight.done(helper, wrong);
    }

    /** As in play, with the wind-up of the Focus: it comes too late for the first kick of the storm, so the storm takes nothing and the press goes to the next leap. */
    @GameTest(template = "empty")
    public static void whatComesTooLateIsForWhatFollows(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FormFight fight = fight(helper, FightingStyle.FOLDING);
        TestPlayers.asShipped(fight.player);
        float[] least = {1.0F};
        boolean[] pressed = {false};
        fight.starts(SpecialMove.CHASE_STORM).goesOn(FormFight.TICKS, tick -> {
            if (!pressed[0] && isTheFirstBlowNear(fight.patch)) {
                pressed[0] = true;
                FocusCharge.setKeyHeld(fight.player, true);
            }
            if (SpecialMoves.moveRunning(fight.player).filter(SpecialMove.CHASE_STORM::equals).isPresent()) {
                least[0] = Math.min(least[0], fight.focus());
            }
        });
        LeapsGoOn.switchForTest(fight.player, false);
        SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.0);
        fight.isOver("pressed " + pressed[0] + ", the least Focus in the storm " + least[0], pressed[0] && least[0] > 1.0F - CLOSE && fight.losses.getFirst().size() > 1, wrong);
        FormFight.done(helper, wrong);
    }

    /** Focus goes down a tick after the start of a slow special is over: its blow is still to come, and it stays an ordinary one. */
    private static int justTooLate(SpecialMove move) {
        double windUp = SorceryConfig.SPECIAL.lengths(move.phases()).windUp();
        return (int) StrengthenedRules.ticksOfTheStart(windUp, SorceryConfig.STRENGTHENED.startShare.get()) + 2;
    }

    /**
     * The author: whoever could wait with a heavy blow and strengthen it at its very end would always do so. One with a new part and one without: at the start
     * the press counts; after it he is told that it is too late, nothing is taken, a tap is gone and a key that stays down is kept for what follows.
     */
    @GameTest(template = "empty")
    public static void aSlowSpecialTakesFocusOnlyAtItsStart(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : new SpecialMove[] {SpecialMove.TWO_HAND_PUSH, SpecialMove.FLYING_KICK}) {
            FormFight inTime = fight(helper, FightingStyle.DIVERGENT);
            pressesAt(inTime, move, EARLY);
            inTime.isOver(move + ", pressed at its start", inTime.focus() < CLOSE && FocusSignals.timesTooLate(inTime.player) == 0, wrong);

            for (boolean held : new boolean[] {true, false}) {
                FormFight late = fight(helper, FightingStyle.DIVERGENT);
                boolean[] before = {false};
                int at = justTooLate(move);
                late.starts(move).goesOn(FormFight.TICKS, tick -> {
                    if (tick == at) {
                        before[0] = late.losses.getFirst().isEmpty();
                        FocusCharge.setKeyHeld(late.player, true);
                    } else if (tick == at + 1 && !held) {
                        FocusCharge.setKeyHeld(late.player, false);
                    }
                });
                boolean asks = FocusCharge.asksEnergy(late.player);
                int told = FocusSignals.timesTooLate(late.player);
                late.isOver(move + ", pressed at tick " + at + ", held " + held + ", before the blow " + before[0] + ", told " + told + " times, still asks " + asks,
                    before[0] && told == 1 && asks == held && late.impacts() == 0 && late.focus() > 1.0F - CLOSE, wrong);
            }

            FormFight old = fight(helper, FightingStyle.DIVERGENT);
            withoutTheRule(old, move, justTooLate(move));
            old.isOver(move + ", as late with the rule off", old.focus() < CLOSE, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** With a full gauge too: a slow special with Focus in time is a Black Flash and takes none; pressed too late it is a plain one, he is told, and the gauge stays full. */
    @GameTest(template = "empty")
    public static void pressedTooLateASlowSpecialIsNoBlackFlash(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : new SpecialMove[] {SpecialMove.FLYING_KICK, SpecialMove.FINAL_BLOW}) {
            for (int at : new int[] {EARLY, justTooLate(move)}) {
                FightingStyle style = move == SpecialMove.FINAL_BLOW ? FightingStyle.STEP_IN : FightingStyle.DIVERGENT;
                FormFight fight = fight(helper, style).withAFullGauge();
                // After a Black Flash the first hit of his series can come by itself, and with the key down that one has Focus of its own.
                fight.starts(move).goesOn(FormFight.TICKS, tick -> {
                    if (tick == at) {
                        FocusCharge.setKeyHeld(fight.player, true);
                    }
                }, () -> SpecialMoveGameTests.plays(fight.patch, SorceryStyleHits.of(style).combo().getFirst()));
                float gauge = SorceryPlayers.get(fight.player).getFlow();
                int told = FocusSignals.timesTooLate(fight.player);
                boolean right = at == EARLY ? gauge < 0.5F && told == 0 : gauge >= 1.0F && told == 1;
                fight.isOver(move + ", pressed at tick " + at + ", gauge " + gauge + ", told " + told + " times", right && fight.impacts() == 0 && fight.focus() > 1.0F - CLOSE, wrong);
            }
        }
        FormFight.done(helper, wrong);
    }

    /** A quick one counts until its blow and not a moment after it: once Return Blow has landed for the last time, no echo comes any more. */
    @GameTest(template = "empty")
    public static void afterItsLastBlowAQuickSpecialTakesNone(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FormFight fight = fight(helper, FightingStyle.DIVERGENT);
        fight.starts(SpecialMove.RETURN_BLOW).goesOn(FormFight.TICKS, tick -> {
            if (fight.losses.getFirst().size() == 3) {
                FocusCharge.setKeyHeld(fight.player, true);
            }
        });
        fight.isOver("pressed after the last blow", fight.losses.getFirst().size() == 3 && fight.impacts() == 0 && fight.focus() > 1.0F - CLOSE && FocusCharge.asksEnergy(fight.player), wrong);
        FormFight.done(helper, wrong);
    }

    /** A golem cannot be lifted, so nothing can follow the uppercut: before it Focus gives the late impact, and after it none is taken for a blow that is done. */
    @GameTest(template = "empty")
    public static void afterTheBlowFocusIsForTheFollowUpAlone(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FormFight before = fight(helper, FightingStyle.STEP_IN, EntityType.IRON_GOLEM);
        pressesAt(before, SpecialMove.RISING_UPPERCUT, EARLY);
        before.isOver("a golem, pressed before the blow", before.impacts() == 1 && before.focus() < CLOSE, wrong);

        FormFight after = fight(helper, FightingStyle.STEP_IN, EntityType.IRON_GOLEM);
        after.starts(SpecialMove.RISING_UPPERCUT).goesOn(FormFight.TICKS, tick -> {
            if (!after.losses.getFirst().isEmpty()) {
                FocusCharge.setKeyHeld(after.player, true);
            }
        });
        after.isOver("a golem, pressed after it", !after.losses.getFirst().isEmpty() && after.impacts() == 0 && after.focus() > 1.0F - CLOSE, wrong);
        FormFight.done(helper, wrong);
    }

    /**
     * Half a second after the blow the follow-up can still be called, and it is the press that has to be in time: the Focus, which needs its quarter of a second,
     * comes sooner then.
     */
    @GameTest(template = "empty")
    public static void afterTheBlowThePressHasToBeInTimeAndNotTheFocus(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        int lateTicks = (int) Math.round(SorceryConfig.STRENGTHENED.lateSeconds.get() * 20.0);
        // The key is seen in the tick after.
        for (int after : new int[] {1, lateTicks - 3, lateTicks + 1}) {
            FormFight fight = fight(helper, FightingStyle.DIVERGENT);
            TestPlayers.asShipped(fight.player);
            int[] landedAt = {NEVER};
            fight.starts(SpecialMove.AXE_KICK).goesOn(FormFight.TICKS, tick -> {
                if (landedAt[0] == NEVER && !fight.losses.getFirst().isEmpty()) {
                    landedAt[0] = tick;
                }
                if (landedAt[0] != NEVER && tick == landedAt[0] + after) {
                    FocusCharge.setKeyHeld(fight.player, true);
                }
            });
            boolean falls = fight.focus() < CLOSE;
            fight.isOver("pressed " + after + " ticks after the blow, the second heel falls " + falls, landedAt[0] != NEVER && falls == after < lateTicks, wrong);
        }
        SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.0);
        FormFight.done(helper, wrong);
    }

    /** The heel fills the Focus as it lands. That does not pay for the second heel: only what he had before counts, and here it is a little too little. */
    @GameTest(template = "empty")
    public static void aBlowDoesNotPayForItsOwnFollowUp(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean hadEnough : new boolean[] {false, true}) {
            FormFight fight = fight(helper, FightingStyle.DIVERGENT);
            FocusGain.forget(fight.player);
            float needed = DivergentFistRules.focusNeeded(SorceryPlayers.get(fight.player).getStyleStep(), SorceryConfig.divergentTuning());
            float before = needed + (hadEnough ? 0.01F : -0.01F);
            SorceryPlayers.get(fight.player).setFocus(before);
            float[] atTheBlow = {NEVER};
            fight.starts(SpecialMove.AXE_KICK).goesOn(FormFight.TICKS, tick -> {
                if (atTheBlow[0] == NEVER && !fight.losses.getFirst().isEmpty()) {
                    atTheBlow[0] = fight.focus();
                    FocusCharge.setKeyHeld(fight.player, true);
                }
            });
            boolean falls = fight.losses.getFirst().size() > 1;
            fight.isOver("needs " + needed + ", had " + before + ", has " + atTheBlow[0] + " after the blow", atTheBlow[0] > needed && before > 0.0F && falls == hadEnough, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** One tap, and Focus for one leap only: this leap has it, no other one comes, and the tap does not wait for his next punch. */
    @GameTest(template = "empty")
    public static void aTapThatBringsNoLeapIsGone(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float share = SorceryConfig.SPECIAL.chaseLimits().focusShare();
        FormFight fight = fight(helper, FightingStyle.FOLDING);
        SorceryPlayers.get(fight.player).setFocus(0.5F);
        LeapsGoOn.switchForTest(fight.player, true);
        boolean[] goesOn = {false};
        fight.starts(SpecialMove.CHASE_FORWARD).goesOn(FormFight.TICKS, tick -> {
            if (tick == EARLY) {
                FocusCharge.setKeyHeld(fight.player, true);
                FocusCharge.setKeyHeld(fight.player, false);
            }
            goesOn[0] |= SpecialMoveGameTests.plays(fight.patch, SorcerySpecials.CHASE_UP);
        });
        LeapsGoOn.switchForTest(fight.player, false);
        boolean waits = FocusCharge.asksEnergy(fight.player);
        fight.isOver("goes on " + goesOn[0] + ", the tap still waits " + waits, !goesOn[0] && !waits && Math.abs(fight.focus() - (0.5F - share)) < CLOSE, wrong);
        FormFight.done(helper, wrong);
    }
}
