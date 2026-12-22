package com.sorcery.epicfightsorcery.client.book;

/**
 * How the ghost of a tab moves: it floats up and down, fades in and out slowly, and every few
 * seconds it tears into bands that slip sideways for a moment. No Minecraft classes.
 * <p>
 * A tear moves bands and gives them two coloured edges ({@link GhostTab}).
 * Apart from these edges the brightness changes slowly at all times, so the ghost does not flash.
 */
final class GlitchMotion {

    /** The picture is cut into this many bands. */
    static final int BANDS = 8;

    /** The time from one tear to the next, and how long a tear lasts. */
    private static final int TEAR_EVERY = 2700;
    private static final int TEAR_LASTS = 520;
    /** A band stays where it slipped to for this long, so the eye can follow. */
    private static final int HOLD = 104;

    /** How far above its place the ghost floats, in GUI pixels: from -2 to 2. */
    static int lift(long millis) {
        return (int) Math.round(Math.sin(turn(millis, 3400) * 2.0 * Math.PI) * 2.0);
    }

    /** From 0.30 to 0.62. */
    static double strength(long millis) {
        return 0.46 + 0.16 * Math.sin(turn(millis, 4300) * 2.0 * Math.PI);
    }

    static boolean tearing(long millis) {
        return Math.floorMod(millis, (long) TEAR_EVERY) < TEAR_LASTS;
    }

    /** How far a band has slipped to the side, in GUI pixels: from -4 to 4, and 0 while nothing tears. */
    static int slip(int band, long millis) {
        if (!tearing(millis)) {
            return 0;
        }
        // Looks random, but the same moment always gives the same picture.
        long moment = Math.floorDiv(millis, (long) HOLD);
        long mixed = (moment * 31L + band) * 0x9E3779B97F4A7C15L;
        int number = (int) Math.floorMod(mixed >>> 40, 9L) - 4;
        return Math.floorMod(mixed >>> 20, 3L) == 0 ? 0 : number; // some bands stay
    }

    private static double turn(long millis, int period) {
        return Math.floorMod(millis, (long) period) / (double) period;
    }

    private GlitchMotion() {
    }
}
