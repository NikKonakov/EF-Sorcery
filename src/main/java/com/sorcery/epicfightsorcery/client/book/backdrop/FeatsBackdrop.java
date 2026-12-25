package com.sorcery.epicfightsorcery.client.book.backdrop;

import java.util.Random;
import java.util.function.LongFunction;

/**
 * The Trials page: a night of falling stars. Golden dust sinks slowly, and comets cross the sky. The
 * more the player has done, the more gold comes into the night ({@link TrialsLight}): from the foot,
 * from the two sides, and at last from everywhere.
 */
public final class FeatsBackdrop extends Backdrop {

    private static final int GOLD = 0xE8B95A;
    private static final int PALE = 0xF2DDAA;
    private static final int DUST = 80;
    private static final int COMETS = 3;
    private static final int COMET_MILLIS = 7300;
    /** The part of its time in which a comet is seen; the rest of the time the sky is quiet. */
    private static final double COMET_SEEN = 0.2;
    private static final int TAIL = 46;

    /** The gold of the light. Darker than the tree and the texts, which stand on it. */
    private static final int DAWN = 0xD08A24;
    /** Light from a side is painted in this many layers, each a little longer than the one before. */
    private static final int LAYERS = 14;
    /** The height of a strip of that light. Its end is wavy, strip by strip. */
    private static final int STRIP = 4;
    /** Tunes how far the light reaches from a side and how strong it is at the frame, at its first gleam and when full. */
    private static final double REACH_FIRST = 30.0;
    private static final double REACH_FULL = 172.0;
    private static final double STRENGTH_FIRST = 0.12;
    private static final double STRENGTH_FULL = 0.42;
    /** Tunes how strong the light over the whole page is, at its top and at its foot. */
    private static final double ALL_TOP = 0.27;
    private static final double ALL_FOOT = 0.36;

    private final int[] dustX = new int[DUST];
    private final int[] dustPeriod = new int[DUST];
    private final double[] dustStart = new double[DUST];

    private final LongFunction<TrialsLight> light;

    /** @param light the light at a moment of the clock */
    public FeatsBackdrop(LongFunction<TrialsLight> light) {
        super(0xFF080609, new StarField(53L, 130, GOLD));
        this.light = light;
        Random random = new Random(59L);
        for (int i = 0; i < DUST; i++) {
            this.dustX[i] = random.nextInt(WIDTH);
            this.dustPeriod[i] = 14_000 + random.nextInt(12_000);
            this.dustStart[i] = random.nextDouble();
        }
    }

    @Override
    protected void drawEnergy(long millis) {
        TrialsLight now = this.light.apply(millis);
        this.dawn(now, millis);
        for (int band = 0; band < 6; band++) {
            // Warm light from below, as if from a fire far away.
            int height = 14 + band * 9 + (int) Math.round(now.foot() * band * 5.0);
            this.glow(0, HEIGHT - height, WIDTH, height, 0x7A4A12, 0.035 + 0.045 * now.foot());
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

    private void dawn(TrialsLight now, long millis) {
        if (now.all() > 0.0) {
            for (int y = 0; y < HEIGHT; y += STRIP) {
                double down = y / (double) HEIGHT;
                this.glow(0, y, WIDTH, STRIP, DAWN, now.all() * (ALL_TOP + (ALL_FOOT - ALL_TOP) * down));
            }
        }
        this.side(now.left(), true, millis);
        this.side(now.right(), false, millis);
    }

    /** Gold that comes in from one side and fades towards the middle. Its end moves like light on water. */
    private void side(double share, boolean left, long millis) {
        if (share <= 0.0) {
            return;
        }
        double strength = (STRENGTH_FIRST + (STRENGTH_FULL - STRENGTH_FIRST) * share) * Math.min(1.0, share * 4.0);
        double[] layers = new double[LAYERS];
        for (int i = 0; i < LAYERS; i++) {
            // An opacity has only 256 steps. Shared out like this the layers do not change all at once, which would
            // be seen as a jerk while the light grows.
            layers[i] = (Math.round(strength * 255.0 * (i + 1) / LAYERS) - Math.round(strength * 255.0 * i / LAYERS)) / 255.0;
        }
        for (int y = 0; y < HEIGHT; y += STRIP) {
            double wave = Math.sin(y / 27.0 + turn(millis, 9700) * 2.0 * Math.PI) * 9.0
                    + Math.sin(y / 11.0 - turn(millis, 7300) * 2.0 * Math.PI) * 4.0;
            double reach = REACH_FIRST + (REACH_FULL - REACH_FIRST) * share + wave * share;
            for (int i = 1; i <= LAYERS; i++) {
                int width = (int) Math.round(reach * Math.pow(i / (double) LAYERS, 1.3));
                this.glow(left ? 0 : WIDTH - width, y, width, STRIP, DAWN, layers[i - 1]);
            }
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
