package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import java.util.function.IntUnaryOperator;

/**
 * The damage that the energy adds, cut into the metal of a frame (the author's pick of Dec 26: no box, the number is a
 * part of the frame). It is always there, and how it is cut says whether the next blow brings it:
 * <ul>
 *   <li>pale in the metal: the Focus is not enough;</li>
 *   <li>cut deep and black with a light lower edge: enough;</li>
 *   <li>full of light: the Focus is activated, the next blow brings it.</li>
 * </ul>
 * In gold the whole plate is sunk and dark inside a golden edge, because black on yellow is hard to read and a small
 * field round the number would be a box in a box (the author wants no boxes). After a punch a line under the
 * number burns down until the second impact lands.
 * <p>
 * The plate is a plain one ({@link #plate}) or one that the look paints itself with {@link #metal}.
 */
final class MetalNumber {
    private MetalNumber() {}

    /** The digits, 0 to 9 and the point. Drawn for this mod: thick uprights, thin bows. */
    private static final String[][] DIGITS = {
        {".####.", "##..##", "##...#", "##...#", "##...#", "##...#", "##..##", ".####."},
        {"..##", "####", "..##", "..##", "..##", "..##", "..##", ".###"},
        {".####.", "##..##", "....##", "...##.", "..##..", ".##...", "##...#", "######"},
        {"#####.", "....##", "...##.", "..###.", "....##", "....##", "#...##", ".####."},
        {"...##.", "..###.", ".#.##.", "#..##.", "######", "...##.", "...##.", "...#.."},
        {"######", "##....", "##....", "#####.", "....##", "....##", "#...##", ".####."},
        {"..###.", ".##...", "##....", "#####.", "##..##", "##..##", "##..##", ".####."},
        {"######", "#...##", "....##", "...##.", "..##..", "..##..", ".##...", ".##..."},
        {".####.", "##..##", "##..##", ".####.", "##..##", "##..##", "##..##", ".####."},
        {".####.", "##..##", "##..##", "##..##", ".#####", "....##", "...##.", ".###.."},
        {"..", "..", "..", "..", "..", "..", "##", "##"}};
    static final int HEIGHT = 8;
    /** The lit field reaches this far beyond the number, to every side. */
    static final int FIELD = 2;
    /** The rows of a digit that catch the light from above. */
    private static final int BRIGHT_ROWS = 3;

    /** Tunes how long the number takes to fill with light, in seconds. */
    private static final float LIGHTS_UP_SECONDS = 0.12F;

    private static final int CUT = 0xFF0A0613;
    private static final int CUT_EDGE = 0xFFE6DCFA;
    private static final int SHALLOW = 0xFFC3B5E0;
    private static final int SHALLOW_SHADOW = 0xFF2B1F45;
    private static final int GOLD_SHALLOW = 0xFFB8924A;
    private static final int GOLD_FIELD = 0xFF2A1604;
    private static final int GOLD_FIELD_SHADOW = 0xFF140A02;
    private static final int LIT_FIELD = 0xFF0B2A66;
    private static final int LIT_FIELD_SHADOW = 0xFF07122C;
    private static final int LIT_AROUND = 0xFF1E6FD6;

    static int width(String number) {
        int width = -1;
        for (int i = 0; i < number.length(); i++) {
            width += digit(number.charAt(i))[0].length() + 1;
        }
        return width;
    }

    /** Half the width of a plate that is made for its number, at least wide enough for a small one. */
    static int plateHalf(String number) {
        return Math.max(9, width(number) / 2 + 5) + 1;
    }

    /**
     * The color of a plate that carries the number.
     *
     * @param row    counted from the plate's upper edge
     * @param inside at least two pixels from its left and right edge
     */
    static int metal(EnergyStatus status, int row, int height, boolean inside) {
        Growth.Rung step = status.growth().style();
        if (!isGold(step, status) || !inside || row == 0 || row >= height - 2) {
            return GateFrame.plate(step, row, height, status.calm());
        }
        int ground = status.isArmed() ? row == 1 ? LIT_FIELD_SHADOW : LIT_FIELD : row == 1 ? GOLD_FIELD_SHADOW : GOLD_FIELD;
        return PixelGrid.mix(ground, GateArt.WHITE, step.light(status.calm()));
    }

    private static boolean isGold(Growth.Rung step, EnergyStatus status) {
        return step.shown(status.calm()) == GateFrame.GOLD_STEP;
    }

    /** A plain plate of the metal of the style's step, its corners cut, with the number in the middle of its height. */
    static void plate(Canvas canvas, int left, int top, int right, int bottom, int middle, EnergyStatus status) {
        int height = bottom - top;
        for (int row = 0; row < height; row++) {
            int in = row == 0 || row == height - 1 ? 1 : 0;
            canvas.fill(left + in - 1, top + row, right - in + 1, top + row + 1, GateArt.IRON_DARK);
            canvas.fill(left + in, top + row, right - in, top + row + 1, metal(status, row, height, false));
            canvas.fill(left + 2, top + row, right - 2, top + row + 1, metal(status, row, height, true));
        }
        draw(canvas, middle, top + (height - HEIGHT) / 2, status);
    }

    /**
     * On a plate in the colors of {@link #metal}.
     *
     * @param middle the column under the number's middle
     * @param top    its first row
     */
    static void draw(Canvas canvas, int middle, int top, EnergyStatus status) {
        boolean gold = isGold(status.growth().style(), status);
        String number = status.blows().damageText();
        int left = middle - width(number) / 2;
        int fieldLeft = left - FIELD;
        int fieldRight = left + width(number) + FIELD;
        // It fills with light from the left; a player who wants no flashes gets it at once.
        float lit = !status.isArmed() ? 0.0F : status.calm() ? 1.0F : Math.min(1.0F, 0.4F + 0.6F * status.press().armed() / LIGHTS_UP_SECONDS);
        int litTo = fieldLeft + Math.round(lit * (fieldRight - fieldLeft));
        if (litTo < fieldRight) {
            dark(clip(canvas, litTo, fieldRight), number, left, top, gold,
                status.isReady() || status.press().flying() > 0.0F);
        }
        if (litTo > fieldLeft) {
            Canvas light = clip(canvas, fieldLeft, litTo);
            if (!gold) {
                litField(light, number, left, top);
            }
            for (int[] aside : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
                digits(light, number, left + aside[0], top + aside[1], row -> LIT_AROUND);
            }
            digits(light, number, left, top, row -> row < BRIGHT_ROWS ? GateArt.WHITE : GateArt.ICE);
        } else if (status.press().flying() > 0.0F) {
            int under = top + HEIGHT + FIELD - 1;
            canvas.fill(fieldLeft, under, fieldLeft + Math.max(1, Math.round((fieldRight - fieldLeft) * status.press().flying())), under + 1, GateArt.ICE);
        }
    }

    /** The digits by themselves, on whatever is there, with a dark edge of one pixel. @param middle the column under their middle */
    static void over(Canvas canvas, String number, int middle, int top, int ink) {
        int left = middle - width(number) / 2;
        for (int down = -1; down <= 1; down++) {
            for (int across = -1; across <= 1; across++) {
                digits(canvas, number, left + across, top + down, row -> GateArt.DARK);
            }
        }
        digits(canvas, number, left, top, row -> ink);
    }

    private static void dark(Canvas canvas, String number, int left, int top, boolean gold, boolean enough) {
        if (gold) {
            digits(canvas, number, left, top, row -> !enough ? GOLD_SHALLOW : row < BRIGHT_ROWS ? GateArt.GOLD_LIGHT : GateArt.GOLD);
        } else {
            digits(canvas, number, left, top + 1, row -> enough ? CUT_EDGE : SHALLOW_SHADOW);
            digits(canvas, number, left, top, row -> enough ? CUT : SHALLOW);
        }
    }

    /** Sunk into the metal: its corners are missing, and its upper edge lies in shadow. */
    private static void litField(Canvas canvas, String number, int left, int top) {
        int right = left + width(number);
        canvas.fill(left - FIELD + 1, top - FIELD, right + FIELD - 1, top - FIELD + 1, LIT_FIELD_SHADOW);
        canvas.fill(left - FIELD, top - FIELD + 1, right + FIELD, top + HEIGHT + FIELD - 1, LIT_FIELD);
        canvas.fill(left - FIELD + 1, top + HEIGHT + FIELD - 1, right + FIELD - 1, top + HEIGHT + FIELD, LIT_FIELD);
    }

    /** @param ink the color of each row */
    private static void digits(Canvas canvas, String number, int left, int top, IntUnaryOperator ink) {
        int x = left;
        for (int i = 0; i < number.length(); i++) {
            String[] rows = digit(number.charAt(i));
            for (int row = 0; row < HEIGHT; row++) {
                int start = rows[row].indexOf('#');
                while (start >= 0) {
                    int end = start;
                    while (end < rows[row].length() && rows[row].charAt(end) == '#') {
                        end++;
                    }
                    canvas.fill(x + start, top + row, x + end, top + row + 1, ink.applyAsInt(row));
                    start = rows[row].indexOf('#', end);
                }
            }
            x += rows[0].length() + 1;
        }
    }

    private static String[] digit(char letter) {
        return DIGITS[letter == '.' ? 10 : letter - '0'];
    }

    /** Only the columns from {@code from} up to {@code to} are painted. */
    private static Canvas clip(Canvas canvas, int from, int to) {
        return (left, top, right, bottom, color) -> {
            if (Math.max(left, from) < Math.min(right, to)) {
                canvas.fill(Math.max(left, from), top, Math.min(right, to), bottom, color);
            }
        };
    }
}
