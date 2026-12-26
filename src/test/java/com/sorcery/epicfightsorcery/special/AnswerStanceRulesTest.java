package com.sorcery.epicfightsorcery.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.special.AnswerStanceRules.Outcome;
import com.sorcery.epicfightsorcery.special.CounterRules.Incoming;
import org.junit.jupiter.api.Test;

/** The plain rules of Base's answer stance: {@link AnswerStanceRules}. */
class AnswerStanceRulesTest {

    /** Seconds he waits here; the setting is for the playtest. */
    private static final float WAIT = 1.0F;
    /** Blocks between the two: as near as a zombie comes. */
    private static final double NEAR = 1.2;

    @Test
    void aBlowFromTheFrontIsAnswered() {
        assertEquals(Outcome.ANSWERS, AnswerStanceRules.meets(Incoming.CLOSE_BLOW, NEAR, true, 0.0F, WAIT));
        assertEquals(Outcome.ANSWERS, AnswerStanceRules.meets(Incoming.CLOSE_BLOW, NEAR, true, WAIT, WAIT));
    }

    /** The wind-up is open: what he does not face hits him. */
    @Test
    void aBlowFromBehindHitsHim() {
        assertEquals(Outcome.HITS_HIM, AnswerStanceRules.meets(Incoming.CLOSE_BLOW, NEAR, false, 0.3F, WAIT));
    }

    @Test
    void aBlowFromFurtherThanHisFistsHitsHim() {
        assertEquals(Outcome.HITS_HIM, AnswerStanceRules.meets(Incoming.CLOSE_BLOW, CounterRules.REACH + 0.5, true, 0.3F, WAIT));
    }

    @Test
    void noBareHandGuardStopsAShot() {
        assertEquals(Outcome.HITS_HIM, AnswerStanceRules.meets(Incoming.SHOT, NEAR, true, 0.3F, WAIT));
        assertEquals(Outcome.HITS_HIM, AnswerStanceRules.meets(Incoming.ANYTHING_ELSE, NEAR, true, 0.3F, WAIT));
    }

    @Test
    void afterTheWaitNobodyIsAnswered() {
        assertEquals(Outcome.NOBODY_STRUCK, AnswerStanceRules.meets(Incoming.CLOSE_BLOW, NEAR, true, WAIT + 0.05F, WAIT));
    }

    /** One rest for both ways into Return Blow, and that special is one of those that have a rest at all. */
    @Test
    void itRestsTogetherWithReturnBlow() {
        assertEquals(SpecialMove.RETURN_BLOW, AnswerStanceRules.RESTS_WITH);
        assertTrue(SpecialCooldown.MOVES.contains(AnswerStanceRules.RESTS_WITH));
    }

    /** The clip of the held pose is not in the mod, and no other clip stands in for it: until then no key gives the stance. */
    @Test
    void nothingStartsItBeforeItsPoseIsThere() {
        assertFalse(AnswerStanceRules.HELD_POSE_IS_THERE);
        assertFalse(AnswerStanceRules.mayBegin(false));
        assertFalse(AnswerStanceRules.mayBegin(true));
    }
}
