package com.sorcery.epicfightsorcery.combat.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.core.data.StyleStep;
import org.junit.jupiter.api.Test;

/** The rules of the style ladder, proven without the game. */
class StyleLadderRulesTest {

    private static final float CLOSE = 0.0001F;

    /** 2, 4, 4, 6 cells and none on top, 2 for a hit with a weapon; 5 kills; 3 kills with each special, within 5 s of its blow; 1 clean kill; 60 minutes. */
    private static final StyleLadderRules.Tuning PLAN = withCells(0);

    /** The plan with the cells a balance profile adds. */
    private static StyleLadderRules.Tuning withCells(int extra) {
        return new StyleLadderRules.Tuning(2, 4, 4, 6, extra, 2, 5, 3, 5.0F, 1, 60);
    }

    @Test
    void theMagazineGrowsWithTheSteps() {
        assertEquals(2, StyleLadderRules.cells(StyleStep.LAG, PLAN));
        assertEquals(4, StyleLadderRules.cells(StyleStep.ECHO, PLAN));
        assertEquals(4, StyleLadderRules.cells(StyleStep.RHYTHM, PLAN));
        assertEquals(6, StyleLadderRules.cells(StyleStep.MASTERY, PLAN));
        assertEquals(6, StyleLadderRules.cells(StyleStep.BLACK_FLASH, PLAN));
    }

    @Test
    void aBalanceProfileAddsCellsAtEveryStep() {
        assertEquals(4, StyleLadderRules.cells(StyleStep.LAG, withCells(2)));
        assertEquals(6, StyleLadderRules.cells(StyleStep.ECHO, withCells(2)));
        assertEquals(6, StyleLadderRules.cells(StyleStep.RHYTHM, withCells(2)));
        assertEquals(8, StyleLadderRules.cells(StyleStep.MASTERY, withCells(2)));
    }

    @Test
    void thereIsAlwaysACellAndNeverMoreThanTheBarHasRoomFor() {
        assertEquals(StyleLadderRules.MOST_CELLS, StyleLadderRules.cells(StyleStep.MASTERY, withCells(5)));
        assertEquals(StyleLadderRules.MOST_CELLS, StyleLadderRules.cells(StyleStep.MASTERY, withCells(Integer.MAX_VALUE)), "too big a number does not turn round");
        assertEquals(1, StyleLadderRules.cells(StyleStep.LAG, withCells(-4)));
        assertEquals(1.0F, StyleLadderRules.punch(StyleStep.LAG, withCells(-4)), CLOSE, "and nothing divides by zero");
    }

    @Test
    void aPunchTakesOneCell() {
        assertEquals(0.5F, StyleLadderRules.punch(StyleStep.LAG, PLAN), CLOSE);
        assertEquals(0.25F, StyleLadderRules.punch(StyleStep.ECHO, PLAN), CLOSE);
        assertEquals(0.25F, StyleLadderRules.punch(StyleStep.RHYTHM, PLAN), CLOSE);
        assertEquals(1.0F / 6.0F, StyleLadderRules.punch(StyleStep.MASTERY, PLAN), CLOSE);
    }

    @Test
    void aMoveCostsItsCellsAndNeverMoreThanTheWholeBar() {
        assertEquals(0.5F, StyleLadderRules.price(StyleStep.RHYTHM, 2, PLAN), CLOSE);
        assertEquals(0.75F, StyleLadderRules.price(StyleStep.RHYTHM, 3, PLAN), CLOSE);
        assertEquals(1.0F, StyleLadderRules.price(StyleStep.RHYTHM, 4, PLAN), CLOSE);
        assertEquals(1.0F, StyleLadderRules.price(StyleStep.RHYTHM, 5, PLAN), CLOSE, "four cells and one for a late press: all there is");
        assertEquals(5.0F / 6.0F, StyleLadderRules.price(StyleStep.MASTERY, 5, PLAN), CLOSE);
        assertEquals(1.0F / 6.0F, StyleLadderRules.price(StyleStep.MASTERY, 0, PLAN), CLOSE, "nothing is free by a broken number");
    }

    @Test
    void aShareOfTheBarAndItsCellsAreTheSameThing() {
        assertEquals(0.12F, StyleLadderRules.share(StyleStep.LAG, 0.24F, PLAN), CLOSE);
        assertEquals(0.24F, StyleLadderRules.cellsOf(StyleStep.LAG, 0.12F, PLAN), CLOSE);
        assertEquals(6.0F, StyleLadderRules.cellsOf(StyleStep.MASTERY, 1.0F, PLAN), CLOSE);
        assertEquals(1.0F, StyleLadderRules.share(StyleStep.LAG, 3.0F, PLAN), CLOSE, "more than full is full");
        assertEquals(0.0F, StyleLadderRules.share(StyleStep.LAG, Float.NaN, PLAN), CLOSE);
        assertEquals(0.0F, StyleLadderRules.cellsOf(StyleStep.LAG, Float.NaN, PLAN), CLOSE);
    }

    @Test
    void eachStepHasItsOwnGoalAndTheLastOneHasNone() {
        assertEquals(5, StyleLadderRules.goal(StyleStep.LAG, PLAN, 4), "kills by the second impact open Echo");
        assertEquals(12, StyleLadderRules.goal(StyleStep.ECHO, PLAN, 4), "three kills with each of four specials open Rhythm");
        assertEquals(15, StyleLadderRules.goal(StyleStep.ECHO, PLAN, 5), "a fifth special is asked for as soon as the style has it");
        assertEquals(1, StyleLadderRules.goal(StyleStep.RHYTHM, PLAN, 4), "the clean kill of a Cursed mob opens Mastery");
        assertEquals(0, StyleLadderRules.goal(StyleStep.MASTERY, PLAN, 4));
    }

    @Test
    void aGoalOfZeroInTheConfigDoesNotGiveTheStepAway() {
        StyleLadderRules.Tuning zeros = new StyleLadderRules.Tuning(2, 4, 4, 6, 0, 2, 0, 0, 5.0F, 0, 60);

        assertEquals(1, StyleLadderRules.goal(StyleStep.LAG, zeros, 4));
        assertEquals(4, StyleLadderRules.goal(StyleStep.ECHO, zeros, 4), "one kill with each special is the least");
        assertEquals(1, StyleLadderRules.goal(StyleStep.ECHO, zeros, 0), "a style without specials is not given Rhythm either");
        assertEquals(1, StyleLadderRules.goal(StyleStep.RHYTHM, zeros, 4));
        assertFalse(StyleLadderRules.opensNext(StyleStep.LAG, 0, 0.0F, zeros, 4));
        assertFalse(StyleLadderRules.opensNext(StyleStep.ECHO, 0, 0.0F, zeros, 0));
    }

    @Test
    void theGoalOpensTheNextStep() {
        assertFalse(StyleLadderRules.opensNext(StyleStep.LAG, 4, 0.0F, PLAN, 4));
        assertTrue(StyleLadderRules.opensNext(StyleStep.LAG, 5, 0.0F, PLAN, 4));
        assertFalse(StyleLadderRules.opensNext(StyleStep.ECHO, 11, 0.0F, PLAN, 4));
        assertTrue(StyleLadderRules.opensNext(StyleStep.ECHO, 12, 0.0F, PLAN, 4));
        assertFalse(StyleLadderRules.opensNext(StyleStep.RHYTHM, 0, 0.0F, PLAN, 4));
        assertTrue(StyleLadderRules.opensNext(StyleStep.RHYTHM, 1, 0.0F, PLAN, 4));
    }

    @Test
    void sixtyMinutesOfCombatAtAStepAlsoOpenTheNextOne() {
        for (StyleStep step : new StyleStep[] {StyleStep.LAG, StyleStep.ECHO, StyleStep.RHYTHM}) {
            assertFalse(StyleLadderRules.opensNext(step, 0, 59.9F, PLAN, 4), step.id());
            assertTrue(StyleLadderRules.opensNext(step, 0, 60.0F, PLAN, 4), step.id());
            assertEquals(60, StyleLadderRules.combatMinutesGoal(step, PLAN), step.id());
        }
    }

    @Test
    void zeroMinutesInTheConfigSwitchTheSecondWayOff() {
        StyleLadderRules.Tuning off = new StyleLadderRules.Tuning(2, 4, 4, 6, 0, 2, 5, 3, 5.0F, 1, 0);

        assertEquals(0, StyleLadderRules.combatMinutesGoal(StyleStep.LAG, off));
        assertFalse(StyleLadderRules.opensNext(StyleStep.LAG, 0, 500.0F, off, 4), "0 must not mean 'at once'");
        assertTrue(StyleLadderRules.opensNext(StyleStep.LAG, 5, 0.0F, off, 4), "the goal still works");
    }

    @Test
    void nothingOpensAfterTheLastStep() {
        assertFalse(StyleLadderRules.opensNext(StyleStep.MASTERY, 1000, 1000.0F, PLAN, 4));
        assertEquals(0, StyleLadderRules.combatMinutesGoal(StyleStep.MASTERY, PLAN));
    }

    @Test
    void theTimeOfASpecialsKillIsCountedInTicks() {
        assertEquals(100, StyleLadderRules.specialKillTicks(PLAN));
        StyleLadderRules.Tuning broken = new StyleLadderRules.Tuning(2, 4, 4, 6, 0, 2, 5, 3, Float.NaN, 1, 60);
        assertEquals(0, StyleLadderRules.specialKillTicks(broken), "no number: only who dies of the blow itself");
        StyleLadderRules.Tuning zero = new StyleLadderRules.Tuning(2, 4, 4, 6, 0, 2, 5, 3, 0.0F, 1, 60);
        assertEquals(0, StyleLadderRules.specialKillTicks(zero));
        assertEquals(3, StyleLadderRules.killsPerSpecial(PLAN));
    }
}
