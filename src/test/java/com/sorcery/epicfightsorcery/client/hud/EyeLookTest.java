package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The energy in two arcs round the eye: both sides tell the same, and the fire stays off the hearts. */
class EyeLookTest {

    private static PixelGrid arcs(float level, float effort, float reserve, long millis, boolean calm) {
        return EyeLook.arcs(new EnergyStatus(level * 100.0F, 100.0F, reserve, 0.5F, FocusBlows.NONE, new EnergyMotion.Now(false, false, 0.5F, 1.0F),
            FocusPress.Now.NOTHING, millis, calm, true, Growth.settled(1, 1), EnergyFlow.Now.still(level), effort));
    }

    private static int count(PixelGrid grid, int color, int fromX, int toX) {
        int count = 0;
        for (int y = 0; y < grid.height(); y++) {
            for (int x = fromX; x < toX; x++) {
                count += grid.at(x, y) == color ? 1 : 0;
            }
        }
        return count;
    }

    @Test
    void bothSidesFillAlikeAndMoreEnergyFillsMore() {
        int before = Integer.MAX_VALUE;
        for (int tenths = 0; tenths <= 10; tenths++) {
            float level = tenths / 10.0F;
            PixelGrid grid = arcs(level, 0.0F, 0.0F, 1000L, false);
            for (int y = 0; y < grid.height(); y++) {
                for (int x = 0; x < grid.width() / 2; x++) {
                    assertEquals(grid.at(x, y), grid.at(grid.width() - 1 - x, y), "at " + x + ", " + y);
                }
            }
            int empty = count(grid, GateArt.TRACK, 0, grid.width());
            assertTrue(empty < before, "at " + level);
            before = empty;
        }
        assertEquals(0, before);
    }

    @Test
    void theReserveIsMarkedOnBothSides() {
        PixelGrid grid = arcs(0.8F, 0.0F, 30.0F, 1000L, false);
        int half = grid.width() / 2;
        assertTrue(count(grid, GateArt.PAPER, 0, half) >= 3);
        assertEquals(count(grid, GateArt.PAPER, 0, half), count(grid, GateArt.PAPER, half, grid.width()));
        assertEquals(0, count(arcs(0.8F, 0.0F, 0.0F, 1000L, false), GateArt.PAPER, 0, grid.width()));
    }

    @Test
    void theFireBurnsOutwardsAndNeverReachesTheHotbarsSide() {
        int middle = arcs(1.0F, 0.0F, 0.0F, 0L, false).width() / 2;
        int atRest = drawn(arcs(1.0F, 0.0F, 0.0F, 0L, false));
        for (long millis = 0L; millis < 4000L; millis += 90L) {
            PixelGrid grid = arcs(1.0F, 1.0F, 0.0F, millis, false);
            assertTrue(drawn(grid) > atRest);
            for (int y = 0; y < grid.height(); y++) {
                for (int x = middle + EyeLook.WIDTH - 28 + CeHudLayout.GAP; x < grid.width(); x++) {
                    assertEquals(0, grid.at(x, y), "on the hearts at " + millis);
                }
            }
        }
        assertEquals(drawn(arcs(0.7F, 1.0F, 0.0F, 100L, true)), drawn(arcs(0.7F, 1.0F, 0.0F, 900L, true)), "still for a player who wants no flashes");
    }

    private static int drawn(PixelGrid grid) {
        return grid.width() * grid.height() - count(grid, 0, 0, grid.width());
    }
}
