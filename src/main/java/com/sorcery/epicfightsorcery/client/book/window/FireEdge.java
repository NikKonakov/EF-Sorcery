package com.sorcery.epicfightsorcery.client.book.window;

import java.util.Arrays;

import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;

/**
 * The Cursed Energy page: the outer edge of the frame burns.
 * <p>
 * How the fire is made: once, for every pixel around the frame, how far it is from the frame for
 * something that rises easily, goes sideways less easily and hardly sinks. Soft random spots climb
 * through that, and a pixel burns where it is near enough to beat the spot it lies in. So the
 * flames lick upwards, tear off and never leave the frame.
 */
public final class FireEdge implements LivingEdge {

    /** Tunes how far the flames reach from the frame, and the low ones at its foot. */
    private static final double REACH = 6.2;
    private static final double FOOT_REACH = 4.0;
    /** The price of one pixel upwards, sideways and downwards. */
    private static final float UP = 0.42F;
    private static final float SIDEWAYS = 1.0F;
    private static final float DOWN = 2.4F;
    static final float TOO_FAR = 99.0F;

    /** The flames are low above this line and left of the ghost, where the tabs are. */
    private static final int TABS_BOTTOM = 46;
    private static final int TABS_LEFT = 20;
    /** The ghost of the Technique tab does not burn: so much room is kept free from its left edge to both sides. */
    private static final int GHOST_LEFT = 4;
    private static final int GHOST_RIGHT = 34;
    /** Behind the ghost the flames take this many pixels to grow to their full height. */
    private static final int GROWS_OVER = 40;

    /** The opacity of a flame's outer, middle and inner colour. */
    private static final int[] AROUND_ALPHA = {150, 222, 250};
    private static final int[] FOOT_ALPHA = {90, 160, 205};

    private static final int SPARKS = 18;

    private final UiAccent accent;
    private final Flames around;
    private final Flames foot;

    /** @param ghostX the left edge of the ghost tab in the window */
    public FireEdge(UiAccent accent, FrameShape shape, int ghostX) {
        this.accent = accent;
        this.around = new Flames(heatAround(shape, ghostX), REACH, 5L);
        float[] line = field(WindowArea.HEIGHT);
        for (int x = 9; x < WindowArea.WIDTH - 9; x++) {
            line[(WindowArea.HEIGHT - WindowArea.AIR + 1) * WindowArea.WIDTH + x] = 0.0F;
        }
        this.foot = new Flames(spread(line), FOOT_REACH, 7L);
    }

    @Override
    public void behind(Canvas canvas, long millis) {
        this.around.draw(canvas, millis, this.accent, AROUND_ALPHA);
        for (int i = 0; i < SPARKS; i++) {
            double way = Backdrop.part(Backdrop.turn(millis, 2200 + i * 311 % 2000) + i * 0.618034);
            int off = (int) Math.round(1.0 + way * 6.0 + Math.sin(way * 9.0 + i) * 1.5);
            int x = i % 2 == 0 ? 8 - off : WindowArea.WIDTH - 9 + off;
            int y = 245 - (int) (Backdrop.part(i * 0.381966) * 170.0 + way * 60.0);
            LivingEdge.dot(canvas, x, y, way < 0.4 ? this.accent.light() : this.accent.base(), 1.0 - way);
        }
    }

    @Override
    public void onTop(Canvas canvas, long millis) {
        this.foot.draw(canvas, millis, this.accent, FOOT_ALPHA);
    }

    @Override
    public void shine(Light light, long millis) {
        // The frame shines where it burns: waves of light climb both sides.
        double time = Backdrop.turn(millis, Flames.LOOP_MILLIS) * 2.0 * Math.PI;
        for (int y = WindowArea.PAGE_Y; y < WindowArea.HEIGHT - WindowArea.AIR; y += 2 * STRIP) {
            double wave = 0.5 + 0.3 * Math.sin(y / 9.0 + time * 9.0) + 0.2 * Math.sin(y / 4.0 + time * 14.0);
            light.shine(0, y, 13, y + 2 * STRIP, 0.6 * wave);
            light.shine(WindowArea.WIDTH - 13, y, WindowArea.WIDTH, y + 2 * STRIP, 0.6 * wave);
        }
    }

    /** Room for the heat of so many rows as wide as the window, all of it cold. */
    static float[] field(int rows) {
        float[] field = new float[WindowArea.WIDTH * rows];
        Arrays.fill(field, TOO_FAR);
        return field;
    }

    /** How far each pixel around the frame is from it, for heat. The ghost tab begins at {@code ghostX}. */
    static float[] heatAround(FrameShape shape, int ghostX) {
        int ghostFrom = ghostX - GHOST_LEFT;
        int ghostTo = ghostX + GHOST_RIGHT;
        float[] heat = field(WindowArea.HEIGHT);
        for (int y = 0; y < WindowArea.HEIGHT; y++) {
            for (int x = 0; x < WindowArea.WIDTH; x++) {
                boolean ghost = y < TABS_BOTTOM && x >= ghostFrom && x < ghostTo;
                if (shape.has(x, y) && !ghost) {
                    heat[y * WindowArea.WIDTH + x] = 0.0F;
                }
            }
        }
        spread(heat);
        for (int y = 0; y < WindowArea.HEIGHT; y++) {
            for (int x = 0; x < WindowArea.WIDTH; x++) {
                boolean page = x >= WindowArea.PAGE_X && x < WindowArea.PAGE_RIGHT && y >= WindowArea.PAGE_Y && y < WindowArea.PAGE_BOTTOM;
                int at = y * WindowArea.WIDTH + x;
                if (page || shape.has(x, y)) {
                    heat[at] = TOO_FAR;
                } else if (y < TABS_BOTTOM) {
                    heat[at] *= farther(x, ghostFrom, ghostTo);
                }
            }
        }
        return heat;
    }

    /** At the top of the window heat has a longer way in some places, so the flames are lower there. */
    private static float farther(int x, int ghostFrom, int ghostTo) {
        if (x < TABS_LEFT || x >= ghostTo + GROWS_OVER) {
            return 1.0F;
        }
        if (x < ghostFrom) {
            return 2.0F; // on the tabs
        }
        if (x < ghostTo) {
            return TOO_FAR; // at the ghost
        }
        float near = 1.0F - (x - ghostTo) / (float) GROWS_OVER;
        return 1.0F + 9.0F * near * near;
    }

    /** Lets the heat run on from the pixels that have it, until nothing gets warmer. */
    static float[] spread(float[] heat) {
        int width = WindowArea.WIDTH;
        int rows = heat.length / width;
        boolean warmer = true;
        while (warmer) {
            warmer = false;
            // Rising heat runs through in one pass from below; the other ways take a few passes.
            for (int y = rows - 1; y >= 0; y--) {
                for (int x = 0; x < width; x++) {
                    int at = y * width + x;
                    float best = heat[at];
                    best = y + 1 < rows ? Math.min(best, heat[at + width] + UP) : best;
                    best = x > 0 ? Math.min(best, heat[at - 1] + SIDEWAYS) : best;
                    best = x + 1 < width ? Math.min(best, heat[at + 1] + SIDEWAYS) : best;
                    best = y > 0 ? Math.min(best, heat[at - width] + DOWN) : best;
                    // Farther than any flame reaches is not worth another pass.
                    if (best < heat[at] && best < 2.0 * REACH) {
                        heat[at] = best;
                        warmer = true;
                    }
                }
            }
        }
        return heat;
    }
}
