package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Which line the cursor is on, and a hint that is always wholly on the screen. */
class StylePageLayoutTest {

    private static final StylePageLayout PAGE = new StylePageLayout(20, 62, 280, 5);

    @Test
    void theCursorFindsItsLine() {
        assertEquals(0, PAGE.rowAt(20, 62));
        assertEquals(0, PAGE.rowAt(150, 81.9));
        assertEquals(1, PAGE.rowAt(150, 82));
        assertEquals(4, PAGE.rowAt(299, 161));
    }

    @Test
    void besideTheLinesThereIsNoHint() {
        assertEquals(-1, PAGE.rowAt(19.5, 70));
        assertEquals(-1, PAGE.rowAt(300, 70));
        assertEquals(-1, PAGE.rowAt(150, 61.9));
        assertEquals(-1, PAGE.rowAt(150, 162));
    }

    @Test
    void theHintStandsRightOfTheCursorWhereThereIsRoom() {
        assertEquals(new StylePageLayout.Corner(110, 90), StylePageLayout.hintCorner(100, 100, 180, 40, 640, 360));
    }

    @Test
    void theHintStaysOnTheSmallestScreenAndOffTheCursor() {
        int width = 210; // the widest hint: 200 of text and a margin of 5 on both sides
        int height = 70;
        for (int x = 0; x < 320; x += 5) {
            for (int y = 0; y < 240; y += 5) {
                StylePageLayout.Corner corner = StylePageLayout.hintCorner(x, y, width, height, 320, 240);
                assertTrue(corner.x() >= 0 && corner.x() + width <= 320, "x " + corner.x() + " for a cursor at " + x);
                assertTrue(corner.y() >= 0 && corner.y() + height <= 240, "y " + corner.y() + " for a cursor at " + y);
                assertFalse(x >= corner.x() && x < corner.x() + width && y >= corner.y() && y < corner.y() + height,
                        "the hint covers the cursor at " + x + ", " + y);
            }
        }
    }
}
