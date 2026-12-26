package com.sorcery.epicfightsorcery.client.book.window;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import org.junit.jupiter.api.Test;

import com.sorcery.epicfightsorcery.client.book.window.BlackCrack.End;
import com.sorcery.epicfightsorcery.client.book.window.BlackCrack.Hit;
import com.sorcery.epicfightsorcery.client.book.window.BlackCrack.Kind;
import com.sorcery.epicfightsorcery.client.book.window.BlackCrack.Strike;

/** Paints lightnings on a grey window and looks at the pixels: they arrive where they should, black in a red edge, and are gone soon. */
class BlackCrackTest {

    private static final int GREY = 0x404040;
    private static final int WIDTH = WindowArea.WIDTH;
    /** Where {@code SpiralTree} puts the "???" step. */
    private static final int X = 111;
    private static final int Y = 193;
    /** Every lightning is wide open from here ... */
    private static final int OPEN = 275;
    /** ... to here, and fades later. */
    private static final int STILL_OPEN = 305;

    private static final End TAB = new End(162, 40, Kind.OTHER);
    private static final End EYE = new End(251, 29, Kind.OTHER);
    private static final End CORNER = new End(324, 244, Kind.FRAME);
    private static final End BEAM = new End(16, 90, Kind.FRAME);
    private static final End STEP = new End(190, 110, Kind.STEP);
    private static final End[] ENDS = {TAB, EYE, CORNER, BEAM, STEP};

    /** A frame around the page and nothing else, about ten pixels wide, with a block above for the arch. */
    private static final FrameShape FRAME = new FrameShape();
    static {
        for (int y = 32; y < 252; y++) {
            for (int x = 10; x < 330; x++) {
                if (!onPage(x, y)) {
                    FRAME.add(x, y);
                }
            }
        }
        for (int y = 20; y < 32; y++) {
            for (int x = 220; x < 280; x++) {
                FRAME.add(x, y);
            }
        }
    }

    private static boolean onPage(int x, int y) {
        return x >= WindowArea.PAGE_X && x < WindowArea.PAGE_RIGHT && y >= WindowArea.PAGE_Y && y < WindowArea.PAGE_BOTTOM;
    }

    /** One of each kind, by turns: to one part, forked to two, and from a step on to a part. */
    private static BlackCrack crack(long seed) {
        End end = ENDS[(int) (seed % 4)];
        End other = ENDS[(int) ((seed + 1) % 5)];
        return new BlackCrack(switch ((int) (seed % 3)) {
            case 0 -> new Strike(seed, X, Y, end, null, false);
            case 1 -> new Strike(seed, X, Y, end, other, false);
            default -> new Strike(seed, X, Y, STEP, end, true);
        }, FRAME);
    }

    private static int[] paint(BlackCrack crack, long since) {
        int[] window = new int[WIDTH * WindowArea.HEIGHT];
        Arrays.fill(window, GREY);
        crack.drawOnPage((x0, y0, x1, y1, color) -> mix(window, x0, y0, x1, y1, color, true), since);
        crack.drawOnFrame((x0, y0, x1, y1, color) -> mix(window, x0, y0, x1, y1, color, false), since);
        return window;
    }

    private static void mix(int[] window, int x0, int y0, int x1, int y1, int color, boolean page) {
        int alpha = color >>> 24;
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                if (onPage(x, y) != page || !page && !FRAME.has(x, y)) {
                    fail("paints at " + x + ", " + y + (page ? ", which is not the page" : ", which is not the frame"));
                }
                int below = window[y * WIDTH + x];
                int mixed = 0;
                for (int shift = 16; shift >= 0; shift -= 8) {
                    mixed |= ((color >> shift & 255) * alpha + (below >> shift & 255) * (255 - alpha)) / 255 << shift;
                }
                window[y * WIDTH + x] = mixed;
            }
        }
    }

    private static long black(int[] window) {
        return Arrays.stream(window).filter(rgb -> rgb == 0).count();
    }

    @Test
    void itReachesThePartInOneUnbrokenLine() {
        for (long seed = 0; seed < 100; seed++) {
            End end = ENDS[(int) (seed % ENDS.length)];
            int[] window = paint(new BlackCrack(new Strike(seed, X, Y, end, null, false), FRAME), OPEN);
            boolean[] seen = new boolean[window.length];
            Deque<Integer> next = new ArrayDeque<>();
            next.add(Y * WIDTH + X);
            while (!next.isEmpty()) {
                int at = next.remove();
                if (window[at] == 0 && !seen[at]) {
                    seen[at] = true;
                    for (int row = -WIDTH; row <= WIDTH; row += WIDTH) {
                        next.add(at + row - 1);
                        next.add(at + row);
                        next.add(at + row + 1);
                    }
                }
            }
            assertTrue(seen[end.y() * WIDTH + end.x()], "seed " + seed + " does not reach " + end);
        }
    }

    @Test
    void itIsBlackWithARedEdgeAndCoversLittle() {
        for (long seed = 0; seed < 100; seed++) {
            int[] window = paint(crack(seed), OPEN);
            long red = Arrays.stream(window).filter(rgb -> (rgb >> 16 & 255) > 150 && (rgb & 255) < 100).count();
            assertTrue(black(window) > 200, "seed " + seed + ": only " + black(window) + " black pixels");
            assertTrue(red > 200, "seed " + seed + ": only " + red + " red pixels");
            assertTrue(Arrays.stream(window).filter(rgb -> rgb != GREY).count() < window.length / 8, "seed " + seed + " covers too much");
        }
    }

    /** The frame must not crack before the lightning is there, and not long after. */
    @Test
    void itTellsWhenItHits() {
        for (long seed = 0; seed < 60; seed++) {
            BlackCrack crack = crack(seed);
            assertEquals(seed % 3 == 0 ? 1 : 2, crack.hits().size());
            for (Hit hit : crack.hits()) {
                int at = hit.end().y() * WIDTH + hit.end().x();
                assertTrue(paint(crack, hit.after() + 5)[at] == 0, "seed " + seed + " is not at " + hit);
                assertTrue(paint(crack, hit.after() - 30)[at] == GREY, "seed " + seed + " is there long before " + hit);
            }
        }
    }

    /** The author saw the same picture again and again: two to the same part must differ too. */
    @Test
    void noTwoAreAlike() {
        int[] first = paint(new BlackCrack(new Strike(1, X, Y, TAB, null, false), FRAME), OPEN);
        for (long seed = 2; seed < 60; seed++) {
            int[] other = paint(new BlackCrack(new Strike(seed, X, Y, TAB, null, false), FRAME), OPEN);
            long shared = 0;
            for (int at = 0; at < first.length; at++) {
                shared += first[at] == 0 && other[at] == 0 ? 1 : 0;
            }
            assertTrue(shared < 0.6 * black(first), "seed " + seed + " shares " + shared + " of " + black(first) + " black pixels");
        }
    }

    /** No side branch may stand there before the lightning has reached it, and nothing flickers while it is open. */
    @Test
    void itOpensFromItsStartAndKeepsItsShape() {
        for (long seed = 0; seed < 60; seed++) {
            BlackCrack crack = crack(seed);
            int[] early = paint(crack, 20);
            for (int at = 0; at < early.length; at++) {
                double away = Math.hypot(at % WIDTH - X, at / WIDTH - Y);
                assertTrue(early[at] == GREY || away < 110, "seed " + seed + ": open " + Math.round(away) + " pixels away after 20 ms");
            }
            assertArrayEquals(paint(crack, OPEN), paint(crack, STILL_OPEN), "seed " + seed + " flickers while it is open");
        }
    }

    @Test
    void itFadesEvenlyAndIsGone() {
        for (long seed = 0; seed < 12; seed++) {
            BlackCrack crack = crack(seed);
            assertTrue(crack.lasts() > 700 && crack.lasts() <= BlackCrack.LONGEST, "lasts " + crack.lasts());
            double before = difference(paint(crack, crack.lasts() - 400));
            for (int left = 400; left > 0; left -= 40) {
                assertEquals(left / 400.0, difference(paint(crack, crack.lasts() - left)) / before, 0.06, "seed " + seed + ", " + left + " ms before its end");
            }
            for (long since : new long[] {-1, crack.lasts(), Long.MAX_VALUE}) {
                assertTrue(Arrays.stream(paint(crack, since)).allMatch(rgb -> rgb == GREY), "something is painted at " + since);
            }
        }
    }

    /** How far the window is from the plain grey one, all pixels together. */
    private static double difference(int[] window) {
        return Arrays.stream(window).mapToDouble(rgb -> Math.abs((rgb >> 16 & 255) - 0x40) + Math.abs((rgb & 255) - 0x40)).sum();
    }
}
