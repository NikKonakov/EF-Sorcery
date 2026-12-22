package com.sorcery.epicfightsorcery.client.book.backdrop;

import java.util.Random;

/**
 * The player's cursed energy as a fire, in the middle of the Cursed Energy page. The more energy,
 * the higher and wider it burns; with none left it is a small flame that is nearly out. It stands
 * in a flat ring that fills with the Focus.
 * <p>
 * No Minecraft classes, like the backdrops. It keeps no state: the same energy at the same moment
 * gives the same picture.
 * <p>
 * How the fire is made: a drop shape, wide at the foot and pointed at the top, is eaten away by two
 * layers of soft random spots that climb through it. Near the top little of the shape is left, so
 * the spots tear pieces off it, and those are the tongues that come loose.
 */
public final class EnergyFlame {

    /** How far everything here reaches from its middle: to a side, up and down. */
    public static final int SIDE = 38;
    public static final int UP = 66;
    public static final int DOWN = 41;

    /** The foot of the fire and the middle of the ring, under the middle of the whole. */
    private static final int FOOT = 32;

    /** The fire's colours from the outside in, and the heat at which each begins. */
    private static final int[] FIRE = {0xE0211466, 0xF03A22B8, 0xFF7440F0, 0xFFB48CFF, 0xFFF3EAFF};
    private static final double[] BEGINS = {-0.12, 0.17, 0.40, 0.66, 0.90};

    /** The large flame in the middle and the two at its sides. */
    private static final Tongue[] TONGUES = {
            new Tongue(0.0, 1.0, 0.95, 1.12, 47, 83),
            new Tongue(-0.62, 0.60, 0.55, 0.80, 61, 97),
            new Tongue(0.60, 0.72, 0.55, 0.85, 53, 101)};

    private static final SpotLayer LARGE = new SpotLayer(41L, 9, 15, 171);
    private static final SpotLayer SMALL = new SpotLayer(43L, 5, 7, 514);

    private static final int MOST_SPARKS = 22;

    private static final int RING_DOTS = 72;
    private static final int RING_WIDTH = 36;
    private static final int RING_HEIGHT = 7;
    private static final int RING_EMPTY = 0x2A2440;
    /** How strong the two sides of the ring are. */
    private static final int RING_NEAR = 0xFF000000;
    private static final int RING_FAR = 0xB0000000;
    /** The colours of the Focus bar on the HUD: charging, and full. */
    private static final int FOCUS = 0x2F7BEA;
    private static final int FOCUS_FULL = 0x21B6E8;

    /**
     * @param energy how full the player's cursed energy is, 0 to 1
     * @param focus  how full the Focus is, 0 to 1
     */
    public static void draw(Canvas canvas, int centerX, int centerY, float energy, float focus, long millis) {
        double full = Math.clamp(energy, 0.0, 1.0);
        int footY = centerY + FOOT;
        drawFire(canvas, centerX, footY, full, millis);
        drawSparks(canvas, centerX, footY, full, millis);
        drawRing(canvas, centerX, footY, Math.clamp(focus, 0.0, 1.0));
    }

    private static void drawFire(Canvas canvas, int centerX, int footY, double full, long millis) {
        // Not in step with the energy: the first bit of it already shows.
        double size = Math.pow(full, 0.65);
        double height = 13.0 + 65.0 * size;
        double halfWidth = 4.5 + 18.5 * size;
        double minute = Backdrop.turn(millis, 60_000);
        int top = Math.min(FOOT + UP, (int) (height * 1.25));
        double hot = 0.62 + 0.38 * size;
        int side = Math.min(SIDE, (int) (halfWidth * 1.8));
        double[] large = new double[2 * SIDE + 1];
        double[] small = new double[2 * SIDE + 1];
        double[] middle = new double[TONGUES.length];
        double[] width = new double[TONGUES.length];
        double[] heart = new double[TONGUES.length];

        for (int up = -3; up < top; up++) {
            double way = up / height;
            LARGE.row(large, up, minute);
            SMALL.row(small, up, minute);
            for (int i = 0; i < TONGUES.length; i++) {
                Tongue tongue = TONGUES[i];
                double tongueWay = way / tongue.height();
                middle[i] = halfWidth * (tongue.side() + tongue.sway(tongueWay, minute));
                width[i] = halfWidth * tongue.width() * profile(tongueWay);
                // The heart cools towards the tip and a little at the foot, and is cold where the drawing ends.
                heart[i] = tongue.heat() - 1.25 * Math.max(0.0, tongueWay - 0.45) - 0.09 * Math.max(0, 5 - up)
                        - 0.15 * Math.max(0, up - top + 10);
            }
            double wild = 0.75 + 0.75 * Math.max(0.0, way);

            int start = -side;
            int level = -1;
            for (int dx = -side; dx <= side + 1; dx++) {
                int here = -1;
                if (dx <= side) {
                    double inside = Double.NEGATIVE_INFINITY;
                    for (int i = 0; i < TONGUES.length; i++) {
                        inside = Math.max(inside, heart[i] - Math.abs(dx - middle[i]) / width[i]);
                    }
                    double spots = large[dx + SIDE] * 0.65 + small[dx + SIDE] * 0.35 - 0.5;
                    here = levelAt((inside + spots * wild) * hot, full);
                }
                if (here != level) {
                    // Neighbouring pixels of one colour become one rectangle.
                    if (level >= 0) {
                        canvas.fill(centerX + start, footY - up, centerX + dx, footY - up + 1, FIRE[level]);
                    }
                    start = dx;
                    level = here;
                }
            }
        }
    }

    /** How wide the fire is at a height, 0 at the foot to 1 at the tip: a drop, widest low down. */
    private static double profile(double way) {
        if (way < 0.22) {
            double under = (0.22 - way) / 0.30;
            return Math.max(0.2, Math.sqrt(Math.max(0.0, 1.0 - under * under)));
        }
        double above = Math.min(1.0, (way - 0.22) / 0.90);
        return Math.max(0.2, 1.0 - Math.pow(above, 0.85));
    }

    private static int levelAt(double heat, double full) {
        // With little energy the brightest colours are missing.
        double brightest = 1.7 + full * 6.0;
        int level = -1;
        for (int i = 0; i < BEGINS.length && i <= brightest && heat > BEGINS[i]; i++) {
            level = i;
        }
        return level;
    }

    private static void drawSparks(Canvas canvas, int centerX, int footY, double full, long millis) {
        int sparks = (int) Math.round(MOST_SPARKS * full);
        for (int i = 0; i < sparks; i++) {
            double way = Backdrop.part(Backdrop.turn(millis, 1700 + i * 211 % 1300) + i * 0.381966);
            double from = (Backdrop.part(i * 0.618034) - 0.5) * 34.0;
            int x = centerX + (int) Math.round(from * (1.0 + way * 0.5) + Math.sin(way * 8.0 + i) * 3.0);
            int y = footY - 10 - (int) (way * (FOOT + UP - 14));
            double strength = Math.min(1.0, way * 5.0) * Math.sqrt(1.0 - way);
            int rgb = i % 3 == 0 ? 0x7FB4FF : 0xCDB2FF;
            canvas.fill(x, y, x + 1, y + 2, (int) (strength * 255.0) << 24 | rgb);
        }
    }

    /**
     * Dots in a flat ring around the foot of the fire, filled clockwise from its far side. The far
     * side shines through the flames, weaker than the near one, so that all of the Focus can be seen.
     */
    private static void drawRing(Canvas canvas, int centerX, int centerY, double focus) {
        // The least Focus lights a dot, as it does on the HUD bar.
        int filled = focus > 0.0 ? Math.max(1, (int) (focus * RING_DOTS)) : 0;
        for (int i = 0; i < RING_DOTS; i++) {
            double angle = (i / (double) RING_DOTS - 0.25) * 2.0 * Math.PI;
            int x = centerX + (int) Math.round(Math.cos(angle) * RING_WIDTH);
            int y = centerY + (int) Math.round(Math.sin(angle) * RING_HEIGHT);
            int size = i < filled ? 2 : 1;
            int rgb = i >= filled ? RING_EMPTY : filled == RING_DOTS ? FOCUS_FULL : FOCUS;
            boolean far = Math.sin(angle) < -0.5;
            canvas.fill(x, y, x + size, y + size, (far ? RING_FAR : RING_NEAR) | rgb);
        }
    }

    /**
     * One flame of the fire. Its numbers are parts of the whole fire's.
     *
     * @param side where it stands
     * @param heat how bright its heart is, against {@link #BEGINS}
     * @param slow how many times a minute it sways from side to side: a whole number, so that nothing jumps
     * @param fast the same for the second, smaller sway on top of the first
     */
    private record Tongue(double side, double height, double width, double heat, int slow, int fast) {

        /** How far it leans at a height: not at all at its foot, the most at its tip. */
        double sway(double way, double minute) {
            double turns = minute * 2.0 * Math.PI;
            return Math.max(0.0, way) * 0.28 * (Math.sin(way * 4.0 - turns * this.slow) + 0.6 * Math.sin(way * 7.0 - turns * this.fast));
        }
    }

    /** Soft random spots that climb without end and come back to where they were after a minute. */
    private static final class SpotLayer {

        private static final int COLUMNS = 32;

        private final double[][] spots;
        private final int spotHeight;
        /** For each pixel of a row: the spot at its left, and how far it is on the way to the next one. */
        private final int[] left = new int[2 * SIDE + 1];
        private final double[] along = new double[2 * SIDE + 1];

        /** @param climb how many spots the layer climbs in a minute */
        SpotLayer(long seed, int spotWidth, int spotHeight, int climb) {
            this.spotHeight = spotHeight;
            for (int i = 0; i < this.left.length; i++) {
                this.left[i] = i / spotWidth;
                this.along[i] = soft(i % spotWidth / (double) spotWidth);
            }
            this.spots = new double[climb][COLUMNS];
            Random random = new Random(seed);
            for (double[] row : this.spots) {
                for (int i = 0; i < COLUMNS; i++) {
                    row[i] = random.nextDouble();
                }
            }
        }

        /** Fills a row of pixels at a height with values from 0 to 1. */
        void row(double[] row, int up, double minute) {
            double at = up / (double) this.spotHeight - minute * this.spots.length;
            int below = (int) Math.floor(at);
            double[] lower = this.spots[Math.floorMod(below, this.spots.length)];
            double[] upper = this.spots[Math.floorMod(below + 1, this.spots.length)];
            double rise = soft(at - below);
            for (int i = 0; i < row.length; i++) {
                int column = this.left[i];
                double low = lower[column] + (lower[column + 1] - lower[column]) * this.along[i];
                double high = upper[column] + (upper[column + 1] - upper[column]) * this.along[i];
                row[i] = low + (high - low) * rise;
            }
        }

        private static double soft(double value) {
            return value * value * (3.0 - 2.0 * value);
        }
    }

    private EnergyFlame() {
    }
}
