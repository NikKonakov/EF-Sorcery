package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;

/**
 * The Focus as a ring round an eye. It fills clockwise from the top, and shows the same things
 * as the straight bar of the other gates: which blows are ready, what the next one takes, and on
 * its outer edge a golden line along that piece while the Focus is activated.
 * <p>
 * Everything is worked out pixel by pixel into an array and then drawn as short rows, so no
 * edge is ever blurred and a unit test can look at every pixel.
 */
final class FocusRing {
    private FocusRing() {}

    /** The window is 38 x 38; the ring lies inside it. */
    static final int SIZE = 38;

    private static final float CENTER = SIZE / 2.0F;
    /** The band of the Focus lies between these two distances from the center. */
    private static final float INNER = 10.2F;
    private static final float OUTER = 14.6F;
    /** The golden line outside it. */
    private static final float GOLD_FROM = 15.6F;
    private static final float GOLD_TO = 17.35F;
    /** Turns per second of the glint on a full ring, and its half length as a share of the ring. */
    private static final float GLINT_SPEED = 0.45F;
    private static final float GLINT_HALF = 0.035F;

    private static final float FULL_TURN = (float) (2.0 * Math.PI);

    /** Paints the ring with the window's top left corner at (x, y). The dark track under it is part of the picture. */
    static void draw(Canvas canvas, int x, int y, EnergyStatus status) {
        int[] pixels = pixels(status);
        for (int row = 0; row < SIZE; row++) {
            int start = 0;
            while (start < SIZE) {
                int color = pixels[row * SIZE + start];
                int end = start + 1;
                while (end < SIZE && pixels[row * SIZE + end] == color) {
                    end++;
                }
                if (color != 0) {
                    canvas.fill(x + start, y + row, x + end, y + row + 1, color);
                }
                start = end;
            }
        }
    }

    /** The color of every pixel of the window, row by row; 0 where the ring paints nothing. */
    static int[] pixels(EnergyStatus status) {
        int[] pixels = new int[SIZE * SIZE];
        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                float dx = column + 0.5F - CENTER;
                float dy = row + 0.5F - CENTER;
                float distance = (float) Math.sqrt(dx * dx + dy * dy);
                if (distance <= INNER || distance > GOLD_TO) {
                    continue;
                }
                // 0 at the top, growing clockwise to 1.
                float turn = (float) (Math.atan2(dx, -dy) / FULL_TURN);
                turn = turn < 0.0F ? turn + 1.0F : turn;
                int mark = distance <= OUTER + 0.8F ? markColor(status.blows(), dx, dy, distance) : 0;
                if (mark != 0) {
                    pixels[row * SIZE + column] = mark;
                } else if (distance <= OUTER) {
                    pixels[row * SIZE + column] = bandColor(status, column, row, turn, distance);
                } else if (distance > GOLD_FROM && covers(status.golden(), turn)) {
                    pixels[row * SIZE + column] = GateArt.GOLD;
                }
            }
        }
        return pixels;
    }

    /** The band itself: how full it is, the piece a blow has just taken, and nothing where it is empty. */
    private static int bandColor(EnergyStatus status, int column, int row, float turn, float distance) {
        boolean filled = status.isFull() || turn < status.focus();
        if (!filled) {
            EnergyMotion.Now motion = status.motion();
            if (turn >= motion.spentUpTo()) {
                return !covers(status.missing(), turn) ? 0 : distance > OUTER - 1.0F || distance < INNER + 1.0F ? GateArt.PAPER : GateArt.GREY;
            }
            return motion.flash() && !status.calm() ? GateArt.WHITE : GateBars.spentColor(motion.fading(), status.calm());
        }
        if (!status.isFull() && turn > status.focus() - 1.15F / (FULL_TURN * distance)) {
            // The edge of the fill, about a pixel wide.
            return GateBars.edgeColor(status);
        }
        int color = fillColor(status.blows(), column, row, turn, distance);
        if (status.isFull() && !status.calm()
                && Math.abs(part(turn - status.seconds() * GLINT_SPEED) - 0.5F) < GLINT_HALF) {
            // Lighter, not white: white is the piece a blow has just taken.
            return GateBars.mix(color, GateArt.WHITE, 0.5F);
        }
        return color;
    }

    /** The color of the filled band by what its part is good for. */
    private static int fillColor(FocusBlows blows, int column, int row, float turn, float distance) {
        int part = Math.min(blows.parts() - 1, (int) (turn * blows.parts()));
        boolean rim = distance > 13.6F;
        if (part >= blows.ready()) {
            return rim ? 0xFF2F7BEA : (column + row) % 4 < 2 ? 0xFF0C295E : 0xFF1E55AE;
        }
        if (part == blows.ready() - 1) {
            return rim ? GateArt.ICE : distance > 12.2F ? 0xFF51DBF8 : distance > 11.2F ? 0xFF2FD0F5 : 0xFF1089B4;
        }
        return rim ? GateArt.FOCUS_LIGHT : distance > 11.2F ? GateArt.FOCUS_BLUE : 0xFF205CB8;
    }

    /** The cords across the band, with a dark line on both sides; 0 where there is none. */
    private static int markColor(FocusBlows blows, float dx, float dy, float distance) {
        int color = distance <= OUTER ? beside(0.0F, dx, dy) < 1.5F ? GateArt.CORD_DARK : 0 : 0;
        if (blows.parts() > 1 && beside(0.0F, dx, dy) < 0.71F) {
            return GateArt.CORD_LIGHT;
        }
        for (float mark : blows.marks()) {
            float beside = beside(mark, dx, dy);
            if (beside < 0.71F) {
                return GateArt.CORD_LIGHT;
            }
            if (beside < 1.5F && distance <= OUTER && blows.parts() > 1) {
                color = GateArt.CORD_DARK;
            }
        }
        return color;
    }

    /** How far a pixel lies beside the line from the center outwards at a turn of 0 to 1. */
    private static float beside(float turn, float dx, float dy) {
        float sine = (float) Math.sin(turn * FULL_TURN);
        float cosine = (float) Math.cos(turn * FULL_TURN);
        // On the other side of the center there is no line.
        return dx * sine - dy * cosine > 0.0F ? Math.abs(dx * cosine + dy * sine) : Float.MAX_VALUE;
    }

    private static boolean covers(FocusBlows.Share share, float turn) {
        return share != null && turn >= share.from() && turn < share.to();
    }

    private static float part(float value) {
        return value - (float) Math.floor(value);
    }
}
