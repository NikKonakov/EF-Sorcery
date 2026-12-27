package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** A name that breaks up and burns: it begins as the old name, ends as the new one, and leaves the name above it alone. */
class BurningWordTest {
    private static final int COLOR = 0xE6E0F0;
    /** Two letters of seven rows, the second one narrower, as the font has them. */
    private static final FontLetters LETTERS = letters();

    private static FontLetters letters() {
        boolean[] lit = new boolean[FontLetters.SHEET * FontLetters.SHEET];
        for (char letter : new char[] {'A', 'B'}) {
            for (int row = 0; row < 7; row++) {
                for (int column = 0; column < (letter == 'A' ? 5 : 3); column++) {
                    lit[(letter / 16 * 8 + row) * FontLetters.SHEET + letter % 16 * 8 + column] = true;
                }
            }
        }
        return new FontLetters(lit);
    }

    @Test
    void theLettersAreAsWideAsTheGameWritesThem() {
        assertEquals(6 + 4 + 4, LETTERS.width("A B"));
        boolean[] written = LETTERS.write("A B");
        assertEquals((6 + 4 + 4) * FontLetters.HEIGHT, written.length);
        assertTrue(written[0] && written[4] && !written[5] && !written[9] && written[10] && written[12] && !written[13]);
        assertTrue(LETTERS.knows("Return Blow") && !LETTERS.knows("\u0423"));
    }

    private static int lit(int[] picture, int color) {
        return (int) Arrays.stream(picture).filter(pixel -> pixel == (0xFF000000 | color)).count();
    }

    @Test
    void itBeginsAsTheOldNameAndBurnsAsTheNewOne() {
        BurningWord word = new BurningWord(LETTERS.write("A"), LETTERS.write("BB"), COLOR, BurningWord.Fire.FOCUS, 7);
        assertEquals(5 * 7, lit(word.change(0), COLOR), "the old name stands there untouched");
        for (int tick = 1; tick <= BurningWord.CHANGE; tick++) {
            assertEquals(word.width() * word.height(), word.change(tick).length);
        }
        assertTrue(Arrays.equals(word.quiet(0), word.quiet(0)), "the same picture every time it is asked for");
        assertTrue(Arrays.stream(word.quiet(10)).filter(pixel -> pixel >>> 24 == 255).count() >= 2 * 3 * 7, "the new name is there");
    }

    /** The words of the move above end a little higher than the fire may reach. */
    @Test
    void theFireStaysLow() {
        BurningWord word = new BurningWord(LETTERS.write("A"), LETTERS.write("ABAB"), COLOR, BurningWord.Fire.FOCUS, 3);
        for (int tick = 0; tick < BurningWord.ROUND; tick++) {
            int[] picture = word.quiet(tick);
            for (int i = 0; i < 3 * word.width(); i++) {
                assertTrue(picture[i] >>> 24 < 64, "tick " + tick + ", pixel " + i);
            }
        }
    }

    private static boolean isReddish(int pixel) {
        return pixel >>> 24 > 200 && (pixel >> 16 & 255) > 2 * (pixel & 255);
    }

    /** A move with a form in the Zone: the fire above the letters is red, the letters and what is below them are not, and no other name has any red. */
    @Test
    void theFireOfTheZoneIsRedAndTheLettersStayBlue() {
        BurningWord zone = new BurningWord(LETTERS.write("A"), LETTERS.write("ABAB"), COLOR, BurningWord.Fire.ZONE, 3);
        BurningWord focus = new BurningWord(LETTERS.write("A"), LETTERS.write("ABAB"), COLOR, BurningWord.Fire.FOCUS, 3);
        int above = BurningWord.ABOVE * zone.width();
        for (int tick = 0; tick < BurningWord.ROUND; tick++) {
            int[] red = zone.quiet(tick);
            int[] blue = focus.quiet(tick);
            assertTrue(Arrays.stream(red, 0, above).anyMatch(BurningWordTest::isReddish), "no red fire in tick " + tick);
            assertTrue(Arrays.stream(blue).noneMatch(BurningWordTest::isReddish), "red in the fire of the Focus in tick " + tick);
            for (int i = above; i < red.length; i++) {
                assertTrue((red[i] & 255) >= (red[i] >> 16 & 255) || red[i] >>> 24 < 255 || (red[i] & 0xFFFFFF) == (blue[i] & 0xFFFFFF), "a letter in tick " + tick + " is not blue");
            }
        }
        assertTrue(Arrays.stream(zone.still(), 0, above).anyMatch(BurningWordTest::isReddish), "the name that stands still has no red");
        assertTrue(Arrays.stream(focus.still()).noneMatch(BurningWordTest::isReddish));
    }
}
