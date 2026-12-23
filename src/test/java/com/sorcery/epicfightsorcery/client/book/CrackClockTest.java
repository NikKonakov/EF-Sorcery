package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

/** Opens the Style page again and again and looks when it cracks. */
class CrackClockTest {

    /** Keeps the page open for ten seconds. @return the moment the crack began, or -1 */
    private static long visit(CrackClock clock, long opened, Random random) {
        clock.pageOpened(opened, random, false);
        for (long now = opened; now < opened + 10_000; now += 16) {
            if (clock.since(now) >= 0) {
                return now;
            }
        }
        return -1;
    }

    @Test
    void afterACrackThereIsNoneForTenMinutes() {
        CrackClock clock = new CrackClock();
        Random random = new Random(5);
        long last = -1;
        int seen = 0;
        for (long opened = 0; opened < 50_000_000L; opened += 15_000) {
            long began = visit(clock, opened, random);
            if (began >= 0) {
                assertTrue(last < 0 || began - last >= CrackClock.REST, "only " + (began - last) + " ms after the last one");
                assertTrue(began - opened >= CrackClock.EARLIEST && began - opened <= CrackClock.EARLIEST + CrackClock.SPREAD + 16);
                last = began;
                seen++;
            }
        }
        assertTrue(seen > 20, "it hardly ever comes: " + seen);
    }

    @Test
    void aboutOneVisitInThreeHasOne() {
        Random random = new Random(7);
        int seen = 0;
        for (int i = 0; i < 3000; i++) {
            seen += visit(new CrackClock(), 1000, random) >= 0 ? 1 : 0;
        }
        assertEquals(1.0 / CrackClock.ONE_VISIT_IN, seen / 3000.0, 0.04);
    }

    @Test
    void aPageClosedBeforeItsCrackHasNotUsedItUp() {
        CrackClock clock = new CrackClock();
        Random random = new Random(9);
        for (int i = 0; i < 100; i++) {
            clock.pageOpened(i * 1000L, random, false);
            assertEquals(-1, clock.since(i * 1000L + 900));
        }
        int visits = 0;
        while (visit(clock, 200_000 + visits * 15_000L, random) < 0) {
            assertTrue(++visits < 40, "the visits that were too short counted as cracks");
        }
    }

    @Test
    void theTesterSeesOneAtEveryOpening() {
        CrackClock clock = new CrackClock();
        for (int i = 1; i < 20; i++) {
            clock.pageOpened(i * 5000L, new Random(i), true);
            assertEquals(-1, clock.since(i * 5000L));
            assertEquals(100, clock.since(i * 5000L + CrackClock.EARLIEST_WHEN_TESTING + 100));
        }
    }
}
