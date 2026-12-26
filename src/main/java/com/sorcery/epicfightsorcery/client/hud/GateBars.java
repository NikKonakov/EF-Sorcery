package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;

/**
 * The moving parts of the gates that are painted with rectangles: what lies over the fill of a
 * bar, the flames and the drops of charging. {@link GateLooks} puts them together with the
 * pictures. Nothing here needs the game, so a unit test can paint into an array.
 */
final class GateBars {
    private GateBars() {}

    /** The tallest a flame gets above the energy bar. */
    static final int TALLEST_FLAME = 6;
    /** A flame stands every four pixels. */
    private static final int FLAME_STEP = 4;
    private static final int DROPS = 4;
    /** Pixels per second of the glint on a full bar, and half its width. */
    private static final float GLINT_SPEED = 46.0F;
    private static final int GLINT_HALF = 3;

    /**
     * What lies over the fill of a Focus bar: its edge, the glint of a full one, the piece a blow
     * has just taken, the piece a refused press is short of, the cords where a blow fires, and under an
     * activated Focus the golden line for the next blow. The line takes the three rows below the bar, the
     * cords one row above and below it.
     */
    static void overFocus(Canvas canvas, int x, int y, int width, int height, EnergyStatus status) {
        int filled = CeHudLayout.filledPixels(status.focus(), width);
        EnergyMotion.Now motion = status.motion();
        if (status.isFull()) {
            if (!status.calm()) {
                glint(canvas, x, y, width, height, status.seconds());
            }
        } else if (filled > 0) {
            canvas.fill(x + filled - 1, y, x + filled, y + height, edgeColor(status));
        }
        int spent = CeHudLayout.filledPixels(motion.spentUpTo(), width);
        if (spent > filled) {
            canvas.fill(x + filled, y, x + spent, y + height,
                motion.flash() && !status.calm() ? GateArt.WHITE : spentColor(motion.fading(), status.calm()));
        }
        FocusBlows.Share missing = status.missing();
        if (missing != null) {
            int from = x + Math.max(filled, spent);
            int to = x + Math.round(missing.to() * width);
            if (to > from) {
                canvas.fill(from, y, to, y + height, GateArt.PAPER);
                canvas.fill(from, y + 1, to, y + height - 1, GateArt.GREY);
            }
        }
        FocusBlows blows = status.blows();
        for (int mark : markColumns(blows, width)) {
            if (blows.parts() > 1) {
                canvas.fill(x + mark - 1, y - 1, x + mark + 2, y + height + 1, GateArt.CORD_DARK);
            }
            for (int row = -1; row <= height; row++) {
                canvas.fill(x + mark, y + row, x + mark + 1, y + row + 1,
                    Math.floorMod(row, 4) == 2 ? GateArt.CORD_MIDDLE : GateArt.CORD_LIGHT);
            }
        }
        FocusBlows.Share gold = status.golden();
        if (gold != null) {
            int from = x + Math.round(gold.from() * width) + (gold.from() > 0.0F ? 1 : 0);
            // An undivided Focus ends where its fill ends; a part ends beside its cord.
            int to = x + (blows.parts() == 1 ? filled : Math.round(gold.to() * width) - (gold.to() < 1.0F ? 1 : 0));
            if (to > from) {
                canvas.fill(from, y + height + 1, to, y + height + 2, GateArt.GOLD);
                canvas.fill(from, y + height + 2, to, y + height + 3, GateArt.GOLD_DARK);
                canvas.fill(from, y + height, from + 1, y + height + 3, GateArt.GOLD_LIGHT);
                canvas.fill(to - 1, y + height, to, y + height + 3, GateArt.GOLD_LIGHT);
            }
        }
    }

    /** The last pixel of the fill: white while charging, light where a blow is ready, else only blue so that it is no mark. */
    static int edgeColor(EnergyStatus status) {
        return status.motion().charging() ? GateArt.WHITE : status.isReady() ? GateArt.FOCUS_LIGHT : GateArt.FOCUS_BLUE;
    }

    /** The columns of the cords, from the bar's left edge. None where the parts would be too narrow to see. */
    static int[] markColumns(FocusBlows blows, int width) {
        if (blows.parts() > 1) {
            return CeHudLayout.focusPartMarks(blows.parts(), width);
        }
        float[] marks = blows.marks();
        return marks.length == 0 ? new int[0] : new int[] {Math.round(marks[0] * width)};
    }

    /** A slanting light that crosses a full bar about every two seconds. */
    private static void glint(Canvas canvas, int x, int y, int width, int height, float seconds) {
        int way = (int) (seconds * GLINT_SPEED % (width + 50)) - 2 * GLINT_HALF;
        for (int row = 0; row < height; row++) {
            int middle = way - Math.round(row * 0.6F);
            for (int half = GLINT_HALF; half > 0; half--) {
                int from = Math.max(0, middle - half);
                int to = Math.min(width, middle + half);
                if (to > from) {
                    // Three thin layers on each other: brightest in the middle.
                    canvas.fill(x + from, y + row, x + to, y + row + 1, 0x48FFFFFF);
                }
            }
        }
    }

    /** The color of the piece a blow took while it melts: from ice to blue, thinner and thinner. */
    static int spentColor(float fading, boolean calm) {
        if (calm) {
            return (int) (150 * (1.0F - fading)) << 24 | GateArt.FOCUS_BLUE & 0xFFFFFF;
        }
        int alpha = (int) (255 * (1.0F - fading * 0.6F));
        return alpha << 24 | mix(GateArt.ICE, GateArt.FOCUS_BLUE, fading) & 0xFFFFFF;
    }

    static int mix(int from, int to, float share) {
        int color = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = from >> shift & 0xFF;
            int b = to >> shift & 0xFF;
            color |= Math.round(a + (b - a) * share) << shift;
        }
        return 0xFF000000 | color;
    }

    // =====================================================================
    // Flames and drops
    // =====================================================================

    /** The flames on an energy bar, standing on the row above {@code y}, only as far as it is filled. */
    static void flames(Canvas canvas, int x, int y, int filled, float seconds, boolean charging) {
        int[] heights = flameHeights(filled, seconds, charging);
        for (int column = 0; column < filled; column++) {
            int height = heights[column];
            int inner = Math.round(height * 0.35F);
            int middle = Math.round(height * 0.75F);
            row(canvas, x + column, y - middle, y - height, 0xD2000000 | GateArt.ENERGY_DEEP & 0xFFFFFF);
            row(canvas, x + column, y - inner, y - middle, GateArt.ENERGY_BASE);
            row(canvas, x + column, y, y - inner, GateArt.ENERGY_LIGHT);
        }
    }

    private static void row(Canvas canvas, int x, int bottom, int top, int color) {
        if (top < bottom) {
            canvas.fill(x, top, x + 1, bottom, color);
        }
    }

    /**
     * How high the fire stands over each filled column. It is highest at the end of the fill, so
     * the eye finds the level there.
     */
    static int[] flameHeights(int filled, float seconds, boolean charging) {
        int[] heights = new int[Math.max(0, filled)];
        for (int flame = -1; flame <= filled / FLAME_STEP + 1; flame++) {
            float middle = flame * FLAME_STEP + 1 + 1.2F * (float) Math.sin(flame * 2.1F + seconds * 3.0F);
            float toEnd = (filled - 3 - middle) / 6.0F;
            float room = 1.2F + (float) Math.exp(-toEnd * toEnd) * (TALLEST_FLAME - 1.2F);
            // Never above the tallest, or a high flame would be cut flat.
            float top = Math.min(TALLEST_FLAME, (noise(flame * 1.7F, seconds * 2.6F) * 1.3F + 0.15F) * (charging ? 1.3F : 1.0F) * room);
            for (int column = Math.max(0, (int) middle - 5); column < Math.min(filled, (int) middle + 6); column++) {
                float height = Math.min(top - Math.abs(column - middle) * 1.7F,
                    Math.min((column + 1) * 1.5F, (filled - column) * 1.5F));
                heights[column] = Math.max(heights[column], Math.round(height));
            }
        }
        return heights;
    }

    /** Smooth random numbers from 0 to 1 over a plane: neighbours are alike. */
    private static float noise(float x, float y) {
        int column = (int) Math.floor(x);
        int row = (int) Math.floor(y);
        float alongX = smooth(x - column);
        float alongY = smooth(y - row);
        float upper = grain(column, row) + (grain(column + 1, row) - grain(column, row)) * alongX;
        float lower = grain(column, row + 1) + (grain(column + 1, row + 1) - grain(column, row + 1)) * alongX;
        return upper + (lower - upper) * alongY;
    }

    private static float smooth(float t) {
        return t * t * (3.0F - 2.0F * t);
    }

    private static float grain(int column, int row) {
        int mixed = column * 374761393 + row * 668265263;
        mixed = (mixed ^ mixed >>> 13) * 1274126177;
        return ((mixed ^ mixed >>> 16) & 0xFFFF) / 65535.0F;
    }

    /** While charging, cursed energy drips from the end of the energy bar down to the Focus. */
    static void drops(Canvas canvas, int x, int y, int filled, int height, float seconds) {
        for (int drop = 0; drop < DROPS; drop++) {
            float way = (seconds * 1.6F + drop * 0.27F) % 1.0F;
            int left = x + filled - 2 - drop * 3;
            if (left < x) {
                return;
            }
            int top = y + height - 3 + (int) (way * 8.0F);
            int color = way > 0.5F ? GateArt.ENERGY_BRIGHT : GateArt.ENERGY_LIGHT;
            canvas.fill(left, top, left + 1, top + (way < 0.6F ? 3 : 2), (int) (255 * (1.0F - way * 0.6F)) << 24 | color & 0xFFFFFF);
        }
    }
}
