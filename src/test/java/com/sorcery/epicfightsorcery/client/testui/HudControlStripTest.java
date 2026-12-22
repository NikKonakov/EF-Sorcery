package com.sorcery.epicfightsorcery.client.testui;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.testui.HudControlStrip.Strip;
import org.junit.jupiter.api.Test;

/** Where a part's row of controls stands on the move screen, without a game window. */
class HudControlStripTest {

    /** The widths of four button texts: "-", "+", "Hide", "Short". */
    private static final int[] BUTTONS = {6, 6, 20, 26};
    private static final int NAME = 80;

    @Test
    void theRowStandsJustAboveItsPartButtonsFirst() {
        Strip strip = HudControlStrip.place(100, 60, 427, 240, NAME, BUTTONS);
        assertEquals(100, strip.x());
        assertEquals(60 - HudControlStrip.HEIGHT, strip.y());
        // Each button with a gap before it, then the name with its padding.
        int expectedWidth = (2 + 12) + (2 + 12) + (2 + 26) + (2 + 32) + 3 + NAME + 3;
        assertEquals(expectedWidth, strip.width());
        assertEquals(4, strip.buttonX().length);
        assertEquals(100 + 2, strip.buttonX()[0]);
        assertEquals(12, strip.buttonWidth()[0]);
        // The buttons stand left to right without overlapping.
        for (int i = 1; i < 4; i++) {
            assertEquals(strip.buttonX()[i - 1] + strip.buttonWidth()[i - 1] + HudControlStrip.GAP, strip.buttonX()[i]);
        }
        // The name follows the last button and ends with the row.
        assertEquals(strip.buttonX()[3] + strip.buttonWidth()[3] + HudControlStrip.PADDING, strip.nameX());
        assertEquals(strip.x() + strip.width(), strip.nameX() + NAME + HudControlStrip.PADDING);
    }

    @Test
    void aPartAtTheTopHasTheRowOnItsOwnTopEdge() {
        // No room above: the row lies on the part, where its name is the handle to drag by.
        assertEquals(4, HudControlStrip.place(100, 4, 427, 240, NAME, BUTTONS).y());
        assertEquals(0, HudControlStrip.place(100, 0, 427, 240, NAME, BUTTONS).y());
        // Exactly enough room above: the row stands above.
        assertEquals(0, HudControlStrip.place(100, HudControlStrip.HEIGHT, 427, 240, NAME, BUTTONS).y());
    }

    @Test
    void theRowIsWhollyOnTheScreenWhereverThePartIs() {
        int screenWidth = 427;
        int screenHeight = 240;
        // The corners, the edges, a tiny part at 30% in the far corner, and places off the screen.
        int[][] places = {{0, 0}, {426, 0}, {0, 239}, {426, 239}, {400, 120}, {415, 233}, {-50, -50}, {900, 900}};
        for (int[] place : places) {
            Strip strip = HudControlStrip.place(place[0], place[1], screenWidth, screenHeight, NAME, BUTTONS);
            assertTrue(strip.x() >= 0 && strip.x() + strip.width() <= screenWidth, "x " + strip.x() + " at " + place[0]);
            assertTrue(strip.y() >= 0 && strip.y() + HudControlStrip.HEIGHT <= screenHeight, "y " + strip.y() + " at " + place[1]);
            // Every button can be clicked: its middle is on the screen and answers with its number.
            for (int i = 0; i < 4; i++) {
                double middle = strip.buttonX()[i] + strip.buttonWidth()[i] / 2.0;
                assertTrue(middle >= 0 && middle < screenWidth);
                assertEquals(i, strip.buttonAt(middle, strip.y() + 5));
            }
        }
    }

    /**
     * A press changes texts: "100%" becomes "90%", "Hide" becomes "Show". The caller keeps
     * room for the longest form of each, so the row is laid out from the same numbers before
     * and after, and the button under the cursor is still the same button.
     */
    @Test
    void noButtonMovesWhenAPressChangesAText() {
        Strip before = HudControlStrip.place(300, 100, 427, 240, NAME, BUTTONS);
        Strip after = HudControlStrip.place(300, 100, 427, 240, NAME, BUTTONS);
        assertArrayEquals(before.buttonX(), after.buttonX());
        assertEquals(before.x(), after.x());
        // The buttons do not depend on the name at all while the row has room on the screen.
        Strip shorterName = HudControlStrip.place(100, 100, 427, 240, NAME - 30, BUTTONS);
        Strip longerName = HudControlStrip.place(100, 100, 427, 240, NAME, BUTTONS);
        assertArrayEquals(shorterName.buttonX(), longerName.buttonX());
    }

    @Test
    void aClickOnTheNameIsNoButton() {
        Strip strip = HudControlStrip.place(100, 60, 427, 240, NAME, BUTTONS);
        // On the name: on the row, but no button, so the part is dragged.
        assertTrue(strip.contains(strip.nameX() + 10, 50));
        assertEquals(-1, strip.buttonAt(strip.nameX() + 10, 50));
        // In the gap between two buttons.
        assertEquals(-1, strip.buttonAt(strip.buttonX()[1] - 1, 50));
        // Off the row.
        assertFalse(strip.contains(110, 60));
        assertEquals(-1, strip.buttonAt(strip.buttonX()[0] + 1, 60));
        assertEquals(-1, strip.buttonAt(strip.buttonX()[0] + 1, 47));
    }

    @Test
    void aRowWithoutButtonsIsJustTheName() {
        Strip strip = HudControlStrip.place(10, 30, 427, 240, NAME, new int[0]);
        assertEquals(3 + NAME + 3, strip.width());
        assertEquals(13, strip.nameX());
        assertEquals(-1, strip.buttonAt(20, 25));
    }
}
