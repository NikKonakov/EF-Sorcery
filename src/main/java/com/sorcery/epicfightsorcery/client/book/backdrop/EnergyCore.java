package com.sorcery.epicfightsorcery.client.book.backdrop;

/**
 * The living heart of the Cursed Energy page: a ball of violet fire. The more cursed energy the
 * player holds, the larger and brighter it burns, and the more sparks circle around it. The ring
 * outside it fills with the Focus.
 * <p>
 * No Minecraft classes, like the backdrops. It keeps no state: the same energy at the same moment
 * gives the same picture.
 */
public final class EnergyCore {

    /** From the middle to the outside of the ring. */
    public static final int REACH = 38;

    /** The fire's colours from the outside in, and how strong each is over the ones outside it. */
    private static final int[] FIRE = {0x35189A, 0x5B2BD0, 0x8F5CF5, 0xC9B0FF, 0xF4ECFF};
    private static final double[] STRENGTH = {0.45, 0.75, 0.9, 0.95, 1.0};
    /** Where each colour begins: 0 is the edge of the ball, 1 its middle. */
    private static final double[] BEGINS = {0.0, 0.2, 0.42, 0.64, 0.84};

    /** From this far out the flames die down. */
    private static final int FLAMES_FADE = REACH - 11;

    private static final int MOST_SPARKS = 26;
    private static final int RING_DOTS = 72;
    private static final int RING_EMPTY = 0x2A2440;
    /** The colours of the Focus bar on the HUD: charging, and full. */
    private static final int FOCUS = 0x2F7BEA;
    private static final int FOCUS_FULL = 0x21B6E8;

    /**
     * @param energy how full the player's cursed energy is, 0 to 1
     * @param focus  how full the Focus is, 0 to 1
     */
    public static void draw(Canvas canvas, int centerX, int centerY, float energy, float focus, long millis) {
        double full = Math.clamp(energy, 0.0, 1.0);
        drawFire(canvas, centerX, centerY, full, millis);
        drawSparks(canvas, centerX, centerY, full, millis);
        drawFocusRing(canvas, centerX, centerY, Math.clamp(focus, 0.0, 1.0));
    }

    private static void drawFire(Canvas canvas, int centerX, int centerY, double full, long millis) {
        double radius = 9.0 + 17.0 * full;
        double brightness = 0.4 + 0.6 * full;
        // Whole numbers of turns a minute, so that nothing jumps when the clock wraps.
        double time = Backdrop.turn(millis, 60_000) * 2.0 * Math.PI;
        int box = (int) Math.ceil(radius * 1.45);
        for (int dy = -box; dy <= box; dy++) {
            int start = -box;
            int level = -1;
            for (int dx = -box; dx <= box + 1; dx++) {
                int here = dx > box ? -1 : levelAt(dx, dy, radius, full, time);
                if (here != level) {
                    // Neighbouring pixels of one colour become one rectangle.
                    fillLevel(canvas, centerX + start, centerX + dx, centerY + dy, level, brightness);
                    start = dx;
                    level = here;
                }
            }
        }
    }

    /** Which of the fire's colours a pixel has, or -1 outside the fire. */
    private static int levelAt(int dx, int dy, double radius, double full, double time) {
        // Flames reach further up than down.
        double high = dy < 0 ? dy * 0.8 : dy * 1.08;
        double inside = 1.0 - Math.sqrt(dx * dx + high * high) / radius;
        // The last flames die down before the ring, so none is cut off by it.
        inside -= Math.max(0.0, Math.hypot(dx, dy) - FLAMES_FADE) * 0.06;
        if (inside < -0.4) {
            return -1;
        }
        double flicker = 0.11 * Math.sin(dx * 0.42 + time * 37.0)
                + 0.10 * Math.sin(dy * 0.36 + time * 53.0)
                + 0.08 * Math.sin((dx + dy) * 0.27 - time * 29.0);
        double value = inside + flicker;
        int level = -1;
        for (int i = 0; i < BEGINS.length; i++) {
            // With little energy the brightest colours are missing.
            if (value > BEGINS[i] && i <= 2 + full * 3.0) {
                level = i;
            }
        }
        return level;
    }

    private static void fillLevel(Canvas canvas, int x0, int x1, int y, int level, double brightness) {
        if (level >= 0 && x1 > x0) {
            canvas.fill(x0, y, x1, y + 1, color(FIRE[level], STRENGTH[level] * brightness));
        }
    }

    private static void drawSparks(Canvas canvas, int centerX, int centerY, double full, long millis) {
        int sparks = (int) Math.round(MOST_SPARKS * full);
        for (int i = 0; i < sparks; i++) {
            int period = 3100 + i * 337 % 2600;
            double angle = (Backdrop.turn(millis, period) + i * 0.381966) * 2.0 * Math.PI;
            double away = 21.0 + 9.0 * full + i % 3 * 2.0;
            double tilt = i % 2 == 0 ? 0.55 : -0.55;
            // Two crossed orbits, seen from the side.
            double along = Math.cos(angle) * away;
            double across = Math.sin(angle) * away * 0.42;
            int x = centerX + (int) Math.round(along * Math.cos(tilt) - across * Math.sin(tilt));
            int y = centerY + (int) Math.round(along * Math.sin(tilt) + across * Math.cos(tilt));
            double strength = 0.45 + 0.5 * Backdrop.breathe(millis, period, i * 0.17);
            canvas.fill(x, y, x + 1, y + 1, color(i % 4 == 0 ? 0x7FB4FF : 0xD9C6FF, strength));
        }
    }

    /** Dots around the fire, filled clockwise from the top. */
    private static void drawFocusRing(Canvas canvas, int centerX, int centerY, double focus) {
        // The least Focus lights a dot, as it does on the HUD bar.
        int filled = focus > 0.0 ? Math.max(1, (int) (focus * RING_DOTS)) : 0;
        for (int i = 0; i < RING_DOTS; i++) {
            double angle = (i / (double) RING_DOTS - 0.25) * 2.0 * Math.PI;
            int x = centerX + (int) Math.round(Math.cos(angle) * (REACH - 2));
            int y = centerY + (int) Math.round(Math.sin(angle) * (REACH - 2));
            int size = i < filled ? 2 : 1;
            int rgb = i >= filled ? RING_EMPTY : filled == RING_DOTS ? FOCUS_FULL : FOCUS;
            canvas.fill(x, y, x + size, y + size, color(rgb, 1.0));
        }
    }

    private static int color(int rgb, double strength) {
        return (int) Math.round(strength * 255.0) << 24 | rgb;
    }

    private EnergyCore() {
    }
}
