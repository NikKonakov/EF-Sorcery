package com.sorcery.epicfightsorcery.client.book.backdrop;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Paints the pages' backdrops into an array and looks at the pixels: dark, alive, different on every
 * page, without flashes, and dark enough under a plate to read text on it.
 */
class BackdropTest {

    private static final int SIZE = Backdrop.WIDTH * Backdrop.HEIGHT;
    /** {@code BookColors.PLATE} and {@code BookColors.TEXT_DIM}; that class is not public. */
    private static final int PLATE = 0xDC050409;
    private static final int TEXT_DIM = 0xFFA098B4;

    private static List<Backdrop> pages() {
        return List.of(new PathBackdrop(), new EnergyBackdrop(), new StyleBackdrop(), new FeatsBackdrop());
    }

    /** One frame as 0xRRGGBB. Fails when anything is painted outside the page. */
    private static int[] paint(Backdrop page, long millis) {
        int[] pixels = new int[SIZE];
        page.draw((x0, y0, x1, y1, color) -> {
            if (x0 < 0 || y0 < 0 || x1 > Backdrop.WIDTH || y1 > Backdrop.HEIGHT || x0 >= x1 || y0 >= y1) {
                fail(page.getClass().getSimpleName() + " paints outside the page");
            }
            for (int y = y0; y < y1; y++) {
                for (int x = x0; x < x1; x++) {
                    int at = y * Backdrop.WIDTH + x;
                    pixels[at] = blend(pixels[at], color);
                }
            }
        }, millis);
        return pixels;
    }

    private static int blend(int below, int above) {
        int alpha = above >>> 24;
        int result = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int mixed = ((above >> shift & 255) * alpha + (below >> shift & 255) * (255 - alpha)) / 255;
            result |= mixed << shift;
        }
        return result;
    }

    /** How light a colour looks, 0 to 1, by the rule that web pages use to measure contrast. */
    private static double light(int rgb) {
        return 0.2126 * linear(rgb >> 16 & 255) + 0.7152 * linear(rgb >> 8 & 255) + 0.0722 * linear(rgb & 255);
    }

    private static double linear(int part) {
        double value = part / 255.0;
        return value <= 0.04045 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
    }

    private static double average(int[] pixels) {
        return Arrays.stream(pixels).mapToDouble(BackdropTest::light).average().orElseThrow();
    }

    @Test
    void everyPageIsNearlyBlackAndHasStarsThatShine() {
        for (Backdrop page : pages()) {
            for (long time = 0; time < 30_000; time += 3000) {
                int[] pixels = paint(page, time);
                assertTrue(average(pixels) < 0.02, page.getClass().getSimpleName() + " is too light: " + average(pixels));
                long bright = Arrays.stream(pixels).filter(rgb -> light(rgb) > 0.25).count();
                assertTrue(bright >= 5, page.getClass().getSimpleName() + " has only " + bright + " bright pixels");
            }
        }
    }

    @Test
    void everyPageMovesAndTheSameMomentLooksTheSame() {
        for (Backdrop page : pages()) {
            int[] now = paint(page, 5000);
            assertArrayEquals(now, paint(page, 5000));
            int changed = 0;
            int[] later = paint(page, 5500);
            for (int i = 0; i < SIZE; i++) {
                changed += now[i] != later[i] ? 1 : 0;
            }
            assertTrue(changed > 200, page.getClass().getSimpleName() + " stands still: " + changed);
        }
    }

    @Test
    void noTwoPagesLookAlike() {
        List<Backdrop> pages = pages();
        for (int a = 0; a < pages.size(); a++) {
            for (int b = a + 1; b < pages.size(); b++) {
                assertFalse(pages.get(a).base() == pages.get(b).base());
                assertFalse(Arrays.equals(paint(pages.get(a), 5000), paint(pages.get(b), 5000)));
            }
        }
    }

    @Test
    void thePageAsAWholeNeverFlashes() {
        for (Backdrop page : pages()) {
            double before = average(paint(page, 0));
            for (long time = 50; time < 8_000; time += 50) {
                double now = average(paint(page, time));
                assertTrue(Math.abs(now - before) < 0.001, page.getClass().getSimpleName() + " flashes at " + time);
                before = now;
            }
        }
    }

    /** 4.5 to 1 is what web pages ask for small text. The palest text of the book is measured against the brightest star. */
    @Test
    void textOnAPlateIsReadableOverTheBrightestPixel() {
        for (Backdrop page : pages()) {
            for (long time = 0; time < 30_000; time += 1000) {
                double lightest = Arrays.stream(paint(page, time)).mapToDouble(rgb -> light(blend(rgb, PLATE))).max().orElseThrow();
                double contrast = (light(TEXT_DIM) + 0.05) / (lightest + 0.05);
                assertTrue(contrast >= 4.5, page.getClass().getSimpleName() + ": contrast " + contrast + " at " + time);
            }
        }
    }

    @Test
    void theClockMayBeAnything() {
        for (Backdrop page : pages()) {
            paint(page, -12_345L);
            paint(page, Long.MAX_VALUE / 2);
        }
    }
}
