package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Paints a closed card into an array: the chain stays on the card and, once it hangs still, off its text. */
class ChainArtTest {

    /** The size of a card, and where its text is: the name's two lines and six lines of description. */
    private static final int WIDTH = 89;
    private static final int HEIGHT = 114;
    private static final int NAME_ENDS = 6 + 2 * 9 - 1;
    private static final int TEXT_BEGINS = 32;
    private static final int TEXT_ENDS = TEXT_BEGINS + PathCardButton.MAX_LINES_ON_A_CLOSED_CARD * 9 - 1;

    private static int[] paint(long since, long millis) {
        return paint(ChainMotion.at(0, since, millis));
    }

    private static int[] paint(ChainMotion motion) {
        int[] pixels = new int[WIDTH * HEIGHT];
        ChainArt.draw((x0, y0, x1, y1, color) -> {
            if (x0 < 0 || y0 < 0 || x1 > WIDTH || y1 > HEIGHT) {
                fail("painted outside the card at " + x0 + ", " + y0);
            }
            for (int y = y0; y < y1; y++) {
                Arrays.fill(pixels, y * WIDTH + x0, y * WIDTH + x1, color);
            }
        }, 0, 0, WIDTH, HEIGHT, motion);
        return pixels;
    }

    private static boolean painted(int[] pixels, int fromRow, int toRow) {
        return Arrays.stream(pixels, fromRow * WIDTH, toRow * WIDTH).anyMatch(color -> color != 0);
    }

    @Test
    void aClosedCardKeepsItsTextFree() {
        for (long time = 0; time < 60_000; time += 40) {
            int[] pixels = paint(ChainMotion.LONG_AGO, time);
            assertFalse(painted(pixels, 0, NAME_ENDS), "over the name at " + time);
            assertFalse(painted(pixels, TEXT_BEGINS, TEXT_ENDS), "over the description at " + time);
        }
    }

    @Test
    void bothChainsReachFromSideToSide() {
        int[] pixels = paint(ChainMotion.LONG_AGO, 0);
        for (int[] rows : new int[][] {{NAME_ENDS, TEXT_BEGINS}, {TEXT_ENDS, HEIGHT}}) {
            for (int x = 0; x < WIDTH; x++) {
                boolean link = false;
                for (int y = rows[0]; y < rows[1]; y++) {
                    link |= pixels[y * WIDTH + x] != 0;
                }
                assertTrue(link, "a gap in the chain at " + x);
            }
        }
    }

    @Test
    void beforeTheCloseTheCardIsEmptyAndTheChainComesFromItsSides() {
        assertFalse(painted(paint(0, 0), 0, HEIGHT));

        int[] pixels = paint(ChainMotion.REACHED / 2, 0);
        int row = ChainArt.UPPER_Y + 1;
        assertTrue(Arrays.stream(pixels, row * WIDTH, row * WIDTH + 12).anyMatch(color -> color != 0));
        assertFalse(Arrays.stream(pixels, row * WIDTH + 38, row * WIDTH + 51).anyMatch(color -> color != 0));
    }

    @Test
    void theClosingNeverLeavesTheCard() {
        for (long since = 0; since <= ChainMotion.CLOSED; since += 5) {
            paint(since, 0); // fails by itself
        }
        for (long time = 0; time < 30_000; time += 90) {
            assertArrayEquals(paint(ChainMotion.CLOSED - 1, time), paint(ChainMotion.CLOSED, time), "a jump at " + time);
        }
    }

    @Test
    void aBrokenChainFallsOutOfTheCard() {
        assertArrayEquals(paint(ChainMotion.at(0, ChainMotion.CLOSED, ChainMotion.CLOSED)), paint(ChainMotion.breaking(0)),
                "it breaks from where it hung");
        for (long since = 0; since < ChainMotion.BROKEN; since += 5) {
            paint(ChainMotion.breaking(since)); // fails by itself outside the card
        }
        assertTrue(painted(paint(ChainMotion.breaking(ChainMotion.CHAIN_SNAPS + 200)), 0, HEIGHT));
        assertFalse(painted(paint(ChainMotion.breaking(ChainMotion.BROKEN)), 0, HEIGHT), "something is left");
    }
}
