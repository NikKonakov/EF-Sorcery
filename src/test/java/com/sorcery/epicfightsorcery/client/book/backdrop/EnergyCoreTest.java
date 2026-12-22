package com.sorcery.epicfightsorcery.client.book.backdrop;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Paints the core into an array and looks at the pixels: more energy is more light, and it burns without flashes. */
class EnergyCoreTest {

    private static final int REACH = EnergyCore.REACH;
    private static final int SIZE = 2 * REACH + 1;

    /** How much light each pixel gives, 0 to 1. Fails when anything is painted further out than the ring. */
    private static double[] paint(float energy, float focus, long millis) {
        double[] light = new double[SIZE * SIZE];
        EnergyCore.draw((x0, y0, x1, y1, color) -> {
            if (x0 < 0 || y0 < 0 || x1 > SIZE || y1 > SIZE || x0 >= x1 || y0 >= y1) {
                fail("painted outside the core at " + x0 + ", " + y0);
            }
            double strength = (color >>> 24) / 255.0;
            double above = (0.2126 * (color >> 16 & 255) + 0.7152 * (color >> 8 & 255) + 0.0722 * (color & 255)) / 255.0;
            for (int y = y0; y < y1; y++) {
                for (int x = x0; x < x1; x++) {
                    light[y * SIZE + x] = above * strength + light[y * SIZE + x] * (1.0 - strength);
                }
            }
        }, REACH, REACH, energy, focus, millis);
        return light;
    }

    private static double total(double[] light) {
        return Arrays.stream(light).sum();
    }

    /** Over some seconds, because the fire flickers. */
    private static double shine(float energy) {
        double sum = 0.0;
        for (long time = 0; time < 6000; time += 200) {
            sum += total(paint(energy, 0.0F, time));
        }
        return sum / 30.0;
    }

    @Test
    void moreEnergyIsMoreLight() {
        double before = shine(0.0F);
        assertTrue(before > 0.0, "an empty core still glows");
        for (float energy = 0.1F; energy < 1.05F; energy += 0.1F) {
            double now = shine(energy);
            assertTrue(now > before * 1.05, "no brighter at " + energy + ": " + now + " after " + before);
            before = now;
        }
        assertTrue(shine(1.0F) > 8.0 * shine(0.05F));
    }

    @Test
    void theRingFillsWithTheFocus() {
        double empty = total(paint(0.0F, 0.0F, 0));
        double half = total(paint(0.0F, 0.5F, 0));
        double nearlyFull = total(paint(0.0F, 0.99F, 0));
        double full = total(paint(0.0F, 1.0F, 0));

        assertTrue(empty < half && half < nearlyFull);
        assertTrue(full > nearlyFull * 1.15, "a full ring has a colour of its own");
    }

    @Test
    void theLeastFocusLightsADot() {
        assertTrue(total(paint(0.0F, 0.01F, 0)) > total(paint(0.0F, 0.0F, 0)));
    }

    /** With no Focus the ring is only its dim dots, so all other light out there would be fire. */
    @Test
    void noFlameReachesTheRing() {
        double[] still = paint(0.0F, 0.0F, 0);
        for (long time = 0; time < 60_000; time += 50) {
            double[] light = paint(1.0F, 0.0F, time);
            for (int at = 0; at < light.length; at++) {
                boolean outside = Math.hypot(at % SIZE - REACH, at / SIZE - REACH) > REACH - 3;
                assertTrue(!outside || light[at] == still[at], "a flame at the ring at " + time);
            }
        }
    }

    /** The fire flickers softly: from one frame to the next the light of the whole core hardly changes. */
    @Test
    void theCoreNeverFlashes() {
        for (float energy : new float[] {0.05F, 0.5F, 1.0F}) {
            double usual = shine(energy);
            double before = total(paint(energy, 0.5F, 0));
            // Past the minute at which the fire's clock starts again.
            for (long time = 50; time < 62_000; time += 50) {
                double now = total(paint(energy, 0.5F, time));
                assertTrue(Math.abs(now - before) < usual * 0.06, "flashes at " + time + " with " + energy);
                before = now;
            }
        }
    }

    @Test
    void anyValueAndAnyClockGiveAPicture() {
        assertArrayEquals(paint(1.0F, 1.0F, 5000), paint(7.0F, 3.0F, 5000));
        assertArrayEquals(paint(0.0F, 0.0F, 5000), paint(-1.0F, -1.0F, 5000));
        paint(1.0F, 1.0F, -12_345L);
        paint(1.0F, 1.0F, Long.MAX_VALUE / 2);
    }
}
