package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.ce.FocusSignals;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.special.ChaseState;
import com.sorcery.epicfightsorcery.special.LatePress;
import com.sorcery.epicfightsorcery.special.LeapsGoOn;
import com.sorcery.epicfightsorcery.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import com.sorcery.epicfightsorcery.special.SpecialPaths;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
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
        FormFight fight = new FormFight(helper, "sorcery_test_late_press", style);
        TestPlayers.letTheEnergyKeyGo(fight.player);
        fight.player.setData(SorceryAttachments.CHASE, new ChaseState());
        SpecialCooldowns.clear(fight.player);
        FocusSignals.forget(fight.player);
        fight.with(EntityType.HUSK, 0.8, 0.0);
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

    /** One without a new part: until its blow the press gives it the late second impact. After the blow the key waits for what follows. With the switch off it always does. */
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

    /** The Trickster's blow with his head: before it a third of the Focus, in the middle two. With half a Focus the late press is refused, and he is told how much it needs. */
    @GameTest(template = "empty")
    public static void aLatePressCostsTheTricksterTwice(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float share = SorceryConfig.SPECIAL.chaseLimits().focusShare();
        FormFight inTime = fight(helper, FightingStyle.FOLDING);
        FocusCharge.setKeyHeld(inTime.player, true);
        pressesAt(inTime, SpecialMove.CHASE_HEADBUTT, NEVER);
        inTime.isOver("pressed before it", Math.abs(inTime.focus() - (1.0F - share)) < CLOSE, wrong);

        FormFight late = fight(helper, FightingStyle.FOLDING);
        pressesAt(late, SpecialMove.CHASE_HEADBUTT, EARLY);
        late.isOver("pressed in the middle", Math.abs(late.focus() - (1.0F - 2.0F * share)) < CLOSE, wrong);

        FormFight half = fight(helper, FightingStyle.FOLDING);
        SorceryPlayers.get(half.player).setFocus(0.5F);
        pressesAt(half, SpecialMove.CHASE_HEADBUTT, EARLY);
        float told = FocusSignals.lastTooLittle(half.player);
        half.isOver("half a Focus, told of " + told, half.focus() >= 0.5F - CLOSE && half.impacts() == 0 && Math.abs(told - 2.0F * share) < CLOSE, wrong);
        FormFight.done(helper, wrong);
    }

    /** A leap that another one follows: the press in it says that he goes on, so the Focus is kept for the next one and this one stays plain. */
    @GameTest(template = "empty")
    public static void inALeapThePressIsForTheNextOne(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float share = SorceryConfig.SPECIAL.chaseLimits().focusShare();
        FormFight fight = fight(helper, FightingStyle.FOLDING);
        LeapsGoOn.switchForTest(fight.player, true);
        float[] atTheHit = {NEVER};
        fight.starts(SpecialMove.CHASE_FORWARD).goesOn(FormFight.TICKS, tick -> {
            if (tick == EARLY) {
                FocusCharge.setKeyHeld(fight.player, true);
            }
            if (atTheHit[0] == NEVER && !fight.losses.getFirst().isEmpty()) {
                atTheHit[0] = fight.focus();
            }
        }, () -> atTheHit[0] != NEVER);
        LeapsGoOn.switchForTest(fight.player, false);
        fight.isOver("Focus at the hit " + atTheHit[0], atTheHit[0] > 1.0F - share, wrong);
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
        SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.25);
        FormFight fight = fight(helper, FightingStyle.FOLDING);
        LeapsGoOn.switchForTest(fight.player, true);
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
}
