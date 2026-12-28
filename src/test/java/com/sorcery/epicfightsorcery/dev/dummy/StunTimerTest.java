package com.sorcery.epicfightsorcery.dev.dummy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

/** The training dummy's stun is measured from its first tick to its last and told once. */
class StunTimerTest {

    @Test
    void aStunIsToldOnceWhenItEndsWithItsLength() {
        StunTimer timer = new StunTimer();
        assertFalse(timer.tick(false).isPresent(), "nothing to tell while nothing happens");
        for (int tick = 0; tick < 18; tick++) {
            assertFalse(timer.tick(true).isPresent(), "a stun is told when it ends, not while it lasts");
        }
        assertEquals(OptionalInt.of(18), timer.tick(false));
        assertFalse(timer.tick(false).isPresent(), "one stun, one answer");
    }

    @Test
    void twoStunsWithAGapAreMeasuredApart() {
        StunTimer timer = new StunTimer();
        timer.tick(true);
        timer.tick(true);
        assertEquals(OptionalInt.of(2), timer.tick(false));
        timer.tick(true);
        assertEquals(OptionalInt.of(1), timer.tick(false));
    }

    @Test
    void stunsWithoutAGapAreOneStun() {
        StunTimer timer = new StunTimer();
        // A flinch of 5 ticks and, with no free tick between, a stun of 16.
        for (int tick = 0; tick < 21; tick++) {
            timer.tick(true);
        }
        assertEquals(OptionalInt.of(21), timer.tick(false));
    }
}
