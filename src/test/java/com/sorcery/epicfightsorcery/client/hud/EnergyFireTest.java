package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The end of the energy never lies about the level, and the fire over it stays in its room. */
class EnergyFireTest {

    private static final int WIDTH = 56;
    private static final int HEIGHT = 7;
    private static final int ROOM = 10;
    private static final int EMPTY = GateArt.TRACK;

    private static PixelGrid bar(EnergyFlow.Now flow, boolean calm) {
        PixelGrid grid = new PixelGrid(WIDTH + 2, HEIGHT + 2);
        grid.fill(1, 1, WIDTH + 1, HEIGHT + 1, EMPTY);
        EnergyFire.bar((x0, y0, x1, y1, color) -> {
            assertTrue(x0 >= 1 && y0 >= 1 && x1 <= WIDTH + 1 && y1 <= HEIGHT + 1, "it stays in the bar");
            grid.fill(x0, y0, x1, y1, color);
        }, 1, 1, WIDTH, HEIGHT, row -> GateArt.ENERGY_BASE, EMPTY, flow, calm);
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
    void theEndIsStraightAndStandsAtTheLevel() {
        for (int filled = 1; filled < WIDTH; filled++) {
            PixelGrid grid = bar(EnergyFlow.Now.still((float) filled / WIDTH), false);
            for (int row = 1; row <= HEIGHT; row++) {
                assertNotEquals(EMPTY, grid.at(filled, row), "the last filled column of " + filled);
                assertEquals(EMPTY, grid.at(filled + 1, row), "the first empty one of " + filled);
            }
        }
    }

    /** How many pixels burn over the bar, added up over two seconds, and the pixels of the last picture. */
    private static int burning(float level, float heat, boolean calm, int room, StringBuilder last) {
        int all = 0;
        for (int step = 0; step < 30; step++) {
            PixelGrid grid = new PixelGrid(WIDTH, room + HEIGHT);
            EnergyFire.burn((x0, y0, x1, y1, color) -> {
                assertTrue(x0 >= 0 && y0 >= 0 && x1 <= Math.round(level * WIDTH) - 2 && y1 <= room + HEIGHT, "over the fill and in its room, the end stays calm");
                grid.fill(x0, y0, x1, y1, color);
            }, 0, room, WIDTH, HEIGHT, room, level, heat, step * 0.07F, calm);
            for (int i = 0; i < WIDTH * room; i++) {
                all += grid.at(i % WIDTH, i / WIDTH) == 0 ? 0 : 1;
            }
            last.setLength(0);
            last.append(pixels(grid));
        }
        return all;
    }

    @Test
    void theFasterTheSpendingTheMoreItBurnsAndAtRestNothingDoes() {
        StringBuilder last = new StringBuilder();
        int before = 0;
        assertEquals(0, burning(0.8F, 0.0F, false, 13, last));
        for (float heat : new float[] {0.2F, 0.5F, 1.0F}) {
            int now = burning(0.8F, heat, false, 13, last);
            assertTrue(now > before, "heat " + heat);
            before = now;
        }
        for (float level : new float[] {0.0F, 0.02F, 0.05F, 1.0F}) {
            burning(level, 1.0F, false, 4, last);
        }
    }

    @Test
    void theFireStandsStillWithoutFlashes() {
        StringBuilder first = new StringBuilder();
        StringBuilder second = new StringBuilder();
        for (int step = 0; step < 2; step++) {
            PixelGrid grid = new PixelGrid(WIDTH, 13 + HEIGHT);
            EnergyFire.burn(grid::fill, 0, 13, WIDTH, HEIGHT, 13, 0.7F, 1.0F, 1.0F + step, true);
            (step == 0 ? first : second).append(pixels(grid));
        }
        assertEquals(first.toString(), second.toString());
    }

    @Test
    void aSpentPieceStandsApart() {
        PixelGrid grid = bar(new EnergyFlow.Now(0.3F, 0.3F, 0.0F, 0.7F, 0.0F, -1.0F), false);
        int inPiece = 1 + Math.round(0.5F * WIDTH);
        for (int row = 1; row <= HEIGHT; row++) {
            assertNotEquals(EMPTY, grid.at(inPiece, row));
        }
    }

    @Test
    void anEmptyAndAFullBarHaveNoEnd() {
        assertEquals(EMPTY, bar(EnergyFlow.Now.still(0.0F), false).at(1, 3));
        PixelGrid full = bar(EnergyFlow.Now.still(1.0F), false);
        assertEquals(full.at(WIDTH - 1, 3), full.at(WIDTH, 3), "no light edge where nothing is missing");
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
