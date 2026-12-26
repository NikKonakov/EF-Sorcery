package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;

/**
 * The moving parts of the gates that are painted with rectangles: what lies over the fill of a
 * bar and the drops of charging; the fire of the energy is in {@link EnergyFire}. {@link GateLooks} puts them together with the
 * pictures. Nothing here needs the game, so a unit test can paint into an array.
 */
final class GateBars {
    private GateBars() {}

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
    // Drops
    // =====================================================================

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
