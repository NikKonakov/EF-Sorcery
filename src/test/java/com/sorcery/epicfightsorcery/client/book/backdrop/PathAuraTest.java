package com.sorcery.epicfightsorcery.client.book.backdrop;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Paints the light around a card into an array: it stays around the card, moves slowly and never flashes. */
class PathAuraTest {

    private static final int WIDTH = 89;
    private static final int HEIGHT = 114;
    /** Room for the sparks of the choice, which fly further than the light. */
    private static final int AROUND = 40;
    private static final int WIDE = WIDTH + 2 * AROUND;
    private static final int HIGH = HEIGHT + 2 * AROUND;
    private static final int RGB = 0xA97BFF;

    private interface Painter {
        void paint(Canvas canvas);
    }

    /** How strongly each pixel is covered, 0 to 1. */
    private static double[] paint(Painter painter) {
        double[] cover = new double[WIDE * HIGH];
        painter.paint((x0, y0, x1, y1, color) -> {
            if (x0 < 0 || y0 < 0 || x1 > WIDE || y1 > HIGH || x0 >= x1 || y0 >= y1) {
                fail("painted outside at " + x0 + ", " + y0);
            }
            double strength = (color >>> 24) / 255.0;
            for (int y = y0; y < y1; y++) {
                for (int x = x0; x < x1; x++) {
                    cover[y * WIDE + x] = strength + cover[y * WIDE + x] * (1.0 - strength);
                }
            }
        });
        return cover;
    }

    private static double[] aura(boolean flames, double burst, long millis) {
        return paint(canvas -> PathAura.draw(canvas, AROUND, AROUND, WIDTH, HEIGHT, RGB, flames, burst, millis));
    }

    private static double[] burst(double burst) {
        return paint(canvas -> PathAura.drawBurst(canvas, AROUND, AROUND, WIDTH, HEIGHT, RGB, burst));
    }

    /** How far a pixel is from the card, 0 on the card itself. */
    private static int away(int at) {
        int x = at % WIDE - AROUND;
        int y = at / WIDE - AROUND;
        return Math.max(Math.max(-x, x - WIDTH + 1), Math.max(-y, y - HEIGHT + 1));
    }

    @Test
    void theLightStaysAroundTheCardAndOffIt() {
        for (boolean flames : new boolean[] {true, false}) {
            for (long time = 0; time < 60_000; time += 70) {
                double[] cover = aura(flames, 1.0, time);
                for (int at = 0; at < cover.length; at++) {
                    if (cover[at] > 0.0) {
                        int away = away(at);
                        assertTrue(away > 0, "on the card at " + time);
                        assertTrue(away <= PathAura.REACH, away + " pixels away at " + time);
                    }
                }
            }
        }
    }

    @Test
    void itMovesAndNeverFlashes() {
        for (boolean flames : new boolean[] {true, false}) {
            double before = Arrays.stream(aura(flames, 1.0, 0)).sum();
            double least = before;
            double most = before;
            for (long time = 50; time < 20_000; time += 50) {
                double now = Arrays.stream(aura(flames, 1.0, time)).sum();
                assertTrue(Math.abs(now - before) < 0.12 * before, "a flash at " + time);
                least = Math.min(least, now);
                most = Math.max(most, now);
                before = now;
            }
            assertTrue(most < 1.6 * least, "from " + least + " to " + most);
            assertFalse(Arrays.equals(aura(flames, 1.0, 0), aura(flames, 1.0, 1000)));
        }
    }

    /** The backdrop's clock starts again after a minute for the flames; they must not jump there. */
    @Test
    void theFlamesGoOnOverTheMinute() {
        double[] last = aura(true, 1.0, 59_999);
        double[] first = aura(true, 1.0, 60_000);
        int changed = 0;
        for (int at = 0; at < last.length; at++) {
            if (Math.abs(last[at] - first[at]) > 0.2) {
                changed++;
            }
        }
        assertTrue(changed < 12, changed + " pixels jump");
    }

    @Test
    void theSparksOfTheChoiceFlyOffTheCardAndEnd() {
        double[] empty = new double[WIDE * HIGH];
        assertArrayEquals(empty, burst(1.0));
        assertArrayEquals(empty, burst(-0.1));
        for (double way = 0.0; way < 1.0; way += 0.01) {
            double[] cover = burst(way);
            for (int at = 0; at < cover.length; at++) {
                assertTrue(cover[at] == 0.0 || away(at) >= 0, "over the card's text");
                assertTrue(cover[at] == 0.0 || away(at) <= PathAura.BURST_REACH, "over the next card's text");
            }
        }
        assertTrue(Arrays.stream(burst(0.05)).sum() > 5.0 * Arrays.stream(burst(0.9)).sum());
    }
}
