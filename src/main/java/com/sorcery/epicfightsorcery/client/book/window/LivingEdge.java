package com.sorcery.epicfightsorcery.client.book.window;

import java.util.function.IntToDoubleFunction;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;

/**
 * What moves on the window's frame. Every page has its own: a calm glint, fire, embers, or the answer
 * to a lightning that hits the frame. It is slow and stays at the edge, so that it does not pull the eye from the
 * text.
 * <p>
 * No Minecraft classes. Everything follows from the clock, like the backdrops, and
 * from the hits that {@link #struck} tells of. Coordinates are those
 * of {@link WindowArea}.
 */
public interface LivingEdge {

    /** Lights the frame up inside a rectangle. How much a pixel answers is the light picture's: edges do, grooves do not. */
    @FunctionalInterface
    interface Light {
        /** @param strength 0 to 1 */
        void shine(int x0, int y0, int x1, int y1, double strength);
    }

    /** What lies behind the frame and the page: flames and sparks around the window. */
    void behind(Canvas canvas, long millis);

    /** The light on the frame. */
    void shine(Light light, long millis);

    /** What lies on the frame, over its light. */
    default void onTop(Canvas canvas, long millis) {
    }

    /**
     * A {@link BlackCrack} hits the frame. Only the Style page has lightnings, so only its edge answers.
     *
     * @param seed rolls what is left to chance
     * @param x    the place on the frame
     * @param y    the same
     * @param when the clock's milliseconds at which it gets there; it may lie a moment ahead
     */
    default void struck(long seed, int x, int y, long when) {
    }

    /** The width of the strips in which light runs along the frame. */
    int STRIP = 3;
    /** Weaker light than this cannot be seen and is not drawn. */
    double FAINTEST = 0.03;

    /**
     * Light that depends on the way along the frame only.
     *
     * @param strength for a place along the frame ({@link WindowArea#along}) how strong the light is there
     */
    static void around(Light light, IntToDoubleFunction strength) {
        int upper = WindowArea.PAGE_Y + 4;
        int lower = WindowArea.PAGE_Y + 190;
        for (int x = WindowArea.AIR; x < WindowArea.WIDTH - WindowArea.AIR; x += STRIP) {
            strip(light, x, WindowArea.AIR, x + STRIP, upper, strength.applyAsDouble(WindowArea.along(x + 1, WindowArea.TOP)));
            strip(light, x, lower, x + STRIP, WindowArea.HEIGHT - WindowArea.AIR,
                    strength.applyAsDouble(WindowArea.along(x + 1, WindowArea.BOTTOM)));
        }
        for (int y = upper; y < lower; y += STRIP) {
            int end = Math.min(lower, y + STRIP);
            strip(light, 0, y, WindowArea.PAGE_X + 4, end, strength.applyAsDouble(WindowArea.along(WindowArea.LEFT, y + 1)));
            strip(light, WindowArea.WIDTH - WindowArea.PAGE_X - 4, y, WindowArea.WIDTH, end,
                    strength.applyAsDouble(WindowArea.along(WindowArea.RIGHT, y + 1)));
        }
    }

    private static void strip(Light light, int x0, int y0, int x1, int y1, double strength) {
        if (strength >= FAINTEST) {
            light.shine(x0, y0, x1, y1, Math.min(1.0, strength));
        }
    }

    /** One pixel in a colour 0xRRGGBB, if it can be seen and lies in the window. */
    static void dot(Canvas canvas, int x, int y, int rgb, double strength) {
        int alpha = (int) Math.round(Math.clamp(strength, 0.0, 1.0) * 255.0);
        if (alpha > 0 && FrameShape.inside(x, y)) {
            canvas.fill(x, y, x + 1, y + 1, alpha << 24 | rgb);
        }
    }

    /** A bell: 1 in the middle, nearly nothing at twice the width. */
    static double bell(double away, double width) {
        double part = away / width;
        return Math.exp(-part * part);
    }
}
