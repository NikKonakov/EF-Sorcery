package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;

/**
 * The mark on the step that calls the player to choose a style: a palm burned into its tile, still
 * glowing, and circles of cursed energy that spread from it (the author's picture of Dec 25). No
 * Minecraft classes and no state, like the backdrops.
 */
final class BrandMark {

    /** How far the circles spread before they are gone, in GUI pixels. */
    static final int REACH = 42;
    private static final int FROM = 12;
    private static final int CIRCLES = 3;
    private static final int SPREAD_MILLIS = 4_200;
    /** Each circle is three pixels thick and fades inwards: how strong each of its rings is. */
    private static final double[] RINGS = {1.25, 1.05, 0.55};
    private static final int SPARKS = 14;
    private static final int SPARK_MILLIS = 2_600;
    /** The angle between two sparks. With this one they never line up. */
    private static final double GOLDEN_ANGLE = 2.399963;

    private static final String[] PALM = {
            "......##.......",
            "...##.##.##....",
            "...##.##.##....",
            "...##.##.##.##.",
            "...##.##.##.##.",
            "...##.##.##.##.",
            "...########.##.",
            "...###########.",
            "##.###########.",
            "##.###########.",
            "###.##########.",
            ".###.########..",
            "..####.######..",
            "...##########..",
            "....########...",
            ".....######...."};
    static final int WIDTH = PALM[0].length();
    static final int HEIGHT = PALM.length;

    private static final int CHAR = 0xFF0A0405;
    private static final int EMBERS = 6;

    /** The circles and the sparks between them, for behind the diagram. {@code x, y} is the middle of the tile. */
    static void drawCircles(Canvas canvas, int x, int y, long millis) {
        double shiver = Backdrop.turn(millis, 60_000) * 2.0 * Math.PI * 23.0;
        for (int i = 0; i < CIRCLES; i++) {
            double way = Backdrop.part(Backdrop.turn(millis, SPREAD_MILLIS) + i / (double) CIRCLES);
            double strength = Math.pow(1.0 - way, 1.3) * Math.min(1.0, way * 8.0);
            double radius = FROM + (REACH - 1 - FROM) * way;
            for (int ring = 0; ring < RINGS.length; ring++) {
                int rgb = ring == 0 ? UiAccent.ENERGY.light() : UiAccent.ENERGY.base();
                drawCircle(canvas, x, y, radius - ring, color(rgb, RINGS[ring] * strength), shiver + 2.0 * i);
            }
        }
        for (int i = 0; i < SPARKS; i++) {
            double way = Backdrop.part(Backdrop.turn(millis, SPARK_MILLIS) + i * 0.618034);
            double angle = i * GOLDEN_ANGLE + 0.3 * Math.sin(way * 5.0);
            double out = FROM + (REACH - 6 - FROM) * way;
            dot(canvas, x + (int) Math.round(Math.cos(angle) * out), y + (int) Math.round(Math.sin(angle) * out),
                    color(UiAccent.ENERGY.shine(), 0.9 * Math.sin(way * Math.PI)));
        }
    }

    /** Not a drawn circle but energy: its line shivers by up to a pixel. */
    private static void drawCircle(Canvas canvas, int x, int y, double radius, int color, double shiver) {
        int steps = (int) (radius * 7.0);
        int lastX = Integer.MIN_VALUE;
        int lastY = Integer.MIN_VALUE;
        for (int i = 0; i < steps; i++) {
            double angle = i * 2.0 * Math.PI / steps;
            double out = radius + 0.7 * Math.sin(angle * 9.0 + shiver) * radius / REACH;
            int dotX = x + (int) Math.round(Math.cos(angle) * out);
            int dotY = y + (int) Math.round(Math.sin(angle) * out);
            if (dotX != lastX || dotY != lastY) {
                dot(canvas, dotX, dotY, color);
            }
            lastX = dotX;
            lastY = dotY;
        }
    }

    /**
     * The palm, over the tile and in place of its sign.
     *
     * @param lit true under the mouse: it glows hotter
     */
    static void drawPalm(Canvas canvas, int x, int y, boolean lit, long millis) {
        int left = x - WIDTH / 2;
        int top = y - HEIGHT / 2;
        // Charred ground around every line of the palm. It also covers the tile's own sign.
        forEachDot((column, row) -> canvas.fill(left + column - 1, top + row - 1, left + column + 2, top + row + 2, CHAR));
        double time = Backdrop.turn(millis, 60_000) * 2.0 * Math.PI;
        double warmth = (lit ? 0.80 : 0.62) + 0.2 * Backdrop.breathe(millis, 2_600, 0.0);
        forEachDot((column, row) -> {
            double flicker = 0.16 * Math.sin(column * 0.9 + time * 37.0) + 0.16 * Math.sin(row * 1.1 - time * 29.0 + column * 0.4);
            dot(canvas, left + column, top + row, ember(warmth + flicker));
        });
        for (int i = 0; i < EMBERS; i++) {
            double way = Backdrop.part(Backdrop.turn(millis, 1_900 + i * 170) + i * 0.37);
            dot(canvas, left + 1 + i * 2 + (int) Math.round(Math.sin(way * 5.0 + i) * 1.5), top + 2 - (int) (way * 13.0),
                    color(0xFFB04A, 1.0 - way));
        }
    }

    private interface DotUser {
        void use(int column, int row);
    }

    private static void forEachDot(DotUser user) {
        for (int row = 0; row < HEIGHT; row++) {
            for (int column = 0; column < WIDTH; column++) {
                if (PALM[row].charAt(column) == '#') {
                    user.use(column, row);
                }
            }
        }
    }

    private static void dot(Canvas canvas, int x, int y, int color) {
        canvas.fill(x, y, x + 1, y + 1, color);
    }

    private static int ember(double heat) {
        return heat > 0.95 ? 0xFFFFF0B0 : heat > 0.78 ? 0xFFFFC04A : heat > 0.58 ? 0xFFFF8A2A : heat > 0.4 ? 0xFFE0481E : 0xFF9A2416;
    }

    private static int color(int rgb, double strength) {
        return (int) Math.round(Math.clamp(strength, 0.0, 1.0) * 255.0) << 24 | rgb;
    }

    private BrandMark() {
    }
}
