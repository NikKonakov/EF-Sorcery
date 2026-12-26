package com.sorcery.epicfightsorcery.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Until when a press of the energy key still strengthens a special that has landed, and how Return Blow splits its price. */
class StrengthenedRulesTest {

    @Test
    void aPressCountsForHalfASecondAfterTheBlow() {
        assertTrue(StrengthenedRules.isInTime(100L, 100L, 0.5), "in the tick of the blow");
        assertTrue(StrengthenedRules.isInTime(110L, 100L, 0.5), "half a second later");
        assertFalse(StrengthenedRules.isInTime(111L, 100L, 0.5), "a tick more");
    }

    @Test
    void withoutABlowThereIsNothingToRepeat() {
        assertFalse(StrengthenedRules.isInTime(5L, StrengthenedRules.NEVER, 0.5));
        // A clock that was set back must not hold the time open for ever.
        assertFalse(StrengthenedRules.isInTime(90L, 100L, 0.5));
    }

    @Test
    void theSwitchAtZeroLeavesOnlyTheTickOfTheBlow() {
        assertTrue(StrengthenedRules.isInTime(100L, 100L, 0.0));
        assertFalse(StrengthenedRules.isInTime(101L, 100L, 0.0));
    }

    @Test
    void aLatePressMovesNothing() {
        assertEquals(20, StrengthenedRules.ticksLeft(20, 100L, 100L));
        // Pressed 8 ticks late, the second heel comes when it would have come anyway.
        assertEquals(12, StrengthenedRules.ticksLeft(20, 108L, 100L));
        // With a delay shorter than the time to press in, it comes in the next tick.
        assertEquals(1, StrengthenedRules.ticksLeft(5, 108L, 100L));
    }

    @Test
    void theThreePartsAreTheWholePrice() {
        for (float jab : new float[] {0.0F, 0.1F, 0.25F, 0.5F}) {
            float whole = StrengthenedRules.echoPart(0, jab) + StrengthenedRules.echoPart(1, jab) + StrengthenedRules.echoPart(2, jab);
            assertEquals(1.0F, whole, 0.0001F, "with " + jab + " for a jab");
        }
        assertEquals(0.5F, StrengthenedRules.echoPart(2, 0.25F), 0.0001F, "the last blow");
    }

    @Test
    void aSettingOutsideTheRangeNeverMakesAPartNegative() {
        assertEquals(0.0F, StrengthenedRules.echoPart(2, 0.9F), 0.0001F, "too much for the jabs");
        assertEquals(1.0F, StrengthenedRules.echoPart(2, -1.0F), 0.0001F, "less than nothing for the jabs");
    }
}
