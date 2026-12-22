package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.hud.HudControlStrip.Strip;
import org.junit.jupiter.api.Test;

/** Where a part's row of controls stands on the move screen, without a game window. */
class HudControlStripTest {

    /** The widths of four button texts: "-", "+", "Hide", "Short". */
    private static final int[] BUTTONS = {6, 6, 20, 26};
    private static final int NAME = 80;

    @Test
    void theRowStandsJustAboveItsPart() {
        Strip strip = HudControlStrip.place(100, 60, 427, 240, NAME, BUTTONS);
        assertEquals(100, strip.x());
        assertEquals(60 - HudControlStrip.HEIGHT, strip.y());
        // Name with its padding, then each button with a gap before it.
        int expectedWidth = 3 + NAME + 3 + (2 + 12) + (2 + 12) + (2 + 26) + (2 + 32);
        assertEquals(expectedWidth, strip.width());
        assertEquals(4, strip.buttonX().length);
        assertEquals(100 + 3 + NAME + 3 + 2, strip.buttonX()[0]);
        assertEquals(12, strip.buttonWidth()[0]);
        // The buttons stand left to right without overlapping, inside the row.
        for (int i = 1; i < 4; i++) {
            assertEquals(strip.buttonX()[i - 1] + strip.buttonWidth()[i - 1] + HudControlStrip.GAP, strip.buttonX()[i]);
        }
        assertEquals(strip.x() + strip.width(), strip.buttonX()[3] + strip.buttonWidth()[3]);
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

    @Test
    void aClickOnTheNameIsNoButton() {
        Strip strip = HudControlStrip.place(100, 60, 427, 240, NAME, BUTTONS);
        // On the name: on the row, but no button, so the part is dragged.
        assertTrue(strip.contains(110, 50));
        assertEquals(-1, strip.buttonAt(110, 50));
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
        assertEquals(-1, strip.buttonAt(20, 25));
    }
}
