package com.sorcery.epicfightsorcery.combat.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RunAimRulesTest {

    private static final double CONE = 90.0;
    private static final double FOLLOWS = 45.0;

    @Test
    void theShortWayRound() {
        assertEquals(20.0F, RunAimRules.between(170.0F, -170.0F), 0.001F);
        assertEquals(-20.0F, RunAimRules.between(-170.0F, 170.0F), 0.001F);
        assertEquals(0.0F, RunAimRules.between(-10.0F, 350.0F), 0.001F);
        // A player who has turned round many times has a yaw of thousands.
        assertEquals(30.0F, RunAimRules.between(3600.0F, 30.0F), 0.001F);
        assertEquals(-30.0F, RunAimRules.between(-3600.0F, -30.0F), 0.001F);
    }

    /** Ninety degrees are forty-five to each side. */
    @Test
    void onlyWhoIsInFrontIsAimedAt() {
        assertTrue(RunAimRules.isInFront(45.0F, CONE), "the edge belongs to it");
        assertTrue(RunAimRules.isInFront(-45.0F, CONE));
        assertFalse(RunAimRules.isInFront(46.0F, CONE));
        assertFalse(RunAimRules.isInFront(-46.0F, CONE));
        assertFalse(RunAimRules.isInFront(0.0F, 0.0), "the setting 0 turns it off");
    }

    /** From the look to somebody at the edge of the cone: a turn of two ticks, and no further than to him. */
    @Test
    void heTurnsTickByTickAndNotPastHim() {
        float yaw = 0.0F;
        float before = yaw;
        for (int tick = 1; tick <= 2; tick++) {
            yaw = RunAimRules.turned(yaw, 44.0F, 44.0F, FOLLOWS);
            assertTrue(yaw - before <= RunAimRules.TURNS_IN_A_TICK, "it jumps by " + (yaw - before));
            before = yaw;
        }
        assertEquals(44.0F, yaw, 0.001F);
        assertEquals(44.0F, RunAimRules.turned(yaw, 44.0F, 44.0F, FOLLOWS), 0.001F);
    }

    /** He goes after a step aside, and not after somebody who runs round him. */
    @Test
    void heFollowsAStepAsideAndNoCircle() {
        assertEquals(15.0F, RunAimRules.turned(0.0F, 0.0F, 15.0F, FOLLOWS), 0.001F);
        float yaw = 0.0F;
        for (int tick = 0; tick < 20; tick++) {
            yaw = RunAimRules.turned(yaw, 0.0F, 120.0F, FOLLOWS);
        }
        assertEquals(45.0F, yaw, 0.001F);
        assertEquals(0.0F, RunAimRules.turned(0.0F, 0.0F, 120.0F, 0.0), 0.001F, "the setting 0 only aims at the press");
    }

    @Test
    void theLastMomentBeforeTheBlowIsFixed() {
        assertTrue(RunAimRules.stillTurns(0.20F, 0.65F, 0.15));
        assertFalse(RunAimRules.stillTurns(0.15F, 0.65F, 0.15));
        assertFalse(RunAimRules.stillTurns(0.0F, 0.65F, 0.0));
    }

    /** The Powerhouse right in front of somebody winds up for less than two tenths of a second: he turns all the same. */
    @Test
    void aShortWindUpLeavesTimeToTurn() {
        assertTrue(RunAimRules.stillTurns(0.08F, 0.18F, 0.15));
        assertFalse(RunAimRules.stillTurns(0.03F, 0.18F, 0.15));
    }
}
