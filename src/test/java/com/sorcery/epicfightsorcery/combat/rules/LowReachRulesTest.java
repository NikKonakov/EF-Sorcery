package com.sorcery.epicfightsorcery.combat.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** He stands on a floor at height 10 and is 1.8 blocks high; the boxes end a tenth of a block above the floor. */
class LowReachRulesTest {

    private static final double FLOOR = 10.0;
    private static final double HEAD = 11.8;
    private static final double OPEN = Double.POSITIVE_INFINITY;

    private static double top(double feet, double height, double ceiling) {
        return LowReachRules.top(FLOOR, HEAD, 0.1, feet, feet + height, ceiling);
    }

    @Test
    void whoeverIsLowCountsUpToHisHead() {
        assertEquals(HEAD, top(10.0, 0.5, OPEN), "a small slime");
        assertEquals(HEAD, top(10.0, 0.3, OPEN), "a silverfish");
        assertEquals(HEAD, top(9.5, 0.9, OPEN), "a spider on a slab under him");
        assertEquals(HEAD, top(11.0, 0.5, OPEN), "a slime on a block");
    }

    @Test
    void nobodyIsMadeLower() {
        assertEquals(12.9, top(10.0, 2.9, OPEN), "an enderman");
    }

    @Test
    void anotherFloorIsNotReached() {
        assertEquals(9.5, top(9.0, 0.5, OPEN), "one block down, under an edge");
        assertEquals(10.9, top(9.0, 1.9, OPEN), "a zombie one block down is as high as it is");
        assertEquals(10.08, top(9.95, 0.13, OPEN), 1.0E-9, "lower than the boxes go");
    }

    /** Under a slab or a table the blow ends at its lower side. */
    @Test
    void noBlowGoesThroughABlock() {
        assertEquals(10.5, top(10.0, 0.3, 10.5));
        assertEquals(10.9, top(10.0, 0.9, 10.9));
    }

    @Test
    void theSettingCanLeaveTheBoxesAsDrawn() {
        assertEquals(10.5, LowReachRules.top(FLOOR, HEAD, 2.0, 10.0, 10.5, OPEN));
    }
}
