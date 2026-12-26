package com.sorcery.epicfightsorcery.client.book.window;

import java.util.Random;

/** A field of soft random spots, 0 to 1, that climbs without end and after one loop is back where it was. */
final class ClimbingSpots {

    private final int width;
    private final int height;
    private final float[][] spots;

    /**
     * @param width  the size of a spot in pixels
     * @param climb  how many spots climb by in a loop
     */
    ClimbingSpots(long seed, int width, int height, int climb) {
        this.width = width;
        this.height = height;
        this.spots = new float[climb][WindowArea.WIDTH / width + 2];
        Random random = new Random(seed);
        for (float[] row : this.spots) {
            for (int i = 0; i < row.length; i++) {
                row[i] = random.nextFloat();
            }
        }
    }

    /** The field at a pixel. Between the middles of two spots it goes over softly from one to the other. */
    double at(int x, int y, double loop) {
        double down = y / (double) this.height + loop * this.spots.length;
        int upper = (int) Math.floor(down);
        double fall = soft(down - upper);
        int column = x / this.width;
        double along = soft(x % this.width / (double) this.width);
        float[] first = this.spots[Math.floorMod(upper, this.spots.length)];
        float[] second = this.spots[Math.floorMod(upper + 1, this.spots.length)];
        double a = first[column] + (first[column + 1] - first[column]) * along;
        double b = second[column] + (second[column + 1] - second[column]) * along;
        return a + (b - a) * fall;
    }

    private static double soft(double value) {
        return value * value * (3.0 - 2.0 * value);
    }
}
