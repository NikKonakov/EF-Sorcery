package com.sorcery.epicfightsorcery.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The list of the arranging screen, without a game window. The author's complaint about the
 * screen before it was that buttons lay on each other and the wrong one was pressed, so that is
 * what the first test looks for, at every interface scale of common windows.
 */
class ArrangeLayoutTest {

    /** GUI sizes: 1920x1080 at scale 1 to 4, 2560x1440 at 6 and 5, the default window, and the smallest GUI Minecraft makes. */
    private static final int[][] SCREENS = {
        {1920, 1080}, {960, 540}, {640, 360}, {480, 270}, {427, 240}, {512, 288}, {320, 240}, {854, 480}};

    private record Area(String name, int left, int top, int width, int height) {
        boolean overlaps(Area other) {
            return left < other.left + other.width && other.left < left + width
                && top < other.top + other.height && other.top < top + height;
        }
    }

    /** Every button and text of the open list, with a window in every second row and a short view in every fourth. */
    private static List<Area> everythingOn(ArrangeLayout list) {
        List<Area> all = new ArrayList<>();
        int size = UiButton.SIZE;
        all.add(new Area("fold", list.foldX(), list.foldY(), size, size));
        for (int row = 0; row < list.rows(); row++) {
            int y = list.rowButtonY(row);
            boolean window = row % 2 == 0;
            boolean shortView = row % 4 == 0;
            all.add(new Area("text " + row, list.textX(), list.rowY(row), list.textWidth(window, shortView), ArrangeLayout.ROW));
            if (window) {
                all.add(new Area("minimize " + row, list.minimizeX(), y, size, size));
            }
            if (shortView) {
                all.add(new Area("view " + row, list.viewX(), y, size, size));
            }
            all.add(new Area("smaller " + row, list.smallerX(), y, size, size));
            all.add(new Area("percent " + row, list.percentX(), y, ArrangeLayout.PERCENT, size));
            all.add(new Area("larger " + row, list.largerX(), y, size, size));
            all.add(new Area("eye " + row, list.eyeX(), y, size, size));
            all.add(new Area("reset " + row, list.resetX(), y, size, size));
        }
        all.add(new Area("reset all", list.x() + ArrangeLayout.PAD, list.footerY(), ArrangeScreen.RESET_ALL_WIDTH, size));
        all.add(new Area("done", list.x() + list.width() - ArrangeLayout.PAD - ArrangeScreen.DONE_WIDTH, list.footerY(),
            ArrangeScreen.DONE_WIDTH, size));
        return all;
    }

    @Test
    void nothingOnTheListLiesOnAnythingElseAtAnyScale() {
        for (int[] screen : SCREENS) {
            for (int elements : new int[] {1, 4, 6, 20}) {
                ArrangeLayout list = ArrangeLayout.of(screen[0], screen[1], null, null, elements, false);
                List<Area> all = everythingOn(list);
                for (int i = 0; i < all.size(); i++) {
                    Area area = all.get(i);
                    String where = area.name() + " at " + screen[0] + "x" + screen[1];
                    assertTrue(area.left() >= list.x() && area.left() + area.width() <= list.x() + list.width()
                        && area.top() >= list.y() && area.top() + area.height() <= list.y() + list.height(), where + " is outside the window");
                    for (int j = i + 1; j < all.size(); j++) {
                        assertFalse(area.overlaps(all.get(j)), where + " lies on " + all.get(j).name());
                    }
                }
            }
        }
    }

    @Test
    void aTextHasRoomForAShortDescriptionOnTheSmallestScreen() {
        ArrangeLayout list = ArrangeLayout.of(320, 240, null, null, 6, false);
        // Minecraft's letters are at most 6 wide with their gap.
        assertTrue(list.textWidth(false, false) >= 24 * 6, "room " + list.textWidth(false, false));
        assertTrue(list.textWidth(false, true) >= 20 * 6, "room " + list.textWidth(false, true));
        // A window has two buttons more. A longer text is cut and shown whole under the mouse.
        assertTrue(list.textWidth(true, true) >= 18 * 6, "room " + list.textWidth(true, true));
    }

    @Test
    void theListIsWhollyOnTheScreenWhereverItIsDragged() {
        for (int[] screen : SCREENS) {
            for (boolean folded : new boolean[] {false, true}) {
                for (int[] corner : new int[][] {{-500, -500}, {5000, 5000}, {0, 0}}) {
                    ArrangeLayout list = ArrangeLayout.of(screen[0], screen[1], corner[0], corner[1], 6, folded);
                    assertTrue(list.x() >= 0 && list.x() + list.width() <= screen[0]);
                    assertTrue(list.y() >= 0 && list.y() + list.height() <= screen[1]);
                }
            }
        }
    }

    @Test
    void theListLeavesTheUsualPlaceOfTheBarsFree() {
        for (int[] screen : SCREENS) {
            ArrangeLayout list = ArrangeLayout.of(screen[0], screen[1], null, null, 20, false);
            assertTrue(list.y() + list.height() <= screen[1] - ArrangeLayout.FREE_BOTTOM, "at " + screen[0] + "x" + screen[1]);
        }
    }

    @Test
    void theArrowsOverTheEnergyDisplayAreFree() {
        // The small window the game starts in, 1920x1080 at the interface size the game picks there, and at the next smaller one.
        for (int[] screen : new int[][] {{427, 240}, {480, 270}, {640, 360}}) {
            // Also with the elements of the test UI, and more of them than there are.
            ArrangeLayout list = ArrangeLayout.of(screen[0], screen[1], null, null, 12, false);
            HudBox display = new HudBox(screen[0] / 2 - 94 - 98, screen[1] - 40, 98, 39);
            // The low gate: the narrowest, so its arrows stand furthest to the right.
            LookStrip strip = LookStrip.of(display, display.y(), 90, new UiSize(screen[0], screen[1]));
            assertFalse(list.covers(new HudBox(strip.x(), strip.y(), strip.width(), LookStrip.HEIGHT)), "at " + screen[0]);
        }
    }

    @Test
    void aSmallScreenShowsFewerRowsAndTheWheelReachesTheRest() {
        ArrangeLayout small = ArrangeLayout.of(320, 240, null, null, 20, false);
        assertTrue(small.rows() >= 4 && small.rows() < 20, "rows " + small.rows());
        assertEquals(6, ArrangeLayout.of(640, 360, null, null, 6, false).rows());
        assertEquals(0, ArrangeLayout.firstRow(-3, 20, 5));
        assertEquals(15, ArrangeLayout.firstRow(99, 20, 5));
        assertEquals(0, ArrangeLayout.firstRow(2, 4, 5), "a list that fits never starts below its first row");
        // Even a screen with no room for anything has one row, not none or fewer.
        assertEquals(1, ArrangeLayout.of(320, 60, null, null, 6, false).rows());
    }

    @Test
    void theListFindsAPlaceBesideAnElementItWouldCover() {
        for (int[] size : SCREENS) {
            UiSize screen = new UiSize(size[0], size[1]);
            for (int top : new int[] {0, size[1] / 2, size[1] - 28}) {
                HudBox box = new HudBox(size[0] / 2 - 50, top, 100, 28);
                for (boolean folded : new boolean[] {false, true}) {
                    ArrangeLayout list = ArrangeLayout.of(size[0], size[1], null, top, 6, folded).aside(List.of(box), List.of(), screen);
                    assertFalse(list.covers(box), "an element at " + top + " on " + screen);
                    assertOnScreen(list, screen);
                }
            }
        }
        // The open list in the middle does cover an element in the middle.
        assertTrue(ArrangeLayout.of(640, 360, null, null, 4, false).covers(new HudBox(300, 170, 40, 20)));
        assertFalse(ArrangeLayout.of(640, 360, null, null, 4, false).covers(new HudBox(0, 0, 40, 20)));
    }

    private static void assertOnScreen(ArrangeLayout list, UiSize screen) {
        assertTrue(list.x() >= 0 && list.x() + list.width() <= screen.width()
            && list.y() >= 0 && list.y() + list.height() <= screen.height(), list + " on " + screen);
    }

    @Test
    void theListStaysOpenRightAboveAnElementWhereItHasRoom() {
        ArrangeLayout list = ArrangeLayout.of(960, 540, null, null, 4, false);
        HudBox box = new HudBox(400, 300, 100, 20);
        assertTrue(list.covers(box));
        ArrangeLayout aside = list.aside(List.of(box), List.of(), new UiSize(960, 540));
        assertFalse(aside.folded());
        assertEquals(300, aside.y() + aside.height() + ArrangeLayout.PAD);
        // Not onto something else that has to stay free.
        HudBox over = new HudBox(400, 200, 100, 20);
        aside = list.aside(List.of(box, over), List.of(), new UiSize(960, 540));
        assertFalse(aside.covers(box) || aside.covers(over));
    }

    /**
     * The test windows at their usual places with the list in its usual place: at 1920x1080 it lay
     * on the buttons of the fight log (2026-12-24). The numbers are those of the real windows.
     */
    @Test
    void theFoldedListLeavesTheTestWindowsAndTheEnergyDisplayFree() {
        UiSize screen = new UiSize(480, 270);
        HudBox log = new HudBox(4, 40, 163, 46);
        HudBox panel = new HudBox(337, 4, 139, 163);
        HudBox display = new HudBox(39, 201, 109, 68);
        List<HudBox> bars = List.of(new HudBox(4, 40, 163, 7), new HudBox(337, 4, 139, 7), display);
        ArrangeLayout usual = ArrangeLayout.of(480, 270, null, null, 6, false);
        assertTrue(usual.covers(bars.get(0)));
        ArrangeLayout aside = usual.aside(bars, List.of(log, panel), screen);
        for (HudBox box : List.of(log, panel, display)) {
            assertFalse(aside.covers(box), aside + " covers " + box);
        }
    }

    /** The case a critic found in the 854x480 window of the development run: panel at its place, log dropped in the middle. */
    @Test
    void inTheSmallWindowTheFoldedListLeavesTheTitleBarsFree() {
        HudBox log = new HudBox(101, 161, 163, 14);
        HudBox panel = new HudBox(284, 4, 139, 14);
        for (int top : new int[] {0, 60, 150, 200}) {
            ArrangeLayout list = ArrangeLayout.of(427, 240, null, top, 6, false).aside(List.of(log, panel), List.of(), new UiSize(427, 240));
            assertFalse(list.covers(log) || list.covers(panel), "from " + top);
        }
    }

    @Test
    void withNoFreePlaceTheListCoversWindowsBeforeTitleBars() {
        UiSize screen = new UiSize(320, 240);
        HudBox window = new HudBox(0, 0, 320, 240);
        HudBox bar = new HudBox(0, 0, 320, 14);
        ArrangeLayout list = ArrangeLayout.of(320, 240, null, 0, 6, false).aside(List.of(bar), List.of(window), screen);
        assertFalse(list.covers(bar));
        // Not even the title fits beside this one: the list is still there, and on the screen.
        assertOnScreen(ArrangeLayout.of(320, 240, null, 0, 6, false).aside(List.of(window), List.of(), screen), screen);
    }

    @Test
    void aPointIsInTheRowItIsDrawnIn() {
        ArrangeLayout list = ArrangeLayout.of(640, 360, null, null, 4, false);
        double x = list.x() + 20.0;
        assertEquals(-1, list.rowAt(x, list.y() + 1.0), "the title is no row");
        assertEquals(0, list.rowAt(x, list.rowY(0)));
        assertEquals(0, list.rowAt(x, list.rowY(1) - 0.5));
        assertEquals(3, list.rowAt(x, list.rowY(3) + 5.0));
        assertEquals(-1, list.rowAt(x, list.footerY()));
        assertEquals(-1, list.rowAt(list.x() - 1.0, list.rowY(0)));
        assertTrue(list.onHeader(x, list.y()));
        assertFalse(list.onHeader(x, list.rowY(0)));
    }

    @Test
    void theFoldedListIsOnlyItsTitleAndTakesNoClicksBelowIt() {
        ArrangeLayout open = ArrangeLayout.of(640, 360, null, null, 4, false);
        ArrangeLayout folded = ArrangeLayout.of(640, 360, null, null, 4, true);
        assertEquals(open.y(), folded.y(), "the title stays under the mouse when the list folds");
        assertEquals(open.foldX(), folded.foldX());
        assertEquals(ArrangeLayout.HEADER, folded.height());
        double below = folded.rowY(1);
        assertFalse(folded.contains(folded.x() + 20.0, below));
        assertEquals(-1, folded.rowAt(folded.x() + 20.0, below));
    }

    @Test
    void theListLeavesALookInTheMiddleAndItsArrowsFree() {
        // The arcs of the energy display stand round the crosshair, where the list has its usual place.
        for (int[] size : new int[][] {{320, 240}, {427, 240}, {480, 270}, {640, 360}, {960, 540}}) {
            UiSize screen = new UiSize(size[0], size[1]);
            HudBox arcs = new HudBox(screen.width() / 2 - 46, screen.height() / 2 - 22, 92, 44);
            HudBox arrows = LookStrip.of(arcs, arcs.y(), 90, screen).arrows();
            HudBox taken = arcs.around(arrows);
            assertTrue(taken.y() == arrows.y() && taken.y() + taken.height() == arcs.y() + arcs.height());
            ArrangeLayout list = ArrangeLayout.of(screen.width(), screen.height(), null, null, 4, false).aside(List.of(taken), List.of(), screen);
            assertFalse(list.covers(arcs), "the look at " + screen);
            assertFalse(list.covers(arrows), "its arrows at " + screen);
        }
    }
}
