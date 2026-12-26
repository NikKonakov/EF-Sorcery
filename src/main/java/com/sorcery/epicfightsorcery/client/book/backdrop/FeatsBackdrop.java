package com.sorcery.epicfightsorcery.client.book.backdrop;

import java.util.Random;

/** The Trials page: a night of falling stars. Golden dust sinks slowly, and comets cross the sky. */
public final class FeatsBackdrop extends Backdrop {

    private static final int GOLD = 0xE8B95A;
    private static final int PALE = 0xF2DDAA;
    private static final int DUST = 80;
    private static final int COMETS = 3;
    private static final int COMET_MILLIS = 7300;
    /** The part of its time in which a comet is seen; the rest of the time the sky is quiet. */
    private static final double COMET_SEEN = 0.2;
    private static final int TAIL = 46;

    private final int[] dustX = new int[DUST];
    private final int[] dustPeriod = new int[DUST];
    private final double[] dustStart = new double[DUST];

    public FeatsBackdrop() {
        super(0xFF080609, new StarField(53L, 130, GOLD));
        Random random = new Random(59L);
        for (int i = 0; i < DUST; i++) {
            this.dustX[i] = random.nextInt(WIDTH);
            this.dustPeriod[i] = 14_000 + random.nextInt(12_000);
            this.dustStart[i] = random.nextDouble();
        }
    }

    @Override
    protected void drawEnergy(long millis) {
        for (int band = 0; band < 6; band++) {
            // Warm light from below, as if from a fire far away.
            int height = 14 + band * 9;
            this.glow(0, HEIGHT - height, WIDTH, height, 0x7A4A12, 0.035);
        }
        for (int i = 0; i < DUST; i++) {
            double way = part(turn(millis, this.dustPeriod[i]) + this.dustStart[i]);
            int x = this.dustX[i] + (int) Math.round(Math.sin(way * 14.0 + i) * 6.0);
            this.dot(x, (int) (way * HEIGHT), GOLD, 0.6 * Math.sin(way * Math.PI));
        }
        for (int i = 0; i < COMETS; i++) {
            this.comet(i, millis);
        }
    }

    private void comet(int number, long millis) {
        long own = millis + number * (COMET_MILLIS / COMETS) + number * 311L;
        double way = turn(own, COMET_MILLIS) / COMET_SEEN;
        if (way >= 1.0) {
            return;
        }
        // Each pass starts somewhere else; the numbers only have to look random.
        long pass = Math.floorDiv(own, (long) COMET_MILLIS);
        int startX = (int) Math.floorMod(pass * 97L + number * 61L, (long) WIDTH) + 40;
        int startY = (int) Math.floorMod(pass * 53L + number * 37L, 60L) - 20;
        double strength = Math.sin(way * Math.PI);
        int headX = startX - (int) (way * 150.0);
        int headY = startY + (int) (way * 100.0);
        for (int i = 0; i < TAIL; i++) {
            double fade = 1.0 - i / (double) TAIL;
            this.dot(headX + i, headY - i * 2 / 3, i < 6 ? PALE : GOLD, strength * fade);
            this.dot(headX + i, headY - i * 2 / 3 + 1, GOLD, strength * fade * 0.4);
        }
        this.glow(headX - 1, headY - 1, 3, 3, PALE, strength * 0.35);
    }
}
