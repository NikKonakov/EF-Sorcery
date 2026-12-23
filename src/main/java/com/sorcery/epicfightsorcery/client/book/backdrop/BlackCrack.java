package com.sorcery.epicfightsorcery.client.book.backdrop;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A black crack with a red edge that splits the Style page for a second, starting at the "???" step:
 * a hint at what may stand there one day, and nothing more. It lies behind the steps and the texts.
 * <p>
 * It opens fast and fades slowly, and it keeps one shape, so it is a crack and not a flicker. The
 * lines are laid out once, when it is made. No Minecraft classes. {@code client/book/CrackClock}
 * says when it comes.
 */
public final class BlackCrack {

    /** Milliseconds: until it is wholly open, until it begins to fade, and until it is gone. */
    static final int OPEN = 130;
    static final int FADES = 420;
    public static final int LASTS = 1100;

    private static final int CORE = 0x000000;
    private static final int EDGE = 0xD81E3A;
    private static final int GLOW = 0x8A0C22;
    /** How strong the glow, the edge and the core are. */
    private static final double[] STRENGTHS = {0.16, 0.80, 1.0};
    private static final int[] COLORS = {GLOW, EDGE, CORE};

    private static final int LONGEST = 250;
    /** The longest way from the start to the tip of a side branch: two branches of at most 39 pixels, one on the other. */
    private static final int FARTHEST = LONGEST + 2 * 39;
    /** From this pixel on the main line is thinner. */
    private static final int TAPERS = 170;

    /**
     * One pixel of a line.
     *
     * @param step  how many pixels lie between it and the start, along the crack. They open in this order
     * @param width how wide the black is here
     */
    private record Spot(int x, int y, int step, int width) {
    }

    private final List<Spot> spots = new ArrayList<>();

    /**
     * @param x where it begins, from the page's upper left corner
     * @param y the same
     */
    public BlackCrack(long seed, int x, int y) {
        Random random = new Random(seed);
        // Across the page to the upper right, and two shorter ones to the lower left and the lower right.
        this.line(x, y, -0.62, 0, LONGEST, 2, random);
        this.line(x, y, 2.70, 0, 60, 1, random);
        this.line(x, y, 0.25, 0, 120, 1, random);
    }

    /**
     * Lays out one line and its side branches.
     *
     * @param heading which way it goes on the whole, in radians
     * @param before  how many pixels of the crack lead to its beginning
     * @param rank    2 for the main line, 0 for one that has no branches of its own
     */
    private void line(double x, double y, double heading, int before, int length, int rank, Random random) {
        double angle = heading;
        int straight = 0;
        for (int step = 0; step < length; step++) {
            if (straight-- == 0) {
                straight = 5 + random.nextInt(9);
                angle = heading + (random.nextDouble() - 0.5) * 1.7;
                if (rank > 0 && random.nextInt(3) == 0) {
                    this.line(x, y, angle + (random.nextBoolean() ? 0.9 : -0.9), before + step, 14 + random.nextInt(26), rank - 1, random);
                }
            }
            x += Math.cos(angle);
            y += Math.sin(angle);
            int width = rank == 2 && step < TAPERS ? 3 : rank == 0 ? 1 : 2;
            this.spots.add(new Spot((int) Math.floor(x), (int) Math.floor(y), before + step, width));
        }
    }

    /** @param since milliseconds since it began; before that and after {@link #LASTS} nothing is painted */
    public void draw(Canvas canvas, long since) {
        if (since < 0 || since >= LASTS) {
            return;
        }
        double open = since * FARTHEST / (double) OPEN;
        double strength = since < FADES ? 1.0 : 1.0 - (since - FADES) / (double) (LASTS - FADES);
        // The glow of the whole crack first, then its edge, then the black: where lines cross, no edge lies on the black.
        for (int layer = 0; layer < COLORS.length; layer++) {
            int color = (int) Math.round(STRENGTHS[layer] * strength * 255.0) << 24 | COLORS[layer];
            int around = COLORS.length - 1 - layer;
            for (Spot spot : this.spots) {
                if (spot.step() <= open) {
                    square(canvas, spot.x() - spot.width() / 2 - around, spot.y() - spot.width() / 2 - around,
                            spot.width() + 2 * around, color);
                }
            }
        }
    }

    /** Cut at the edges of the page. */
    private static void square(Canvas canvas, int x, int y, int size, int color) {
        int x0 = Math.max(0, x);
        int y0 = Math.max(0, y);
        int x1 = Math.min(Backdrop.WIDTH, x + size);
        int y1 = Math.min(Backdrop.HEIGHT, y + size);
        if (x0 < x1 && y0 < y1) {
            canvas.fill(x0, y0, x1, y1, color);
        }
    }
}
