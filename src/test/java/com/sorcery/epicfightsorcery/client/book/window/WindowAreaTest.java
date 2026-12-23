package com.sorcery.epicfightsorcery.client.book.window;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The way around the frame: light and shocks run along it, so it must have no gap and no jump. */
class WindowAreaTest {

    @Test
    void theWayGoesClockwiseFromTheUpperLeftCorner() {
        assertEquals(0, WindowArea.along(WindowArea.LEFT, WindowArea.TOP));
        int upperRight = WindowArea.along(WindowArea.RIGHT, WindowArea.TOP);
        int lowerRight = WindowArea.along(WindowArea.RIGHT, WindowArea.BOTTOM);
        int lowerLeft = WindowArea.along(WindowArea.LEFT, WindowArea.BOTTOM - 1);
        assertTrue(0 < upperRight && upperRight < lowerRight && lowerRight < lowerLeft && lowerLeft < WindowArea.AROUND);
    }

    @Test
    void oneStepAlongABeamIsOneStepOnTheWay() {
        for (int x = WindowArea.LEFT; x < WindowArea.RIGHT; x++) {
            assertStep(x, WindowArea.TOP, x + 1, WindowArea.TOP);
            assertStep(x, WindowArea.BOTTOM, x + 1, WindowArea.BOTTOM);
        }
        for (int y = WindowArea.TOP; y < WindowArea.BOTTOM; y++) {
            assertStep(WindowArea.LEFT, y, WindowArea.LEFT, y + 1);
            assertStep(WindowArea.RIGHT, y, WindowArea.RIGHT, y + 1);
        }
    }

    private static void assertStep(int x0, int y0, int x1, int y1) {
        assertEquals(1.0, WindowArea.between(WindowArea.along(x0, y0), WindowArea.along(x1, y1)), x0 + ", " + y0);
    }

    @Test
    void everyPlaceHasAWayInRange() {
        for (int y = 0; y < WindowArea.HEIGHT; y++) {
            for (int x = 0; x < WindowArea.WIDTH; x++) {
                int along = WindowArea.along(x, y);
                assertTrue(along >= 0 && along < WindowArea.AROUND, x + ", " + y + ": " + along);
            }
        }
    }

    @Test
    void theShorterWayIsTaken() {
        assertEquals(10.0, WindowArea.between(5, WindowArea.AROUND - 5));
        assertEquals(WindowArea.AROUND / 2.0, WindowArea.between(0, WindowArea.AROUND / 2.0));
    }

    @Test
    void theWindowWithoutItsAirFitsTheSmallestScreen() {
        assertEquals(320, WindowArea.WIDTH - 2 * WindowArea.AIR);
        assertEquals(240, WindowArea.HEIGHT - 2 * WindowArea.AIR);
    }
}
