package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MovesRoomTest {

    /** The height the page gives the list: MovesView.BOTTOM - TOP - HEAD. */
    private static final int PAGE = 178 - 30 - 16;

    private static int height(MovesRoom room, int[] lines, int noteLines) {
        int height = MovesRoom.NOTE_RULE + noteLines * MovesRoom.LINE;
        for (int count : lines) {
            height += MovesRoom.NAME + room.gap() + (room.descriptions() ? count * MovesRoom.LINE : 0);
        }
        return height;
    }

    @Test
    void fewMovesGetAirAndTheirDescriptions() {
        MovesRoom room = MovesRoom.share(new int[] {3, 3}, 2, PAGE);
        assertTrue(room.descriptions());
        assertEquals(8, room.gap());
    }

    @Test
    void fourMovesWithShortDescriptionsFit() {
        int[] lines = {1, 1, 1, 1};
        MovesRoom room = MovesRoom.share(lines, 3, PAGE);
        assertTrue(room.descriptions());
        assertTrue(height(room, lines, 3) <= PAGE);
    }

    /** Folding may get three more specials. Then the descriptions move to the cursor and the names stay. */
    @Test
    void sevenMovesStillFit() {
        int[] lines = {1, 1, 1, 1, 2, 1, 2};
        MovesRoom room = MovesRoom.share(lines, 3, PAGE);
        assertFalse(room.descriptions());
        assertTrue(height(room, lines, 3) <= PAGE);
        assertTrue(room.gap() >= 2);
    }

    @Test
    void nothingToShareIsNoMistake() {
        assertEquals(0, MovesRoom.share(new int[0], 1, PAGE).gap());
    }
}
