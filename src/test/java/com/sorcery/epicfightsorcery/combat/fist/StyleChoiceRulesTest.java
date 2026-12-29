package com.sorcery.epicfightsorcery.combat.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.fist.StyleChoiceRules.Answer;
import com.sorcery.epicfightsorcery.combat.fist.StyleChoiceRules.Situation;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import org.junit.jupiter.api.Test;

/** The author's design: at Rhythm the first choice is free, and every change after it uses up a relic. */
class StyleChoiceRulesTest {

    private static Situation at(StyleStep step, boolean chosen, int relics) {
        return new Situation(true, step, chosen, FightingStyle.DIVERGENT, relics, 1, false);
    }

    @Test
    void theFirstChoiceIsFreeAndStayingCounts() {
        for (FightingStyle style : FightingStyle.values()) {
            assertEquals(Answer.FREE, StyleChoiceRules.answer(at(StyleStep.RHYTHM, false, 0), style), style.id());
            assertEquals(Answer.FREE, StyleChoiceRules.answer(at(StyleStep.MASTERY, false, 0), style), style.id());
        }
    }

    @Test
    void belowRhythmThereIsNothingToChoose() {
        for (StyleStep step : StyleStep.values()) {
            boolean there = step.isAtLeast(StyleStep.RHYTHM);
            assertEquals(there, StyleChoiceRules.answer(at(step, false, 5), FightingStyle.STEP_IN).isYes(), step.id());
            assertEquals(there, StyleChoiceRules.calls(true, step, false), step.id());
        }
    }

    @Test
    void theStepCallsOnlyASorcererAndOnlyOnce() {
        assertFalse(StyleChoiceRules.calls(false, StyleStep.RHYTHM, false));
        assertFalse(StyleChoiceRules.calls(true, StyleStep.MASTERY, true));
        assertEquals(Answer.NO_SORCERER, StyleChoiceRules.answer(
            new Situation(false, StyleStep.RHYTHM, false, FightingStyle.DIVERGENT, 1, 1, false), FightingStyle.STEP_IN));
    }

    @Test
    void aLaterChangeNeedsTheRelic() {
        assertEquals(Answer.NO_RELIC, StyleChoiceRules.answer(at(StyleStep.RHYTHM, true, 0), FightingStyle.STEP_IN));
        assertEquals(Answer.FOR_RELICS, StyleChoiceRules.answer(at(StyleStep.RHYTHM, true, 1), FightingStyle.STEP_IN));
        assertTrue(Answer.FOR_RELICS.isYes());
    }

    @Test
    void theSameStyleIsNoChange() {
        assertEquals(Answer.SAME_STYLE, StyleChoiceRules.answer(at(StyleStep.RHYTHM, true, 3), FightingStyle.DIVERGENT));
        assertFalse(Answer.SAME_STYLE.isYes());
    }

    @Test
    void nothingChangesInAFight() {
        for (boolean chosen : new boolean[] {false, true}) {
            assertEquals(Answer.IN_A_FIGHT, StyleChoiceRules.answer(
                new Situation(true, StyleStep.RHYTHM, chosen, FightingStyle.DIVERGENT, 1, 1, true), FightingStyle.STEP_IN));
        }
    }

    @Test
    void thePriceOfTheConfigIsAsked() {
        assertTrue(StyleChoiceRules.canPay(0, 0), "a price of 0 makes every change free");
        assertFalse(StyleChoiceRules.canPay(2, 3));
        assertTrue(StyleChoiceRules.canPay(3, 3));
    }
}
