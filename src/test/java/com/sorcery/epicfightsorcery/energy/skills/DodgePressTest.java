package com.sorcery.epicfightsorcery.energy.skills;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Which press of the dodge key breaks a stun. Epic Fight repeats a refused press in the eight ticks after it. */
class DodgePressTest {

    /** One tick of the client: Epic Fight asks in it, and then the tick ends. */
    private static boolean tick(DodgePress press, long tick, boolean keyDown, boolean held) {
        boolean asks = press.asks(tick, keyDown, held);
        press.tick(keyDown);
        return asks;
    }

    @Test
    void aPressInTheStunCounts() {
        DodgePress press = new DodgePress();
        assertTrue(tick(press, 10, true, true));
        assertTrue(press.isFresh());
        // The same press, asked again.
        assertTrue(tick(press, 11, true, true));
        assertFalse(press.isFresh());
    }

    @Test
    void aDodgeThatCameTooLateDoesNotBreakTheStunItRanInto() {
        DodgePress press = new DodgePress();
        assertFalse(tick(press, 10, true, false));
        for (long tick = 11; tick <= 18; tick++) {
            assertFalse(tick(press, tick, tick < 14, true), "tick " + tick);
        }
    }

    @Test
    void aSecondPressWhileTheFirstIsStillRepeatedCounts() {
        DodgePress press = new DodgePress();
        assertFalse(tick(press, 10, true, false));
        assertFalse(tick(press, 11, false, true));
        assertTrue(tick(press, 12, true, true));
    }

    @Test
    void aTapTooShortToBeSeenDownCounts() {
        DodgePress press = new DodgePress();
        assertFalse(tick(press, 10, true, false));
        press.tick(false);
        assertTrue(tick(press, 30, false, true));
    }

    @Test
    void askedTwiceInOneTickIsOnePress() {
        DodgePress press = new DodgePress();
        assertTrue(press.asks(10, true, true));
        assertTrue(press.isFresh());
        assertTrue(press.asks(10, true, true));
        assertFalse(press.isFresh());
    }

    @Test
    void anotherWorldBeginsWithAnotherClock() {
        DodgePress press = new DodgePress();
        assertFalse(tick(press, 5000, true, false));
        press.tick(false);
        assertTrue(tick(press, 3, false, true));
    }
}
