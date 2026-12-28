package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The four arrows at the crosshair: where they lie, and that they leave the crosshair and what stands around it free. */
class ZoneArrowsTest {

    /** The game's crosshair reaches so far from its middle. */
    private static final int CROSSHAIR = 4;
    private static final int SIZE = 2 * ZoneArrows.REACH + 3;
    private static final int MIDDLE = SIZE / 2;

    private static PixelGrid painted(double since, UiAccent accent, boolean calm) {
        PixelGrid grid = new PixelGrid(SIZE, SIZE);
        ZoneArrows.paint(grid::fill, MIDDLE, MIDDLE, since, accent, calm);
        return grid;
    }

    private static Set<Integer> colors(PixelGrid grid) {
        Set<Integer> colors = new HashSet<>();
        grid.draw((left, top, right, bottom, color) -> colors.add(color), 0, 0);
        return colors;
    }

    @Test
    void theyFlyOutAndLeaveTheCrosshairFree() {
        for (boolean calm : new boolean[] {false, true}) {
            for (double since = 0.0; since < 8.0; since += 0.5) {
                int[] pixels = new int[1];
                painted(since, UiAccent.BASE, calm).draw((left, top, right, bottom, color) -> {
                    for (int y = top; y < bottom; y++) {
                        for (int x = left; x < right; x++) {
                            int far = Math.max(Math.abs(x - MIDDLE), Math.abs(y - MIDDLE));
                            assertTrue(far <= ZoneArrows.REACH, "too far out");
                            assertFalse((x == MIDDLE || y == MIDDLE) && far <= CROSSHAIR, "on the crosshair");
                            pixels[0]++;
                        }
                    }
                }, 0, 0);
                // Four arrows of 7 + 6 + 5 + 4 + 3 + 2 + 1 with their edges; none lies on another.
                assertEquals(4 * 28, pixels[0], "since " + since);
            }
        }
    }

    @Test
    void theyAreWhiteForAMomentAndThenHaveTheColorOfTheStyle() {
        for (FightingStyle style : FightingStyle.values()) {
            UiAccent accent = UiAccent.of(style);
            Set<Integer> stays = Set.of(0xFF000000 | accent.light(), 0xFF000000 | accent.deep());
            assertTrue(colors(painted(0.0, accent, false)).contains(0xFFFFFFFF));
            assertEquals(stays, colors(painted(3.0, accent, false)));
            assertEquals(stays, colors(painted(0.0, accent, true)), "no flash for a player who wants none");
        }
    }
}
