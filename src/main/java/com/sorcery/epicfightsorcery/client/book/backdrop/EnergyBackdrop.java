package com.sorcery.epicfightsorcery.client.book.backdrop;

import java.util.Random;

/**
 * The Cursed Energy page: low violet and blue flames at the foot of the page throw embers. The fire
 * in the middle is {@link EnergyFlame}'s.
 */
public final class EnergyBackdrop extends Backdrop {

    private static final int OUTER = 0x3B1E8F;
    private static final int MIDDLE = 0x6A2FD6;
    private static final int INNER = 0x5AA0FF;
    private static final int TONGUE_WIDTH = 3;
    private static final int EMBERS = 70;

    private final int[] emberX = new int[EMBERS];
    private final int[] emberPeriod = new int[EMBERS];
    private final double[] emberStart = new double[EMBERS];

    public EnergyBackdrop() {
        super(0xFF07040E, new StarField(24L, 160, 0xD6C2FF));
        Random random = new Random(29L);
        for (int i = 0; i < EMBERS; i++) {
            this.emberX[i] = random.nextInt(WIDTH);
            this.emberPeriod[i] = 5000 + random.nextInt(6000);
            this.emberStart[i] = random.nextDouble();
        }
    }

    @Override
    protected void drawEnergy(long millis) {
        double time = turn(millis, 60_000) * 2.0 * Math.PI;
        for (int x = 0; x < WIDTH; x += TONGUE_WIDTH) {
            // Waves of different length that run at different speeds: the sum repeats only once a minute.
            // Every speed is a whole number of turns a minute, so the flames do not jump when the clock wraps.
            double wave = Math.sin(x / 13.0 + time * 17.0) + Math.sin(x / 7.3 - time * 29.0) * 0.7
                    + Math.sin(x / 31.0 + time * 7.0) * 1.3;
            double height = 15.0 + wave * 4.2;
            this.tongue(x, height, OUTER, 0.30);
            this.tongue(x, height * 0.62, MIDDLE, 0.34);
            this.tongue(x, height * 0.30, INNER, 0.30);
        }
        for (int i = 0; i < EMBERS; i++) {
            double way = part(turn(millis, this.emberPeriod[i]) + this.emberStart[i]);
            int x = this.emberX[i] + (int) Math.round(Math.sin(way * 9.0 + i) * 5.0);
            int y = (int) (HEIGHT - 12 - way * (HEIGHT - 20));
            double strength = Math.sin(Math.min(1.0, way * 4.0) * Math.PI / 2.0) * (1.0 - way);
            int rgb = i % 3 == 0 ? INNER : 0x9A5CFF;
            this.dot(x, y, rgb, strength * 0.95);
            this.dot(x, y + 1, rgb, strength * 0.45);
            this.dot(x, y + 2, rgb, strength * 0.2);
        }
    }

    /** One flame, weaker towards its tip. */
    private void tongue(int x, double height, int rgb, double strength) {
        int steps = 4;
        for (int i = 0; i < steps; i++) {
            int reach = (int) Math.round(height * (steps - i) / steps);
            // The parts lie over each other, so the foot is the brightest.
            this.glow(x, HEIGHT - reach, TONGUE_WIDTH, reach, rgb, strength / steps * 1.4);
        }
    }
}
