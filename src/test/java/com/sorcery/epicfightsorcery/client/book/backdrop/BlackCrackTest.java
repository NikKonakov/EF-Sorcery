package com.sorcery.epicfightsorcery.client.book.backdrop;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Paints the crack on a grey page and looks at the pixels: inside the page, black in a red edge, one shape, gone after a second. */
class BlackCrackTest {

    private static final int GREY = 0x404040;
    /** Where {@code SpiralTree} puts the "???" step on the Style page. */
    private static final int X = 91;
    private static final int Y = 149;

    private static int[] paint(BlackCrack crack, long since) {
        int[] page = new int[Backdrop.WIDTH * Backdrop.HEIGHT];
        Arrays.fill(page, GREY);
        crack.draw((x0, y0, x1, y1, color) -> {
            if (x0 < 0 || y0 < 0 || x1 > Backdrop.WIDTH || y1 > Backdrop.HEIGHT || x0 >= x1 || y0 >= y1) {
                fail("paints outside the page");
            }
            int alpha = color >>> 24;
            for (int y = y0; y < y1; y++) {
                for (int x = x0; x < x1; x++) {
                    int below = page[y * Backdrop.WIDTH + x];
                    int mixed = 0;
                    for (int shift = 16; shift >= 0; shift -= 8) {
                        mixed |= ((color >> shift & 255) * alpha + (below >> shift & 255) * (255 - alpha)) / 255 << shift;
                    }
                    page[y * Backdrop.WIDTH + x] = mixed;
                }
            }
        }, since);
        return page;
    }

    private static long count(int[] page, java.util.function.IntPredicate which) {
        return Arrays.stream(page).filter(which).count();
    }

    @Test
    void everyShapeStaysOnThePageAndIsBlackWithARedEdge() {
        for (long seed = 0; seed < 200; seed++) {
            int[] page = paint(new BlackCrack(seed, X, Y), BlackCrack.FADES - 1);
            long black = count(page, rgb -> rgb == 0);
            long red = count(page, rgb -> (rgb >> 16 & 255) > 150 && (rgb & 255) < 100);
            assertTrue(black > 300, "seed " + seed + ": only " + black + " black pixels");
            assertTrue(red > 300, "seed " + seed + ": only " + red + " red pixels");
            assertTrue(count(page, rgb -> rgb != GREY) < page.length / 5, "seed " + seed + " covers too much of the page");
        }
    }

    @Test
    void itOpensFromItsStartAndKeepsItsShape() {
        BlackCrack crack = new BlackCrack(4, X, Y);
        long before = 0;
        for (long since = 10; since <= BlackCrack.OPEN; since += 20) {
            long now = count(paint(crack, since), rgb -> rgb == 0);
            assertTrue(now > before, "it does not grow at " + since);
            before = now;
        }
        assertArrayEquals(paint(crack, BlackCrack.OPEN), paint(crack, BlackCrack.FADES - 1), "it flickers while it is open");
    }

    /** No side branch may stand on the page before the crack has reached it. */
    @Test
    void nothingOpensAheadOfTheCrack() {
        for (long seed = 0; seed < 50; seed++) {
            int[] page = paint(new BlackCrack(seed, X, Y), 20);
            for (int at = 0; at < page.length; at++) {
                double away = Math.hypot(at % Backdrop.WIDTH - X, at / Backdrop.WIDTH - Y);
                assertTrue(page[at] == GREY || away < 60, "seed " + seed + ": open " + Math.round(away) + " pixels away after 20 ms");
            }
        }
    }

    @Test
    void itFadesEvenlyAndIsGone() {
        BlackCrack crack = new BlackCrack(4, X, Y);
        double full = difference(paint(crack, BlackCrack.FADES));
        for (long since = BlackCrack.FADES; since < BlackCrack.LASTS; since += 20) {
            double left = 1.0 - (since - BlackCrack.FADES) / (double) (BlackCrack.LASTS - BlackCrack.FADES);
            assertEquals(left, difference(paint(crack, since)) / full, 0.04, "how much of it is left at " + since);
        }
        for (long since : new long[] {-1, BlackCrack.LASTS, Long.MAX_VALUE}) {
            assertEquals(0, count(paint(crack, since), rgb -> rgb != GREY), "something is painted at " + since);
        }
    }

    /** How far the page is from the plain grey one, all pixels together. */
    private static double difference(int[] page) {
        return Arrays.stream(page).mapToDouble(rgb -> Math.abs((rgb >> 16 & 255) - 0x40) + Math.abs((rgb & 255) - 0x40)).sum();
    }
}
