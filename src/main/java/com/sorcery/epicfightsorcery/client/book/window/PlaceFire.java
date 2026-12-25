package com.sorcery.epicfightsorcery.client.book.window;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;

/**
 * Cursed energy that burns on a small rectangle: flames around it that lick upwards, and flames
 * inside it that rise from its foot. The same fire as on the frame of the Cursed Energy page
 * ({@link FireEdge}), for a place that is smaller than a window. {@link Flames} counts its pixels
 * in rows as wide as the book's window, so the rectangle lies in a corner of such a field.
 */
public final class PlaceFire {

    /** Room for the flames around the rectangle. No flame gets this far. */
    public static final int AIR = 14;

    private static final UiAccent ACCENT = UiAccent.ENERGY;
    /** The opacity of a flame's outer, middle and inner colour. */
    private static final int[] AROUND_ALPHA = {170, 230, 255};
    private static final int[] INSIDE_ALPHA = {200, 235, 255};

    private final Flames around;
    private final Flames inside;

    /**
     * @param aroundReach how far the flames around the rectangle reach, before chance has its say
     * @param insideReach the same for those that rise from its foot
     * @param seed        another number is another fire
     */
    public PlaceFire(int width, int height, double aroundReach, double insideReach, long seed) {
        int rows = height + 2 * AIR;
        float[] outer = FireEdge.field(rows);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                outer[at(x, y)] = 0.0F;
            }
        }
        this.around = new Flames(FireEdge.spread(outer), aroundReach, seed);

        float[] foot = FireEdge.field(rows);
        for (int x = 1; x < width - 1; x++) {
            foot[at(x, height - 1)] = 0.0F;
        }
        FireEdge.spread(foot);
        float[] inner = FireEdge.field(rows);
        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                inner[at(x, y)] = foot[at(x, y)];
            }
        }
        this.inside = new Flames(inner, insideReach, seed + 50L);
    }

    private static int at(int x, int y) {
        return (y + AIR) * WindowArea.WIDTH + x + AIR;
    }

    /** The flames around the rectangle whose corner is at x, y. They leave its inside free. */
    public void drawAround(Canvas canvas, int x, int y, long millis) {
        this.around.draw(moved(canvas, x, y), millis, ACCENT, AROUND_ALPHA);
    }

    /** The flames inside it. They leave its outermost pixels free, for a frame. */
    public void drawInside(Canvas canvas, int x, int y, long millis) {
        this.inside.draw(moved(canvas, x, y), millis, ACCENT, INSIDE_ALPHA);
    }

    private static Canvas moved(Canvas canvas, int x, int y) {
        int right = x - AIR;
        int down = y - AIR;
        return (x0, y0, x1, y1, color) -> canvas.fill(x0 + right, y0 + down, x1 + right, y1 + down, color);
    }
}
