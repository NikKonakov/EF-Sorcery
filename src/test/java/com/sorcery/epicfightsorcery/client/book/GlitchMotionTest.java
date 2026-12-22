package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The ghost of the Technique tab floats and tears, and never flashes. */
class GlitchMotionTest {

    private static final int HALF_A_MINUTE = 30_000;

    @Test
    void itFloatsUpAndDown() {
        int highest = 0;
        int lowest = 0;
        for (int time = 0; time < HALF_A_MINUTE; time += 10) {
            highest = Math.max(highest, GlitchMotion.lift(time));
            lowest = Math.min(lowest, GlitchMotion.lift(time));
        }
        assertEquals(2, highest);
        assertEquals(-2, lowest);
    }

    @Test
    void itTearsNowAndThenAndIsWholeMostOfTheTime() {
        int torn = 0;
        int slipped = 0;
        int moments = 0;
        for (int time = 0; time < HALF_A_MINUTE; time += 10) {
            moments++;
            boolean anySlip = false;
            for (int band = 0; band < GlitchMotion.BANDS; band++) {
                int slip = GlitchMotion.slip(band, time);
                assertTrue(Math.abs(slip) <= 4, "a band slipped " + slip);
                assertTrue(slip == 0 || GlitchMotion.tearing(time), "a band slipped while nothing tears");
                anySlip |= slip != 0;
            }
            torn += GlitchMotion.tearing(time) ? 1 : 0;
            slipped += anySlip ? 1 : 0;
        }
        assertTrue(torn > 0 && torn * 4 < moments, torn + " of " + moments + " moments are torn");
        assertTrue(slipped * 10 > torn * 9, "a tear is hardly ever seen");
    }

    @Test
    void itsBrightnessNeverJumps() {
        for (int time = 0; time < HALF_A_MINUTE; time += 50) {
            double change = GlitchMotion.strength(time + 50) - GlitchMotion.strength(time);
            assertTrue(Math.abs(change) < 0.02, "the brightness jumps at " + time);
            assertTrue(GlitchMotion.strength(time) > 0.25 && GlitchMotion.strength(time) < 0.7);
        }
    }
}
