package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The plain bars: what grows on their corners stays beside them, and an activated Focus has a shape of its own. */
class PlainLookTest {

    private static PixelGrid ornaments(Growth growth, boolean calm) {
        EnergyStatus status = new EnergyStatus(57.0F, 100.0F, 30.0F, 0.0F, FocusBlows.NONE, new EnergyMotion.Now(false, false, 0.0F, 1.0F),
            FocusPress.Now.NOTHING, 1234L, calm, true, growth, EnergyFlow.Now.still(0.57F), 0.0F);
        PixelGrid grid = new PixelGrid(PlainLook.WIDTH, PlainLook.HEIGHT, 10);
        PlainLook.ornaments(grid::fill, PlainLook.WIDTH, status);
        return grid;
    }

    private static int count(PixelGrid grid, boolean onlyWhite) {
        int count = 0;
        for (int y = -grid.margin(); y < grid.height() + grid.margin(); y++) {
            for (int x = -grid.margin(); x < grid.width() + grid.margin(); x++) {
                count += onlyWhite ? grid.at(x, y) == GateArt.WHITE ? 1 : 0 : grid.at(x, y) != 0 ? 1 : 0;
            }
        }
        return count;
    }

    @Test
    void everyStepSetsMoreOnTheCornersAndTheFirstNothing() {
        assertEquals(0, count(ornaments(Growth.settled(0, 0), false), false));
        int energyBefore = 0;
        int styleBefore = 0;
        for (int step = 1; step < Growth.STEPS; step++) {
            int energy = count(ornaments(Growth.settled(0, step), false), false);
            int style = count(ornaments(Growth.settled(step, 0), false), false);
            assertTrue(energy > energyBefore && style > styleBefore, "step " + step);
            energyBefore = energy;
            styleBefore = style;
        }
    }

    @Test
    void theyLeaveTheBarsAndTheNumbersFreeAndReachNoFurtherThanTheDisplaysPlaceAllows() {
        for (int step = 1; step < Growth.STEPS; step++) {
            PixelGrid grid = ornaments(Growth.settled(step, step), false);
            for (int y = -grid.margin(); y < grid.height() + grid.margin(); y++) {
                for (int x = -grid.margin(); x < grid.width() + grid.margin(); x++) {
                    boolean onTheEdge = x < 3 || y < 3 || y >= PlainLook.HEIGHT - 3;
                    boolean near = x >= -GateFrame.BESIDE && y < PlainLook.HEIGHT + GateFrame.BELOW;
                    assertTrue(grid.at(x, y) == 0 || onTheEdge && near, "step " + step + " at " + x + ", " + y);
                }
            }
        }
    }

    @Test
    void aNewStepShinesOnlyWhereFlashesAreAllowed() {
        Growth news = new Growth(new Growth.Rung(2, 1, 0.7F), new Growth.Rung(2, 1, 0.7F));
        assertTrue(count(ornaments(news, false), true) > 20);
        assertEquals(0, count(ornaments(news, true), true));
    }

    @Test
    void anArrowHeadShowsIntoTheBarFromBothEnds() {
        PixelGrid bar = new PixelGrid(40, 10);
        PlainLook.armedEnds(bar::fill, 0, 0, 40, 10);
        for (int y = 0; y < 10; y++) {
            int length = 0;
            while (bar.at(length, y) != 0) {
                length++;
            }
            assertEquals(1 + Math.min(y, 9 - y), length);
            for (int x = 0; x < 40; x++) {
                assertEquals(bar.at(x, y), bar.at(39 - x, y), "both ends alike");
            }
        }
    }
}
