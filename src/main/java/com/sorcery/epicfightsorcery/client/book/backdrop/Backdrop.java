package com.sorcery.epicfightsorcery.client.book.backdrop;

/**
 * The moving picture behind one page of the book: nearly black, with shining stars and the page's
 * own kind of energy.
 * <p>
 * No Minecraft classes. Everything follows from the clock, so there is no state to update, and all
 * stars and sparks are laid out once, when the backdrop is made: a frame allocates nothing.
 * Coordinates start at the page's upper left corner. Nothing is painted outside the page.
 */
public abstract class Backdrop {

    /** The size of a page of the book, in GUI pixels. */
    public static final int WIDTH = 300;
    public static final int HEIGHT = 196;

    private final int base;
    private final StarField stars;

    /** The canvas of the frame being drawn; the helpers below paint on it. */
    private Canvas canvas;

    protected Backdrop(int base, StarField stars) {
        this.base = base;
        this.stars = stars;
    }

    /** The page's own near-black, solid. The open tab has it too, so that it joins the page. */
    public final int base() {
        return this.base;
    }

    /** Paints the frame for this moment. {@code millis} is any clock that keeps running. */
    public final void draw(Canvas target, long millis) {
        this.canvas = target;
        target.fill(0, 0, WIDTH, HEIGHT, this.base);
        this.stars.draw(this, millis);
        this.drawEnergy(millis);
        this.canvas = null;
    }

    /** The part that is different on every page. */
    protected abstract void drawEnergy(long millis);

    /** A rectangle in a colour 0xRRGGBB with a strength from 0 to 1, cut at the edges of the page. */
    protected final void glow(int x, int y, int width, int height, int rgb, double strength) {
        int alpha = (int) Math.round(Math.clamp(strength, 0.0, 1.0) * 255.0);
        int x0 = Math.max(0, x);
        int y0 = Math.max(0, y);
        int x1 = Math.min(WIDTH, x + width);
        int y1 = Math.min(HEIGHT, y + height);
        if (alpha > 0 && x0 < x1 && y0 < y1) {
            this.canvas.fill(x0, y0, x1, y1, alpha << 24 | rgb);
        }
    }

    protected final void dot(int x, int y, int rgb, double strength) {
        this.glow(x, y, 1, 1, rgb, strength);
    }

    /** From 0 to 1 and back, smoothly, once per period. */
    protected static double breathe(long millis, int period, double start) {
        return 0.5 - 0.5 * Math.cos((turn(millis, period) + start) * 2.0 * Math.PI);
    }

    /** Where in its period a clock is: 0 up to, not including, 1. */
    protected static double turn(long millis, int period) {
        return Math.floorMod(millis, (long) period) / (double) period;
    }

    /** The part after the point, also below zero: 1.25 gives 0.25, and so does -0.75. */
    protected static double part(double value) {
        return value - Math.floor(value);
    }
}
