package com.sorcery.epicfightsorcery.client.book.backdrop;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.Arrays;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** Paints the fire into an array and looks at the pixels: more energy is a larger, brighter fire, and it never flashes. */
class EnergyFlameTest {

    private static final int WIDTH = 2 * EnergyFlame.SIDE + 1;
    private static final int HEIGHT = EnergyFlame.UP + EnergyFlame.DOWN;

    /** How much light each pixel gives, 0 to 1. Fails when anything is painted outside the size the class gives. */
    private static double[] paint(float energy, float focus, long millis) {
        double[] light = new double[WIDTH * HEIGHT];
        EnergyFlame.draw((x0, y0, x1, y1, color) -> {
            if (x0 < 0 || y0 < 0 || x1 > WIDTH || y1 > HEIGHT || x0 >= x1 || y0 >= y1) {
                fail("painted outside at " + x0 + ", " + y0);
            }
            double strength = (color >>> 24) / 255.0;
            double above = (0.2126 * (color >> 16 & 255) + 0.7152 * (color >> 8 & 255) + 0.0722 * (color & 255)) / 255.0;
            for (int y = y0; y < y1; y++) {
                for (int x = x0; x < x1; x++) {
                    light[y * WIDTH + x] = above * strength + light[y * WIDTH + x] * (1.0 - strength);
                }
            }
        }, EnergyFlame.SIDE, EnergyFlame.UP, energy, focus, millis);
        return light;
    }

    private static double total(double[] light) {
        return Arrays.stream(light).sum();
    }

    /** The light of the whole fire over some seconds, because it flickers. */
    private static double shine(float energy) {
        double sum = 0.0;
        for (long time = 0; time < 6000; time += 100) {
            sum += total(paint(energy, 0.0F, time));
        }
        return sum / 60.0;
    }

    /** The highest and the widest the fire gets in some seconds, sparks left out: they are thin and dim. */
    private static int[] size(float energy) {
        int top = HEIGHT;
        int left = WIDTH;
        for (long time = 0; time < 6000; time += 100) {
            double[] light = paint(energy, 0.0F, time);
            for (int y = 0; y < HEIGHT; y++) {
                for (int x = 1; x < WIDTH - 1; x++) {
                    int at = y * WIDTH + x;
                    if (light[at] > 0.15 && light[at - 1] > 0.15 && light[at + 1] > 0.15) {
                        top = Math.min(top, y);
                        left = Math.min(left, x);
                    }
                }
            }
        }
        return new int[] {EnergyFlame.UP - top, EnergyFlame.SIDE - left};
    }

    @Test
    void moreEnergyIsMoreLight() {
        double before = shine(0.0F);
        assertTrue(before > 0.0, "with no energy a small flame is left");
        for (float energy = 0.1F; energy < 1.05F; energy += 0.1F) {
            double now = shine(energy);
            assertTrue(now > before * 1.05, "no brighter at " + energy + ": " + now + " after " + before);
            before = now;
        }
        assertTrue(shine(1.0F) > 8.0 * shine(0.05F));
    }

    @Test
    void moreEnergyIsAHigherAndWiderFire() {
        int[] low = size(0.2F);
        int[] half = size(0.5F);
        int[] full = size(1.0F);

        assertTrue(low[0] + 10 < half[0] && half[0] + 10 < full[0], "heights " + low[0] + ", " + half[0] + ", " + full[0]);
        assertTrue(low[1] + 3 < half[1] && half[1] + 3 < full[1], "widths " + low[1] + ", " + half[1] + ", " + full[1]);
    }

    /** A fire ends in a tip or a spark. A wide highest row would be a flame that is cut off flat. */
    @Test
    void noFlameIsCutOffAtTheTop() {
        for (float energy : new float[] {0.1F, 0.3F, 0.5F, 0.7F, 1.0F}) {
            for (long time = 0; time < 60_000; time += 200) {
                double[] light = paint(energy, 0.0F, time);
                long lit = 0;
                for (int row = 0; lit == 0; row++) {
                    int start = row * WIDTH;
                    lit = IntStream.range(start, start + WIDTH).filter(at -> light[at] > 0.02).count();
                }
                assertTrue(lit <= 5, "the highest row is " + lit + " pixels wide at " + time + " with " + energy);
            }
        }
    }

    @Test
    void theRingFillsWithTheFocus() {
        double empty = total(paint(0.0F, 0.0F, 0));
        double half = total(paint(0.0F, 0.5F, 0));
        double nearlyFull = total(paint(0.0F, 0.99F, 0));
        double full = total(paint(0.0F, 1.0F, 0));

        assertTrue(empty < half && half < nearlyFull);
        assertTrue(full > nearlyFull * 1.15, "a full ring has a colour of its own");
        assertTrue(total(paint(0.0F, 0.01F, 0)) > empty, "the least Focus lights a dot");
    }

    /** The fire must not hide the ring: each step of the Focus changes the picture, however high the fire burns. */
    @Test
    void theFireHidesNoPartOfTheRing() {
        for (float energy : new float[] {0.0F, 0.5F, 1.0F}) {
            for (long time = 0; time < 3000; time += 250) {
                double[] before = paint(energy, 0.0F, time);
                for (int percent = 5; percent <= 100; percent += 5) {
                    double[] now = paint(energy, percent / 100.0F, time);
                    double changed = 0.0;
                    for (int at = 0; at < now.length; at++) {
                        changed += Math.abs(now[at] - before[at]);
                    }
                    assertTrue(changed > 0.5, "nothing to see at " + percent + "% with " + energy);
                    before = now;
                }
            }
        }
    }

    /** From one frame to the next the light of the whole fire hardly changes, also when its clock starts again. */
    @Test
    void theFireNeverFlashes() {
        for (float energy : new float[] {0.05F, 0.5F, 1.0F}) {
            double usual = shine(energy);
            double before = total(paint(energy, 0.5F, 0));
            for (long time = 50; time < 62_000; time += 50) {
                double now = total(paint(energy, 0.5F, time));
                assertTrue(Math.abs(now - before) < usual * 0.09, "flashes at " + time + " with " + energy
                        + ": " + before + " to " + now);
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
