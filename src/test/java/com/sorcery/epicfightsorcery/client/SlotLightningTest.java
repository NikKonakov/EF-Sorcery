package com.sorcery.epicfightsorcery.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.SpecialFrame.Piece;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The lightning round the slot leaves the sign and the small windows alone, and its two meanings can be told apart. */
class SlotLightningTest {

    private static final int WHITE = 0xFFFFE9E2;

    private static long pixels(List<Piece> pieces, int colour) {
        return pieces.stream().filter(piece -> piece.colour() == colour).mapToInt(Piece::width).sum();
    }

    @Test
    void itKeepsOffTheSignAndStaysCloseToTheWindow() {
        int last = SpecialWindow.SIZE - 1;
        for (boolean thick : new boolean[] {false, true}) {
            for (int beat = 0; beat < SlotLightning.BEATS; beat++) {
                for (Piece piece : SlotLightning.pieces(thick, 0, beat)) {
                    int right = piece.x() + piece.width() - 1;
                    assertTrue(piece.x() >= -SlotLightning.OUT && right <= last + SlotLightning.OUT && piece.y() >= -SlotLightning.OUT && piece.y() <= last + SlotLightning.OUT,
                        "too far out: " + piece);
                    boolean besideTheSign = piece.y() < SlotLightning.FRAME || piece.y() > last - SlotLightning.FRAME || right < SlotLightning.FRAME || piece.x() > last - SlotLightning.FRAME;
                    assertTrue(besideTheSign, "over the sign: " + piece);
                }
            }
        }
    }

    @Test
    void itKeepsOutOfTheSmallWindowsOverTheSlot() {
        for (int beat = 0; beat < SlotLightning.BEATS; beat++) {
            for (Piece piece : SlotLightning.pieces(true, 1, beat)) {
                for (int x = piece.x(); x < piece.x() + piece.width(); x++) {
                    assertFalse(piece.y() < -SpecialCooldownView.GAP_TO_SLOT && SpecialFrame.isUnderASmallWindow(x, 1), "in the small window: " + piece);
                }
            }
        }
    }

    @Test
    void onlyThatOfABlackFlashIsThickAndHasWhiteInIt() {
        for (int beat = 0; beat < SlotLightning.BEATS; beat++) {
            List<Piece> zone = SlotLightning.pieces(false, 0, beat);
            List<Piece> flash = SlotLightning.pieces(true, 0, beat);
            assertTrue(pixels(zone, WHITE) == 0 && pixels(flash, WHITE) > 100, "white: " + pixels(zone, WHITE) + " and " + pixels(flash, WHITE));
            long dark = pixels(zone, SpecialFrame.FLASH_BLACK);
            long darker = pixels(flash, SpecialFrame.FLASH_BLACK) + pixels(flash, WHITE);
            assertTrue(darker > 1.3 * dark, dark + " and " + darker);
        }
    }

    @Test
    void itIsAnotherOneWithEveryBeat() {
        for (int beat = 1; beat < SlotLightning.BEATS; beat++) {
            assertNotEquals(SlotLightning.pieces(false, 0, beat - 1), SlotLightning.pieces(false, 0, beat));
        }
    }
}
