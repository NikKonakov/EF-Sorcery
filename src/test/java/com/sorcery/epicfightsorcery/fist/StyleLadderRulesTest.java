package com.sorcery.epicfightsorcery.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.StyleStep;
import org.junit.jupiter.api.Test;

/** The rules of the style ladder, proven without the game. */
class StyleLadderRulesTest {

    private static final float CLOSE = 0.0001F;

    /** The numbers of the plan: 1, 2, 3, 4 impacts; Lag fires from 0.9; 5 kills; 6 hits 3 s apart; 1 clean kill; 60 minutes. */
    private static final StyleLadderRules.Tuning PLAN = new StyleLadderRules.Tuning(1, 2, 3, 4, 0.9F, 5, 6, 3.0F, 1, 60);

    @Test
    void aFullFocusHoldsOneToFourImpacts() {
        assertEquals(1, StyleLadderRules.impacts(StyleStep.LAG, PLAN));
        assertEquals(2, StyleLadderRules.impacts(StyleStep.ECHO, PLAN));
        assertEquals(3, StyleLadderRules.impacts(StyleStep.RHYTHM, PLAN));
        assertEquals(4, StyleLadderRules.impacts(StyleStep.MASTERY, PLAN));
    }

    @Test
    void thePriceOfAPunchIsOneDividedByTheImpacts() {
        assertEquals(1.0F, StyleLadderRules.share(StyleStep.LAG, PLAN), CLOSE);
        assertEquals(0.5F, StyleLadderRules.share(StyleStep.ECHO, PLAN), CLOSE);
        assertEquals(1.0F / 3.0F, StyleLadderRules.share(StyleStep.RHYTHM, PLAN), CLOSE);
        assertEquals(0.25F, StyleLadderRules.share(StyleStep.MASTERY, PLAN), CLOSE);
    }

    @Test
    void aBrokenNumberOfImpactsNeverDividesByZero() {
        StyleLadderRules.Tuning broken = new StyleLadderRules.Tuning(0, -3, 3, 4, 0.9F, 5, 6, 3.0F, 1, 60);

        assertEquals(1, StyleLadderRules.impacts(StyleStep.LAG, broken));
        assertEquals(1, StyleLadderRules.impacts(StyleStep.ECHO, broken));
        assertEquals(1.0F, StyleLadderRules.share(StyleStep.ECHO, broken), CLOSE);
    }

    @Test
    void lagFiresFromAlmostFullAndTheOtherStepsFromTheirPrice() {
        // A charged Focus leaks a little after its hold; that must not spoil the one impact of Lag.
        assertEquals(0.9F, StyleLadderRules.focusNeeded(StyleStep.LAG, PLAN), CLOSE);
        assertEquals(0.5F, StyleLadderRules.focusNeeded(StyleStep.ECHO, PLAN), CLOSE);
        assertEquals(1.0F / 3.0F, StyleLadderRules.focusNeeded(StyleStep.RHYTHM, PLAN), CLOSE);
        assertEquals(0.25F, StyleLadderRules.focusNeeded(StyleStep.MASTERY, PLAN), CLOSE);
    }

    @Test
    void lagNeverAsksForMoreThanItsPriceAndABrokenThresholdIsNotFree() {
        // Lag set to two impacts in the config: its price is half, and the threshold cannot be above the price.
        StyleLadderRules.Tuning twoAtLag = new StyleLadderRules.Tuning(2, 2, 3, 4, 0.9F, 5, 6, 3.0F, 1, 60);
        assertEquals(0.5F, StyleLadderRules.focusNeeded(StyleStep.LAG, twoAtLag), CLOSE);

        StyleLadderRules.Tuning zero = new StyleLadderRules.Tuning(1, 2, 3, 4, 0.0F, 5, 6, 3.0F, 1, 60);
        assertEquals(1.0F, StyleLadderRules.focusNeeded(StyleStep.LAG, zero), CLOSE);
        StyleLadderRules.Tuning notANumber = new StyleLadderRules.Tuning(1, 2, 3, 4, Float.NaN, 5, 6, 3.0F, 1, 60);
        assertEquals(1.0F, StyleLadderRules.focusNeeded(StyleStep.LAG, notANumber), CLOSE);
    }

    @Test
    void eachStepHasItsOwnGoalAndTheLastOneHasNone() {
        assertEquals(5, StyleLadderRules.goal(StyleStep.LAG, PLAN), "kills by the second impact open Echo");
        assertEquals(6, StyleLadderRules.goal(StyleStep.ECHO, PLAN), "the hits of a clean series open Rhythm");
        assertEquals(1, StyleLadderRules.goal(StyleStep.RHYTHM, PLAN), "the clean kill of a Cursed mob opens Mastery");
        assertEquals(0, StyleLadderRules.goal(StyleStep.MASTERY, PLAN));
    }

    @Test
    void aGoalOfZeroInTheConfigDoesNotGiveTheStepAway() {
        StyleLadderRules.Tuning zeros = new StyleLadderRules.Tuning(1, 2, 3, 4, 0.9F, 0, 0, 3.0F, 0, 60);

        assertEquals(1, StyleLadderRules.goal(StyleStep.LAG, zeros));
        assertEquals(1, StyleLadderRules.goal(StyleStep.ECHO, zeros));
        assertEquals(1, StyleLadderRules.goal(StyleStep.RHYTHM, zeros));
        assertFalse(StyleLadderRules.opensNext(StyleStep.LAG, 0, 0.0F, zeros));
    }

    @Test
    void theGoalOpensTheNextStep() {
        assertFalse(StyleLadderRules.opensNext(StyleStep.LAG, 4, 0.0F, PLAN));
        assertTrue(StyleLadderRules.opensNext(StyleStep.LAG, 5, 0.0F, PLAN));
        assertFalse(StyleLadderRules.opensNext(StyleStep.ECHO, 5, 0.0F, PLAN));
        assertTrue(StyleLadderRules.opensNext(StyleStep.ECHO, 6, 0.0F, PLAN));
        assertFalse(StyleLadderRules.opensNext(StyleStep.RHYTHM, 0, 0.0F, PLAN));
        assertTrue(StyleLadderRules.opensNext(StyleStep.RHYTHM, 1, 0.0F, PLAN));
    }

    @Test
    void sixtyMinutesOfCombatAtAStepAlsoOpenTheNextOne() {
        for (StyleStep step : new StyleStep[] {StyleStep.LAG, StyleStep.ECHO, StyleStep.RHYTHM}) {
            assertFalse(StyleLadderRules.opensNext(step, 0, 59.9F, PLAN), step.id());
            assertTrue(StyleLadderRules.opensNext(step, 0, 60.0F, PLAN), step.id());
            assertEquals(60, StyleLadderRules.combatMinutesGoal(step, PLAN), step.id());
        }
    }

    @Test
    void zeroMinutesInTheConfigSwitchTheSecondWayOff() {
        StyleLadderRules.Tuning off = new StyleLadderRules.Tuning(1, 2, 3, 4, 0.9F, 5, 6, 3.0F, 1, 0);

        assertEquals(0, StyleLadderRules.combatMinutesGoal(StyleStep.LAG, off));
        assertFalse(StyleLadderRules.opensNext(StyleStep.LAG, 0, 500.0F, off), "0 must not mean 'at once'");
        assertTrue(StyleLadderRules.opensNext(StyleStep.LAG, 5, 0.0F, off), "the goal still works");
    }

    @Test
    void nothingOpensAfterTheLastStep() {
        assertFalse(StyleLadderRules.opensNext(StyleStep.MASTERY, 1000, 1000.0F, PLAN));
        assertEquals(0, StyleLadderRules.combatMinutesGoal(StyleStep.MASTERY, PLAN));
    }

    @Test
    void thePauseOfTheSeriesIsCountedInTicks() {
        assertEquals(60, StyleLadderRules.seriesGapTicks(PLAN));
        StyleLadderRules.Tuning broken = new StyleLadderRules.Tuning(1, 2, 3, 4, 0.9F, 5, 6, Float.NaN, 1, 60);
        assertEquals(1, StyleLadderRules.seriesGapTicks(broken));
        StyleLadderRules.Tuning zero = new StyleLadderRules.Tuning(1, 2, 3, 4, 0.9F, 5, 6, 0.0F, 1, 60);
        assertEquals(1, StyleLadderRules.seriesGapTicks(zero));
    }
}
