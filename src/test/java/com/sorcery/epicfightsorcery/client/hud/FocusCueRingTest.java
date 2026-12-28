package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.energy.focus.FocusCue;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The ring round the crosshair: where it lies, that it leaves the crosshair free, and what its colors say. */
class FocusCueRingTest {

    /** The game's crosshair reaches so far from its middle. */
    private static final int CROSSHAIR = 4;
    private static final int SIZE = 2 * FocusCueRing.REACH + 5;
    private static final int MIDDLE = SIZE / 2;

    private static PixelGrid painted(FocusCue cue, boolean fresh) {
        PixelGrid grid = new PixelGrid(SIZE, SIZE);
        FocusCueRing.paint(grid::fill, MIDDLE, MIDDLE, cue, fresh);
        return grid;
    }

    private static Set<Integer> colors(PixelGrid grid) {
        Set<Integer> colors = new HashSet<>();
        grid.draw((left, top, right, bottom, color) -> colors.add(color), 0, 0);
        return colors;
    }

    @Test
    void nothingIsPaintedWhileNothingWaitsForTheKey() {
        assertTrue(colors(painted(FocusCue.NONE, false)).isEmpty());
        assertTrue(colors(painted(FocusCue.NONE, true)).isEmpty());
    }

    @Test
    void itIsAClosedRingThatLeavesTheCrosshairFree() {
        for (FocusCue cue : new FocusCue[] {FocusCue.OPEN, FocusCue.TAKEN}) {
            PixelGrid grid = painted(cue, false);
            int colored = 0;
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    int color = grid.at(x, y);
                    if (color == 0) {
                        continue;
                    }
                    double distance = Math.hypot(x - MIDDLE, y - MIDDLE);
                    assertTrue(distance > CROSSHAIR + 1 && distance < FocusCueRing.REACH + 0.5, "at " + x + ", " + y);
                    assertEquals(color, grid.at(SIZE - 1 - x, y), "the same left and right");
                    assertEquals(color, grid.at(x, SIZE - 1 - y), "the same above and below");
                    assertEquals(color, grid.at(y, x), "the same along the diagonal");
                    colored += color == GateArt.DARK ? 0 : 1;
                }
            }
            assertTrue(colored > 40, "a band two pixels wide all the way round: " + colored);
            // Every ray from the middle meets the band: the ring has no gap.
            for (int step = 0; step < 360; step++) {
                double turn = Math.toRadians(step);
                boolean band = false;
                for (double far = CROSSHAIR; far <= FocusCueRing.REACH + 1; far += 0.25) {
                    int color = grid.at((int) Math.round(MIDDLE + far * Math.cos(turn)), (int) Math.round(MIDDLE + far * Math.sin(turn)));
                    band |= color != 0 && color != GateArt.DARK;
                }
                assertTrue(band, "at " + step + " degrees");
            }
            // And no pixel of the band lies bare beside the world: above, below, left and right of it is the band or the dark edge.
            for (int y = 1; y < SIZE - 1; y++) {
                for (int x = 1; x < SIZE - 1; x++) {
                    if (grid.at(x, y) != 0 && grid.at(x, y) != GateArt.DARK) {
                        assertTrue(grid.at(x - 1, y) != 0 && grid.at(x + 1, y) != 0 && grid.at(x, y - 1) != 0 && grid.at(x, y + 1) != 0,
                            "bare at " + x + ", " + y);
                    }
                }
            }
        }
    }

    @Test
    void lightBlueWaitsForThePressAndTheBlueOfTheFocusSaysItIsIn() {
        assertEquals(Set.of(GateArt.ICE, GateArt.DARK), colors(painted(FocusCue.OPEN, false)));
        assertEquals(Set.of(GateArt.ICE, GateArt.DARK), colors(painted(FocusCue.OPEN, true)), "only a press that was taken blinks");
        assertEquals(Set.of(GateArt.FOCUS_BLUE, GateArt.DARK), colors(painted(FocusCue.TAKEN, false)));
        assertEquals(Set.of(GateArt.WHITE, GateArt.DARK), colors(painted(FocusCue.TAKEN, true)));
    }

    /** Half of what was needed is there: the right half of the ring is blue, the left one is the missing piece, and that one blinks. */
    @Test
    void theMissingPieceBlinksAndTheRestIsBlue() {
        for (float seconds : new float[] {0.0F, 0.2F}) {
            PixelGrid grid = new PixelGrid(SIZE, SIZE);
            FocusCueRing.paintTooLittle(grid::fill, MIDDLE, MIDDLE, 0.5F, seconds);
            assertEquals(GateArt.FOCUS_BLUE, grid.at(MIDDLE + 7, MIDDLE));
            assertEquals(seconds == 0.0F ? GateArt.PAPER : GateArt.GREY, grid.at(MIDDLE - 7, MIDDLE));
        }
    }
}
