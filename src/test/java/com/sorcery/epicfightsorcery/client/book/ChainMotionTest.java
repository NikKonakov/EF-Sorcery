package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** A card closes once, in order and within a second and a half; after that its padlock swings at irregular times. */
class ChainMotionTest {

    private static final int CARDS = 3;
    private static final int TEN_MINUTES = 600_000;

    private static boolean swings(int card, long millis) {
        return ChainMotion.at(card, ChainMotion.LONG_AGO, millis).angle() != 0.0;
    }

    /** The lengths of the pauses between swings, in milliseconds, to 20 milliseconds. */
    private static List<Integer> pauses(int card) {
        List<Integer> pauses = new ArrayList<>();
        int still = 0;
        boolean first = true;
        for (long time = 0; time < TEN_MINUTES; time += 20) {
            // In the middle of a swing the padlock passes its place, so a very short rest is no pause.
            if (!swings(card, time)) {
                still += 20;
            } else {
                if (still > 500 && !first) {
                    pauses.add(still);
                }
                first = false;
                still = 0;
            }
        }
        return pauses;
    }

    @Test
    void theChainComesFirstThenThePadlockThenTheSnap() {
        ChainMotion start = ChainMotion.at(0, 0, 0);
        assertEquals(0.0, start.reach());
        assertFalse(start.shown());

        ChainMotion there = ChainMotion.at(0, ChainMotion.REACHED, 0);
        assertEquals(1.0, there.reach());
        assertTrue(there.slack() > 5.0, "the chain hangs loose before it tightens");
        assertFalse(there.shut());

        ChainMotion before = ChainMotion.at(0, ChainMotion.SNAPS_SHUT - 1, 0);
        assertTrue(before.shown() && !before.shut());
        assertEquals(0.0, before.slack(), 0.01);
        assertEquals(0.0, before.drop(), 0.2);

        assertTrue(ChainMotion.at(0, ChainMotion.SNAPS_SHUT, 0).shut());
        assertTrue(ChainMotion.CLOSED <= 1500);
    }

    @Test
    void theClosingEndsWhereTheRestBegins() {
        ChainMotion last = ChainMotion.at(0, ChainMotion.CLOSED - 1, 0);
        assertEquals(0.0, last.slack(), 0.01);
        assertEquals(0.0, last.angle(), 0.01);
        assertEquals(0.0, last.drop());
        assertEquals(ChainMotion.at(1, ChainMotion.CLOSED, 777), ChainMotion.at(1, ChainMotion.LONG_AGO, 777));
    }

    @Test
    void thePausesAreIrregularAndFromThreeToTwelveSeconds() {
        for (int card = 0; card < CARDS; card++) {
            List<Integer> pauses = pauses(card);
            int shortest = pauses.stream().mapToInt(Integer::intValue).min().orElseThrow();
            int longest = pauses.stream().mapToInt(Integer::intValue).max().orElseThrow();
            assertTrue(shortest >= ChainMotion.SHORTEST_PAUSE - 40, "card " + card + " rests only " + shortest);
            assertTrue(longest <= 12_040, "card " + card + " rests " + longest);
            assertTrue(shortest < 5_000 && longest > 8_500, "card " + card + ": from " + shortest + " to " + longest);
            assertTrue(pauses.stream().distinct().count() > pauses.size() / 2, "the pauses repeat");
        }
    }

    @Test
    void twoCardsDoNotKeepStep() {
        for (int a = 0; a < CARDS; a++) {
            for (int b = a + 1; b < CARDS; b++) {
                int alone = 0;
                int together = 0;
                for (long time = 0; time < TEN_MINUTES; time += 20) {
                    if (swings(a, time) && swings(b, time)) {
                        together++;
                    } else if (swings(a, time) || swings(b, time)) {
                        alone++;
                    }
                }
                assertTrue(together * 3 < alone, "cards " + a + " and " + b + " swing together too often");
            }
        }
    }

    @Test
    void nothingJumpsWhileThePadlockHangs() {
        for (int card = 0; card < CARDS; card++) {
            double before = ChainMotion.at(card, ChainMotion.LONG_AGO, 0).angle();
            for (long time = 1; time < 60_000; time++) {
                double now = ChainMotion.at(card, ChainMotion.LONG_AGO, time).angle();
                assertTrue(Math.abs(now) <= 13.0, "it hangs at " + now + " degrees");
                assertTrue(Math.abs(now - before) < 0.15, "a jump at " + time);
                before = now;
            }
        }
    }
}
