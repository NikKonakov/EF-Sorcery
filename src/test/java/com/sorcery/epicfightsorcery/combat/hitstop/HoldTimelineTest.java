package com.sorcery.epicfightsorcery.combat.hitstop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Proves when a held picture stands still, how it catches up, and that it always ends. Times are in ticks. */
class HoldTimelineTest {

    @Test
    void itStandsStillThenCatchesUpThenIsOver() {
        // 0.1 s = 2 ticks of hold, then 0.06 s = 1.2 ticks to catch up.
        HoldTimeline hold = new HoldTimeline(100.5, 0.1F);
        assertEquals(1.0F, hold.heldShare(100.5));
        assertEquals(1.0F, hold.heldShare(102.4));
        assertTrue(hold.isHolding(102.4));
        assertFalse(hold.isHolding(102.6));
        assertFalse(hold.isOver(102.6));
        assertFalse(hold.isHolding(102.5), "exactly at its end");
        assertEquals(0.25F, hold.heldShare(103.1), 1.0E-3F);
        assertTrue(hold.isOver(103.8));
        assertEquals(0.0F, hold.heldShare(103.8));
    }

    @Test
    void theHeldShareOnlyEverFalls() {
        HoldTimeline hold = new HoldTimeline(0.0, 0.5F);
        float before = 1.0F;
        for (double now = 0.0; now < 20.0; now += 0.05) {
            float share = hold.heldShare(now);
            assertTrue(share <= before && share >= 0.0F, "at " + now);
            before = share;
        }
        assertEquals(0.0F, before, "the hold never ended");
    }

    @Test
    void manyLightHitsAreNotAddedUp() {
        HoldTimeline hold = new HoldTimeline(0.0, 0.05F);
        for (int hit = 1; hit <= 5; hit++) {
            hold.alsoHold(hit * 0.15, 0.05F);
        }
        assertTrue(hold.isHolding(0.9));
        assertFalse(hold.isHolding(1.01), "five light hits were added up");
    }

    @Test
    void aHeavierHitGetsItsFullLengthAndALighterOneDoesNotCutIt() {
        // A last punch holds for 2 ticks; one tick later the second impact asks for 3.
        HoldTimeline hold = new HoldTimeline(10.0, 0.1F);
        hold.alsoHold(11.0, 0.15F);
        assertTrue(hold.isHolding(13.9));
        assertFalse(hold.isHolding(14.01));
        hold.alsoHold(12.0, 0.05F);
        // The same weight again: no longer either.
        hold.alsoHold(13.0, 0.15F);
        assertTrue(hold.isHolding(13.9));
        assertFalse(hold.isHolding(14.01));
    }
}
