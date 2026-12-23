package com.sorcery.epicfightsorcery.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The strip with a button for every window: the way back for a hidden one, so it must always be reachable. */
class WindowStripTest {

    private static final int[][] SCREENS = {{1920, 1080}, {960, 540}, {640, 360}, {480, 270}, {427, 240}, {320, 240}};
    private static final int HELP = 190;

    @Test
    void everyButtonIsOnTheStripAndOnTheScreenAndNoneLiesOnAnother() {
        for (int[] size : SCREENS) {
            UiSize screen = new UiSize(size[0], size[1]);
            for (int windows : new int[] {1, 2, 6}) {
                WindowStrip strip = WindowStrip.of(screen, HELP, Collections.nCopies(windows, 110), List.of());
                String where = windows + " windows at " + size[0] + "x" + size[1];
                assertEquals(windows, strip.buttons().size());
                HudBox box = strip.box();
                assertTrue(box.x() >= 0 && box.y() >= 0 && box.x() + box.width() <= size[0] && box.y() + box.height() <= size[1], where);
                assertTrue(box.width() >= HELP + 2 * WindowStrip.PAD, where + ": the help has room");
                for (int i = 0; i < windows; i++) {
                    HudBox button = strip.buttons().get(i);
                    assertTrue(button.x() >= box.x() && button.x() + button.width() <= box.x() + box.width()
                        && button.y() >= box.y() + WindowStrip.HELP && button.y() + button.height() <= box.y() + box.height(), where);
                    for (int j = i + 1; j < windows; j++) {
                        assertFalse(button.overlaps(strip.buttons().get(j)), where);
                    }
                }
            }
        }
    }

    @Test
    void theStripStandsAboveTheHotbarAndStepsAsideForATitleBar() {
        UiSize screen = new UiSize(640, 360);
        WindowStrip usual = WindowStrip.of(screen, HELP, List.of(80, 80), List.of());
        assertEquals(360 - WindowStrip.ABOVE_HOTBAR, usual.box().y() + usual.box().height());

        HudBox bar = new HudBox(usual.box().x() - 20, usual.box().y() + 5, 60, 7);
        WindowStrip aside = WindowStrip.of(screen, HELP, List.of(80, 80), List.of(bar));
        assertFalse(aside.box().overlaps(bar));
        assertEquals(usual.box().y(), aside.box().y(), "a side is nearer than the top");
        // A bar at the side too, and one at the top: there is still a place that covers none of them.
        List<HudBox> three = List.of(bar, new HudBox(4, 280, 90, 7), new HudBox(300, 4, 60, 7));
        for (HudBox any : three) {
            assertFalse(WindowStrip.of(screen, HELP, List.of(80, 80), three).box().overlaps(any));
        }
        // Bars in every place: it stays where it usually is.
        assertEquals(usual, WindowStrip.of(screen, HELP, List.of(80, 80), List.of(new HudBox(0, 280, 640, 7), new HudBox(0, 4, 640, 7))));
    }

    /** The case a critic found in the 854x480 window of the development run: panel at its place, log dropped in the middle. */
    @Test
    void inTheSmallWindowTheStripLeavesTheLogsTitleFree() {
        HudBox log = new HudBox(101, 161, 163, 14);
        HudBox panel = new HudBox(284, 4, 139, 14);
        HudBox strip = WindowStrip.of(new UiSize(427, 240), HELP, List.of(100, 110), List.of(log, panel)).box();
        assertFalse(strip.overlaps(log) || strip.overlaps(panel));
    }
}
