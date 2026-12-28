package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The run of the Powerhouse in the Zone and the heap before him. */
class ZoneRollerRulesTest {

    @Test
    void itsMomentsAreInOrder() {
        assertTrue(ZoneRollerRules.STAMPS < ZoneRollerRules.STANDS_FROM && ZoneRollerRules.STANDS_UNTIL < ZoneRollerRules.SETS_OUT, "the stance");
        assertTrue(ZoneRollerRules.SETS_OUT < ZoneRollerRules.STRIKES_AT_LAST && ZoneRollerRules.STRIKES_AT_LAST < ZoneRollerRules.ENDS, "the run");
        assertTrue(ZoneRollerRules.GATHERS < ZoneRollerRules.HITS, "the blow");
    }

    @Test
    void hisFeetComeDownFourTimesInTheRun() {
        assertEquals(0, ZoneRollerRules.stepsUntil(ZoneRollerRules.SETS_OUT));
        assertEquals(4, ZoneRollerRules.stepsUntil(ZoneRollerRules.STRIKES_AT_LAST));
    }

    @Test
    void theNextOneHangsFurtherAndNobodyTooFar() {
        assertTrue(ZoneRollerRules.keptAhead(1) > ZoneRollerRules.keptAhead(0));
        assertEquals(ZoneRollerRules.keptAhead(20), ZoneRollerRules.keptAhead(9), 0.001);
    }

    @Test
    void theHeapRunsOnWhenHeStops() {
        assertEquals(ZoneRollerRules.keptAhead(0), ZoneRollerRules.runsOn(0, 0.0F), 0.001);
        assertTrue(ZoneRollerRules.runsOn(0, ZoneRollerRules.GATHERS) > ZoneRollerRules.keptAhead(0) + 0.2);
    }
}
