package com.sorcery.epicfightsorcery.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The looks of the frame round the special's icon, {@link SpecialFrame}, as numbers. */
class SpecialFrameTest {

    private static final int SIZE = SpecialWindow.SIZE;
    /** The row of small windows begins so far over the window's upper edge. */
    private static final int GAP = SpecialCooldownView.GAP_TO_SLOT;

    @Test
    void theFlamesStandHighOverAFreeEdgeAndNeverRunIntoTheRowOfMovesThatRest() {
        for (int beat = 0; beat < SpecialFrame.BEATS; beat++) {
            int highest = SpecialFrame.burning(0, beat).stream().mapToInt(SpecialFrame.Piece::y).min().orElseThrow();
            assertTrue(highest <= -5, "beat " + beat + ": with nothing over the slot a flame is seen from afar, it reaches " + -highest + " over the edge");
            for (int windows = 1; windows <= 3; windows++) {
                for (SpecialFrame.Piece piece : SpecialFrame.burning(windows, beat)) {
                    boolean inTheRow = piece.y() < -GAP && SpecialFrame.isUnderASmallWindow(piece.x(), windows);
                    assertFalse(inTheRow, "beat " + beat + ", " + windows + " windows: a piece at " + piece.x() + ", " + piece.y() + " lies in a small window");
                }
            }
        }
    }

    @Test
    void underOneSmallWindowTheLeftFlamesStayWholeAndTheFireChangesWithTheBeat() {
        List<SpecialFrame.Piece> free = SpecialFrame.burning(0, 0);
        List<SpecialFrame.Piece> one = SpecialFrame.burning(1, 0);
        assertTrue(one.size() < free.size(), "the flames under the window are cut");
        assertEquals(free.stream().filter(piece -> piece.x() < 19).toList(), one.stream().filter(piece -> piece.x() < 19).toList(), "left of the window nothing changes");
        assertFalse(free.equals(SpecialFrame.burning(0, 1)), "the fire is not a still picture");
        assertEquals(free, SpecialFrame.burning(0, 0), "one beat is always the same picture");
    }

    @Test
    void theSmallWindowsStandOverTheRightEndOfTheSlot() {
        assertFalse(SpecialFrame.isUnderASmallWindow(30, 0));
        assertTrue(SpecialFrame.isUnderASmallWindow(20, 1), "the first is 22 wide and ends two pixels before the window's edge");
        assertTrue(SpecialFrame.isUnderASmallWindow(41, 1));
        assertFalse(SpecialFrame.isUnderASmallWindow(19, 1));
        assertFalse(SpecialFrame.isUnderASmallWindow(42, 1));
        assertTrue(SpecialFrame.isUnderASmallWindow(0, 2), "the second stands left of it, a pixel apart");
    }

    @Test
    void theBitesTakeTwoOppositeCornersAndLeaveMostOfTheWindow() {
        assertEquals(SpecialFrame.Bite.GONE, SpecialFrame.biteAt(SIZE - 1, 0));
        assertEquals(SpecialFrame.Bite.GONE, SpecialFrame.biteAt(0, SIZE - 1));
        assertEquals(SpecialFrame.Bite.WHOLE, SpecialFrame.biteAt(SIZE / 2, SIZE / 2));
        assertEquals(SpecialFrame.Bite.WHOLE, SpecialFrame.biteAt(SIZE - 1, SIZE - 1), "the other two corners keep their thread");
        assertEquals(SpecialFrame.Bite.WHOLE, SpecialFrame.biteAt(0, 20));
        int gone = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                gone += SpecialFrame.biteAt(x, y) == SpecialFrame.Bite.GONE ? 1 : 0;
            }
        }
        int share = 100 * gone / (SIZE * SIZE);
        assertTrue(share >= 8 && share <= 20, "enough to be seen at the slot's size, not so much that the window is gone: " + share + " of 100");
    }

    @Test
    void everyBiteHasARedEdgeAndADarkLineBehindIt() {
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x + 1 < SIZE; x++) {
                SpecialFrame.Bite here = SpecialFrame.biteAt(x, y);
                SpecialFrame.Bite beside = SpecialFrame.biteAt(x + 1, y);
                SpecialFrame.Bite under = y + 1 < SIZE ? SpecialFrame.biteAt(x, y + 1) : here;
                for (SpecialFrame.Bite next : List.of(beside, under)) {
                    boolean holeAtTheWhole = here == SpecialFrame.Bite.GONE && next == SpecialFrame.Bite.WHOLE || here == SpecialFrame.Bite.WHOLE && next == SpecialFrame.Bite.GONE;
                    assertFalse(holeAtTheWhole, "at " + x + ", " + y + " a hole touches the window without an edge between them");
                }
            }
        }
    }

    @Test
    void theBitsKeepUnderTheRowOfMovesThatRest() {
        for (SpecialFrame.Piece bit : SpecialFrame.bits()) {
            assertTrue(bit.y() >= -GAP, "a bit at " + bit.x() + ", " + bit.y() + " would lie in a small window");
            assertTrue(bit.x() >= -3 && bit.x() + bit.width() <= SIZE + 3, "a bit stays at the window");
        }
    }

    @Test
    void theRingsAreBlackRedBlackFromTheWindowsEdgeInwards() {
        assertEquals(SpecialFrame.FLASH_BLACK, SpecialFrame.ringAt(0, 20));
        assertEquals(SpecialFrame.FLASH_RED, SpecialFrame.ringAt(20, 1));
        assertEquals(SpecialFrame.FLASH_BLACK, SpecialFrame.ringAt(SIZE - 3, 20));
        assertEquals(0, SpecialFrame.ringAt(3, 20), "the frame's own line stays");
        assertEquals(SpecialFrame.FLASH_RED, SpecialFrame.ringAt(SIZE - 2, SIZE - 2));
    }
}
