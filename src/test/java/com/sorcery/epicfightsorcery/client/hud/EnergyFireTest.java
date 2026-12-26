package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The end of the energy moves a little and never lies about the level by more than its sway. */
class EnergyFireTest {

    private static final int WIDTH = 56;
    private static final int HEIGHT = 7;
    private static final int ROOM = 10;
    private static final int EMPTY = GateArt.TRACK;

    private static PixelGrid bar(EnergyFlow.Now flow, float seconds, boolean calm) {
        PixelGrid grid = new PixelGrid(WIDTH + 2, HEIGHT + 2);
        grid.fill(1, 1, WIDTH + 1, HEIGHT + 1, EMPTY);
        EnergyFire.bar((x0, y0, x1, y1, color) -> {
            assertTrue(x0 >= 1 && y0 >= 1 && x1 <= WIDTH + 1 && y1 <= HEIGHT + 1, "it stays in the bar");
            grid.fill(x0, y0, x1, y1, color);
        }, 1, 1, WIDTH, HEIGHT, row -> GateArt.ENERGY_BASE, EMPTY, flow, seconds, calm);
        return grid;
    }

    private static String pixels(PixelGrid grid) {
        StringBuilder all = new StringBuilder();
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) {
                all.append(grid.at(x, y)).append(',');
            }
        }
        return all.toString();
    }

    @Test
    void theEndSwaysRoundTheTrueLevel() {
        EnergyFlow.Now flow = EnergyFlow.Now.still(0.5F);
        for (int step = 0; step < 200; step++) {
            PixelGrid grid = bar(flow, step * 0.07F, false);
            for (int row = 1; row <= HEIGHT; row++) {
                assertNotEquals(EMPTY, grid.at(WIDTH / 2 - 1, row), "full up to the level");
                assertEquals(EMPTY, grid.at(WIDTH / 2 + 9, row), "empty beyond its fire");
            }
        }
    }

    @Test
    void itMovesAndStandsStillWithoutFlashes() {
        EnergyFlow.Now flow = EnergyFlow.Now.still(0.5F);
        assertNotEquals(pixels(bar(flow, 1.0F, false)), pixels(bar(flow, 2.0F, false)));
        assertEquals(pixels(bar(flow, 1.0F, true)), pixels(bar(flow, 2.0F, true)));
    }

    @Test
    void aSpentPieceStandsApart() {
        PixelGrid grid = bar(new EnergyFlow.Now(0.3F, 0.3F, 0.0F, 0.7F, 0.0F, -1.0F), 1.0F, false);
        int inPiece = 1 + Math.round(0.5F * WIDTH);
        for (int row = 1; row <= HEIGHT; row++) {
            assertNotEquals(EMPTY, grid.at(inPiece, row));
        }
    }

    @Test
    void anEmptyAndAFullBarHaveNoEnd() {
        for (int step = 0; step < 50; step++) {
            assertEquals(EMPTY, bar(EnergyFlow.Now.still(0.0F), step * 0.1F, false).at(1, 3));
        }
        assertEquals(pixels(bar(EnergyFlow.Now.still(1.0F), 1.0F, false)), pixels(bar(EnergyFlow.Now.still(1.0F), 2.0F, false)));
    }

    @Test
    void theFireOverTheBarStaysInItsRoom() {
        int highest = 0;
        for (float level = 0.02F; level <= 1.0F; level += 0.07F) {
            for (int step = 0; step < 60; step++) {
                int[] top = {ROOM};
                EnergyFire.flame((x0, y0, x1, y1, color) -> {
                    assertTrue(x0 >= 0 && x1 <= WIDTH && y1 <= ROOM);
                    top[0] = Math.min(top[0], y0);
                }, 0, ROOM, WIDTH, new EnergyFlow.Now(level, 0.0F, 1.0F, level, 1.0F, -1.0F), step * 0.13F, false);
                highest = Math.max(highest, ROOM - top[0]);
            }
        }
        assertEquals(EnergyFire.TALLEST_FLAME, highest);
    }

    @Test
    void aFullPoolGlowsAndFlashesOnlyWhereThatIsAllowed() {
        EnergyFlow.Now fresh = new EnergyFlow.Now(1.0F, 1.0F, 0.0F, 1.0F, 1.0F, 0.0F);
        EnergyFlow.Now settled = EnergyFlow.Now.still(1.0F);
        assertTrue(EnergyFire.veil(fresh, false) >>> 24 > EnergyFire.veil(settled, false) >>> 24);
        assertEquals(EnergyFire.veil(settled, true), EnergyFire.veil(fresh, true));
        assertNotEquals(EnergyFire.veil(EnergyFlow.Now.still(0.98F), false), EnergyFire.veil(settled, false));
    }
}
