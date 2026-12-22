package com.sorcery.epicfightsorcery.client.book.backdrop;

import java.util.Random;

/**
 * The stars of a page. Every star shines and fades in its own time, and the large ones grow a small
 * cross of light at their brightest. The field drifts slowly to one side, near stars faster than far
 * ones.
 */
final class StarField {

    private static final int[] COLORS = {0xCFC8E6, 0xB9C6F2, 0xD8CFEF, 0xA98BE0};
    /** GUI pixels per second for the nearest stars. */
    private static final double DRIFT = 1.6;

    private final double[] x;
    private final int[] y;
    private final double[] near;
    private final int[] period;
    private final double[] start;
    private final int[] color;

    /** @param tint a colour that every fourth star takes, 0xRRGGBB */
    StarField(long seed, int count, int tint) {
        Random random = new Random(seed); // a fixed seed: the sky is the same each time
        this.x = new double[count];
        this.y = new int[count];
        this.near = new double[count];
        this.period = new int[count];
        this.start = new double[count];
        this.color = new int[count];
        for (int i = 0; i < count; i++) {
            this.x[i] = random.nextDouble() * Backdrop.WIDTH;
            this.y[i] = random.nextInt(Backdrop.HEIGHT);
            double close = random.nextDouble();
            // Most stars are far away, and every sixth is a near one that shines.
            this.near[i] = i % 6 == 0 ? 0.65 + 0.35 * close : 0.5 * close * close;
            this.period[i] = 2600 + random.nextInt(4200);
            this.start[i] = random.nextDouble();
            this.color[i] = i % 4 == 0 ? tint : COLORS[random.nextInt(COLORS.length)];
        }
    }

    void draw(Backdrop page, long millis) {
        double seconds = millis / 1000.0;
        for (int i = 0; i < this.x.length; i++) {
            double close = this.near[i];
            double moved = this.x[i] - seconds * DRIFT * (0.15 + 0.85 * close);
            int px = (int) (Backdrop.part(moved / Backdrop.WIDTH) * Backdrop.WIDTH);
            double shine = Backdrop.breathe(millis, this.period[i], this.start[i]);
            page.dot(px, this.y[i], this.color[i], 0.20 + 0.20 * close + (0.30 + 0.35 * close) * shine);
            if (close > 0.45 && shine > 0.35) {
                double arm = (shine - 0.35) * 1.1 * close;
                this.cross(page, px, this.y[i], 1, arm, this.color[i]);
                if (close > 0.75) {
                    this.cross(page, px, this.y[i], 2, arm * 0.5, this.color[i]);
                }
            }
        }
    }

    private void cross(Backdrop page, int x, int y, int distance, double strength, int rgb) {
        page.dot(x - distance, y, rgb, strength);
        page.dot(x + distance, y, rgb, strength);
        page.dot(x, y - distance, rgb, strength);
        page.dot(x, y + distance, rgb, strength);
    }
}
