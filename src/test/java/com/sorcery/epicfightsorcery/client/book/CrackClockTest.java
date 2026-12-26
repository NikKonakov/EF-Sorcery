package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Looks at the Style page for hours and counts the lightnings: once or twice a minute, never more than three times. */
class CrackClockTest {

    private static final int HOUR = 3_600_000;

    /**
     * @param visit  how long the page stays open each time
     * @param closed how long the book is closed in between
     * @param open   how long the page is open in all
     * @return when they struck, counted in the time in which the page was open
     */
    private static List<Long> watch(CrackClock clock, int visit, int closed, long open) {
        Random random = new Random(5);
        List<Long> struck = new ArrayList<>();
        for (long seen = 0; seen < open; seen += 20) {
            long now = seen + seen / visit * closed;
            if (seen % visit == 0) {
                clock.pageOpened(now);
            }
            if (clock.strikes(now, random)) {
                struck.add(seen);
            }
        }
        return struck;
    }

    @Test
    void anOpenPageIsStruckOnceOrTwiceAMinuteAndNeverFourTimes() {
        for (int visit : new int[] {5000, 10_000, 40_000, 3 * HOUR}) {
            for (int closed : new int[] {100, 60_000, HOUR}) {
                List<Long> struck = watch(CrackClock.usual(new Random(1)), visit, closed, 3 * HOUR);
                double perMinute = struck.size() / 180.0;
                assertTrue(perMinute > 1.3 && perMinute < 2.0, perMinute + " a minute with visits of " + visit + " and breaks of " + closed);
                for (int i = 3; i < struck.size(); i++) {
                    assertTrue(struck.get(i) - struck.get(i - 3) > 60_000, "four in a minute with visits of " + visit + " and breaks of " + closed);
                }
            }
        }
    }

    @Test
    void anOpenedPageIsQuietAtFirst() {
        for (int i = 0; i < 200; i++) {
            Random random = new Random(i);
            CrackClock clock = CrackClock.usual(random);
            clock.pageOpened(1000);
            assertFalse(clock.strikes(1000 + CrackClock.QUIET_START - 1, random));
            assertTrue(clock.strikes(1000 + CrackClock.SHORTEST_GAP, random), "the first one takes too long");
        }
    }

    @Test
    void theTesterSeesOneAfterTheOther() {
        assertEquals(30, watch(CrackClock.testing(new Random(1)), HOUR, 0, 60_000).size(), 1);
    }
}
