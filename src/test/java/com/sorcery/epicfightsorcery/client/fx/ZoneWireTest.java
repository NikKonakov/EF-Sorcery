package com.sorcery.epicfightsorcery.client.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.fx.ZoneWire.Wire;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** The wire at the edge of the screen in the Zone: closed, always at the frame, never still, and in pieces before the end. */
class ZoneWireTest {

    private static final int ROUND = 746;

    private static Wire wire(double secondsLeft, double seconds, boolean calm) {
        return new Wire(ROUND, ROUND, secondsLeft, seconds, calm);
    }

    private static long there(Wire wire) {
        return IntStream.range(0, ROUND).filter(wire::isThere).count();
    }

    @Test
    void itStaysAtTheFrameAndHasNoTear() {
        for (double seconds = 0.0; seconds < 3.0; seconds += 0.13) {
            for (boolean calm : new boolean[] {false, true}) {
                Wire wire = wire(5.0, seconds, calm);
                for (int along = 0; along < ROUND; along++) {
                    double here = wire.inwards(along);
                    assertTrue(here >= ZoneWire.LEAST && here <= ZoneWire.MOST, "in from the edge: " + here);
                    assertEquals(here, wire.inwards((along + 1) % ROUND), 2.5, "from pixel " + along + " to the next");
                }
            }
        }
    }

    @Test
    void itIsWholeUntilTheLastTwoSeconds() {
        assertEquals(ROUND, there(wire(2.0, 7.7, false)));
        assertEquals(ROUND, there(wire(60.0, 7.7, true)));
        assertTrue(there(wire(1.9, 7.7, false)) < ROUND);
        assertTrue(there(wire(0.1, 7.7, false)) < ROUND / 2);
        assertTrue(there(wire(0.1, 7.7, false)) > 0);
    }

    @Test
    void forWhoWantsNoFlashesWhatHasBrokenStaysBroken() {
        for (int along = 0; along < ROUND; along++) {
            if (!wire(1.5, 7.0, true).isThere(along)) {
                assertFalse(wire(0.5, 8.0, true).isThere(along), "back again: pixel " + along);
            }
        }
    }

    @Test
    void forWhoWantsNoFlashesItGlides() {
        for (int along = 0; along < ROUND; along++) {
            assertEquals(wire(5.0, 1.00, true).inwards(along), wire(5.0, 1.02, true).inwards(along), 0.5);
        }
    }

    @Test
    void twoBrightPlacesRunRound() {
        long now = IntStream.range(0, ROUND).filter(wire(5.0, 1.0, false)::isBright).count();
        assertTrue(now > 55 && now < 70, "bright pixels: " + now);
        assertTrue(IntStream.range(0, ROUND).anyMatch(along -> wire(5.0, 1.0, false).isBright(along) && !wire(5.0, 1.3, false).isBright(along)));
    }
}
