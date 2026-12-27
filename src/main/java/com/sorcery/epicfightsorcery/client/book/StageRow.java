package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;

/**
 * The stages of cursed energy in a row: where they stand and the chains on them. No Minecraft classes.
 * <p>
 * The open stages stand side by side, each in a fine chain that burns. From the last of them a chain of iron begins to reach for the next one and does
 * not get there. The closed stages are far apart and drift, each for itself (the author's picture, Dec 27).
 */
final class StageRow {

    static final int STAGES = 5;
    /** From the middle of one open stage to the next, and the middles of the first and of the last stage, from the page's corner. */
    private static final int NEAR = 34;
    private static final int FIRST = 76;
    private static final int LAST = 279;
    /** Every open stage stands here, from the page's top. */
    static final int Y = 50;

    /** How far over or under the row a closed stage drifts, and how much it moves there. */
    private static final int[] DRIFTS_AT = {0, 3, 4, -4, 3};
    private static final double DRIFT = 2.2;
    private static final int PERIOD = 3000;

    /** A small ring as it lies and as it stands: {@code h} is its light side, {@code m} the other one. */
    private static final String[] LYING = {".hhh.", "h...m", "h...m", ".mmm."};
    private static final String[] STANDING = {".hh.", "h..m", "h..m", "h..m", ".mm."};
    /** The rings round an open stage, from its middle, one after the other. Those at the sides stand. */
    private static final int[][] RINGS = {
        {0, -17}, {7, -13}, {14, -7}, {14, 0}, {14, 7}, {7, 13}, {0, 17}, {-7, 13}, {-14, 7}, {-14, 0}, {-14, -7}, {-7, -13}};
    private static final int SIDE = 14;
    private static final int TOP = 17;
    /** Of the way from one ring to the next so much is the link between them, which is seen from its edge. */
    private static final double LINK_FROM = 0.28;
    private static final double LINK_TO = 0.72;

    /** The reaching chain: where it begins, from the middle of the last open stage, and how each of its links hangs and sways. */
    private static final int REACHES_FROM = 19;
    private static final double LINK = 3.5;
    private static final double[] HANGS = {0.0, 0.4, 0.6, 0.4, -0.2, -1.0};
    private static final double[] SWAYS = {0.0, 0.2, 0.4, 0.7, 1.1, 1.5};

    private static final int HOT_LIGHT = 0xFFF6ECFF;
    private static final int HOT = 0xFFC092FF;
    private static final int COLD_LIGHT = 0xFFD5CBEB;
    private static final int COLD = 0xFF9C8CC6;
    /** Behind the holes of the rings on a stage. */
    private static final int HOLE = 0xFF180A38;
    /** The flames on the chain from the foot up, and the light round it. */
    private static final int[] FLAME = {HOT, 0xFF8648F0, 0xFF4C20A8};
    private static final int GLOW = 0x0B8A4CFF;

    private StageRow() {}

    /** The middle of a stage, from the page's left edge. @param open how many stages are open */
    static int x(int stage, int open) {
        int lastOpen = Math.max(open, 1) - 1;
        if (stage <= lastOpen) {
            return FIRST + NEAR * stage;
        }
        int from = FIRST + NEAR * lastOpen;
        return from + Math.round((float) (LAST - from) * (stage - lastOpen) / (STAGES - 1 - lastOpen));
    }

    /** The middle of a stage, from the page's top. */
    static int y(int stage, int open, long millis) {
        if (stage < open) {
            return Y;
        }
        double turn = angle(millis) + stage * 1.7;
        return Y + DRIFTS_AT[stage] + (int) Math.round(DRIFT * Math.sin(turn));
    }

    private static double angle(long millis) {
        return Backdrop.turn(millis, PERIOD) * 2.0 * Math.PI;
    }

    /** The light behind the open stages. Drawn before their panes. */
    static void drawGlow(Canvas canvas, int left, int top, int open) {
        for (int stage = 0; stage < open; stage++) {
            for (int[] ring : RINGS) {
                int x = left + x(stage, open) + ring[0];
                int y = top + Y + ring[1];
                for (int wide = 6; wide >= 2; wide -= 2) {
                    canvas.fill(x - wide, y - wide + 1, x + wide + 1, y + wide, GLOW);
                    canvas.fill(x - wide + 1, y - wide, x + wide, y + wide + 1, GLOW);
                }
            }
        }
    }

    /** Every chain. Drawn over the panes. */
    static void drawChains(Canvas canvas, int left, int top, int open, long millis) {
        double time = angle(millis);
        for (int stage = 0; stage < open; stage++) {
            drawWrapped(canvas, left + x(stage, open), top + Y, time);
        }
        if (open > 0 && open < STAGES) {
            for (int link = 0; link < HANGS.length; link++) {
                int x = (int) (left + x(open - 1, open) + REACHES_FROM + link * LINK);
                int y = (int) Math.round(top + Y + HANGS[link] + SWAYS[link] * Math.sin(time - 0.5 * link));
                if (link % 2 == 1) {
                    canvas.fill(x - 1, y, x + 2, y + 1, COLD);
                } else {
                    drawRing(canvas, LYING, x, y, COLD_LIGHT, COLD, 0);
                }
            }
        }
    }

    private static void drawWrapped(Canvas canvas, int x, int y, double time) {
        for (int beside = -SIDE; beside <= SIDE; beside++) {
            int column = x + beside;
            int foot = (int) Math.round(y - TOP + Math.abs(beside) * 0.6) - 3;
            int high = (int) (2.4 + 1.1 * (Math.sin(2.0 * time + column * 1.1) + Math.sin(3.0 * time + column * 0.63) + Math.sin(time + column * 2.3)));
            for (int up = 0; up < high; up++) {
                canvas.fill(column, foot - up, column + 1, foot - up + 1, FLAME[Math.min(up, FLAME.length - 1)]);
            }
        }
        for (int i = 0; i < RINGS.length; i++) {
            int[] from = RINGS[i];
            int[] to = RINGS[(i + 1) % RINGS.length];
            int longest = Math.max(Math.abs(to[0] - from[0]), Math.abs(to[1] - from[1]));
            int first = (int) Math.round(longest * LINK_FROM);
            int last = (int) Math.round(longest * LINK_TO);
            for (int step = first; step <= last; step++) {
                int linkX = x + from[0] + Math.round((float) (to[0] - from[0]) * step / longest);
                int linkY = y + from[1] + Math.round((float) (to[1] - from[1]) * step / longest);
                canvas.fill(linkX, linkY, linkX + 1, linkY + 1, HOT);
            }
        }
        for (int[] ring : RINGS) {
            drawRing(canvas, Math.abs(ring[0]) == SIDE ? STANDING : LYING, x + ring[0], y + ring[1], HOT_LIGHT, HOT, HOLE);
        }
    }

    /** @param hole the colour inside, 0 = one sees through */
    private static void drawRing(Canvas canvas, String[] rows, int x, int y, int light, int shade, int hole) {
        int left = x - rows[0].length() / 2;
        int top = y - rows.length / 2;
        if (hole != 0) {
            canvas.fill(left + 1, top + 1, left + rows[0].length() - 1, top + rows.length - 1, hole);
        }
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < rows[row].length(); column++) {
                char sign = rows[row].charAt(column);
                if (sign != '.') {
                    canvas.fill(left + column, top + row, left + column + 1, top + row + 1, sign == 'h' ? light : shade);
                }
            }
        }
    }
}
