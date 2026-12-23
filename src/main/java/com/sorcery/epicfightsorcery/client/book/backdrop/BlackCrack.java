package com.sorcery.epicfightsorcery.client.book.backdrop;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A black crack with a red edge that splits the Style page for a second, starting at the "???" step:
 * a hint at what may stand there one day, and nothing more. It lies behind the steps and the texts.
 * <p>
 * It opens fast and fades evenly, and it keeps one shape, so it is a crack and not a flicker. Its
 * pixels are laid out once, when it is made. No Minecraft classes. {@code client/book/CrackClock}
 * says when it comes.
 */
public final class BlackCrack {

    /** Milliseconds: until it is wholly open, until it begins to fade, and until it is gone. */
    static final int OPEN = 130;
    static final int FADES = 420;
    public static final int LASTS = 1100;

    /** From the outside in: a glow, the red edge, and the black. Each is one pixel further in than the one before. */
    private static final int[] COLORS = {0x8A0C22, 0xD81E3A, 0x000000};
    private static final double[] STRENGTHS = {0.35, 0.90, 1.0};

    private static final int LONGEST = 250;
    /** The longest way from the start to the tip of a side branch: two branches of at most 39 pixels, one on the other. */
    private static final int FARTHEST = LONGEST + 2 * 39;
    /** From this pixel on the main line is thinner. */
    private static final int TAPERS = 170;

    /**
     * One pixel of the page that belongs to the crack.
     *
     * @param layer its place in {@link #COLORS}
     * @param step  how many pixels lie between it and the start, along the crack. They open in this order
     */
    private record Pixel(int x, int y, int layer, int step) {
    }

    private final List<Pixel> pixels = new ArrayList<>();
    /** Only while the crack is laid out: for each pixel of the page 0, or its layer plus 1, and its step. */
    private int[] layers = new int[Backdrop.WIDTH * Backdrop.HEIGHT];
    private int[] steps = new int[Backdrop.WIDTH * Backdrop.HEIGHT];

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
        for (int at = 0; at < this.layers.length; at++) {
            if (this.layers[at] > 0) {
                this.pixels.add(new Pixel(at % Backdrop.WIDTH, at / Backdrop.WIDTH, this.layers[at] - 1, this.steps[at]));
            }
        }
        this.layers = null;
        this.steps = null;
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
            for (int layer = 0; layer < COLORS.length; layer++) {
                int around = COLORS.length - 1 - layer;
                this.square((int) Math.floor(x) - width / 2 - around, (int) Math.floor(y) - width / 2 - around,
                        width + 2 * around, layer, before + step);
            }
        }
    }

    /**
     * Gives the pixels of a square to a layer. A pixel belongs to the innermost layer that touches it
     * and to no other. Were it painted once for each square that covers it, the see-through colours
     * would add up, and the crack would stay dark to the end and then snap off instead of fading.
     */
    private void square(int left, int top, int size, int layer, int step) {
        for (int y = Math.max(0, top); y < Math.min(Backdrop.HEIGHT, top + size); y++) {
            for (int x = Math.max(0, left); x < Math.min(Backdrop.WIDTH, left + size); x++) {
                int at = y * Backdrop.WIDTH + x;
                if (layer + 1 > this.layers[at]) {
                    this.layers[at] = layer + 1;
                    this.steps[at] = step;
                } else if (layer + 1 == this.layers[at]) {
                    this.steps[at] = Math.min(this.steps[at], step);
                }
            }
        }
    }

    /** @param since milliseconds since it began; before that and after {@link #LASTS} nothing is painted */
    public void draw(Canvas canvas, long since) {
        if (since < 0 || since >= LASTS) {
            return;
        }
        double open = since * FARTHEST / (double) OPEN;
        double strength = since < FADES ? 1.0 : 1.0 - (since - FADES) / (double) (LASTS - FADES);
        for (Pixel pixel : this.pixels) {
            if (pixel.step() <= open) {
                int alpha = (int) Math.round(STRENGTHS[pixel.layer()] * strength * 255.0);
                canvas.fill(pixel.x(), pixel.y(), pixel.x() + 1, pixel.y() + 1, alpha << 24 | COLORS[pixel.layer()]);
            }
        }
    }
}
