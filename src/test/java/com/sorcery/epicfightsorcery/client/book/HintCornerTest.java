package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A hint is always wholly on the screen and never under the cursor. */
class HintCornerTest {

    @Test
    void theHintStandsRightOfTheCursorWhereThereIsRoom() {
        assertEquals(new HintCorner(110, 90), HintCorner.of(100, 100, 180, 40, 640, 360));
    }

    @Test
    void theHintStaysOnTheSmallestScreenAndOffTheCursor() {
        int width = 210; // the widest hint: 200 of text and a margin of 5 on both sides
        int height = 70;
        for (int x = 0; x < 320; x += 5) {
            for (int y = 0; y < 240; y += 5) {
                HintCorner corner = HintCorner.of(x, y, width, height, 320, 240);
                assertTrue(corner.x() >= 0 && corner.x() + width <= 320, "x " + corner.x() + " for a cursor at " + x);
                assertTrue(corner.y() >= 0 && corner.y() + height <= 240, "y " + corner.y() + " for a cursor at " + y);
                assertFalse(x >= corner.x() && x < corner.x() + width && y >= corner.y() && y < corner.y() + height,
                        "the hint covers the cursor at " + x + ", " + y);
            }
        }
    }

    @Test
    void aHintWithAPlaceOfItsOwnMovesOnlyAsFarAsTheScreenAsksFor() {
        assertEquals(new HintCorner(50, 60), HintCorner.at(50, 60, 100, 80, 320, 240));
        HintCorner pushed = HintCorner.at(-10, 200, 100, 80, 320, 240);
        assertTrue(pushed.x() >= 0 && pushed.x() < 10, "x " + pushed.x());
        assertTrue(pushed.y() + 80 <= 240 && pushed.y() > 150, "y " + pushed.y());
    }
}
