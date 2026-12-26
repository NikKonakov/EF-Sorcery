package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The golden corners that show the mix of attack and defence over every look of the display. */
class FocusSignsMarkTest {

    private static Set<Long> pixels(int width, int height) {
        Set<Long> pixels = new HashSet<>();
        FocusSignsMark.corners((x0, y0, x1, y1, color) -> {
            assertTrue(x0 >= 0 && y0 >= 0 && x1 <= width && y1 <= height, "a corner leaves the display: " + x0 + ", " + y0 + " to " + x1 + ", " + y1);
            for (int x = x0; x < x1; x++) {
                for (int y = y0; y < y1; y++) {
                    assertTrue(pixels.add((long) x << 32 | y), "a pixel is drawn twice, which would show with a see-through colour");
                }
            }
        }, width, height, 0xFFFFFFFF);
        return pixels;
    }

    @Test
    void fourCornersStandInsideTheDisplayAndNowhereElse() {
        int width = 60;
        int height = 20;
        Set<Long> pixels = pixels(width, height);
        // Each corner is two legs that share one pixel.
        assertEquals(4 * (2 * FocusSignsMark.LEG - 1), pixels.size());
        for (int[] corner : new int[][] {{0, 0}, {width - 1, 0}, {0, height - 1}, {width - 1, height - 1}}) {
            assertTrue(pixels.contains((long) corner[0] << 32 | corner[1]), "no pixel in the corner " + corner[0] + ", " + corner[1]);
        }
        assertTrue(!pixels.contains((long) (width / 2) << 32 | 0), "the edge between two corners stays free");
    }

    @Test
    void aDisplayTooSmallForCornersGetsNone() {
        assertTrue(pixels(2 * FocusSignsMark.LEG - 1, 40).isEmpty());
        assertTrue(pixels(40, 2 * FocusSignsMark.LEG - 1).isEmpty());
    }

    @Test
    void theGoldBreathesAndStaysSteadyForWhoTurnedFlashesOff() {
        int lowest = 255;
        int highest = 0;
        for (long millis = 0L; millis < FocusSignsMark.BREATH_MILLIS; millis += 10L) {
            int color = FocusSignsMark.color(millis, false);
            assertEquals(GateArt.GOLD & 0x00FFFFFF, color & 0x00FFFFFF, "only the strength changes, never the gold");
            int alpha = color >>> 24;
            lowest = Math.min(lowest, alpha);
            highest = Math.max(highest, alpha);
        }
        assertTrue(lowest >= 120 && lowest < 140, "at its weakest it is still half there: " + lowest);
        assertTrue(highest > 250, "at its strongest it is full: " + highest);
        assertEquals(FocusSignsMark.color(0L, true), FocusSignsMark.color(450L, true));
    }
}
