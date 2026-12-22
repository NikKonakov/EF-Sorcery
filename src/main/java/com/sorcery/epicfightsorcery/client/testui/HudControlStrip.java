package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.client.hud.HudSpots;

/**
 * Where the small row of controls of one movable HUD part sits on the move screen, as plain
 * arithmetic, so {@code HudControlStripTest} checks it without a game window.
 * <p>
 * The row holds the part's buttons (smaller, larger, hide or show, and for the test panel short
 * or full) and then the part's name with its size (the author's request of 2026-12-22:
 * everything about a part is done on the F7 screen, next to the part). The row is drawn at the
 * normal size of the game's text whatever size the part has, and it is always wholly on the
 * screen, so a part at 30% in a corner, or a hidden one, can still be brought back.
 * <p>
 * The buttons stand first and the name last, and the caller gives each button the width of its
 * widest text and the name the width of its longest form. So no button moves when a press
 * changes a text: a second press at the same spot hits the same button, never its neighbour.
 * <p>
 * The row stands just above its part. A part at the top of the screen has it on its own top
 * edge instead. The name is also a handle: holding the mouse on it drags the part, which is the
 * only way to grab a part smaller than its row.
 */
public final class HudControlStrip {
    private HudControlStrip() {}

    /** Tunes the height of the row: one line of text and a pixel of air above and below. */
    public static final int HEIGHT = 12;
    /** Tunes the free space left and right of the name, and of the text inside a button. */
    public static final int PADDING = 3;
    /** Tunes the free space between two buttons, and before the first one. */
    public static final int GAP = 2;

    /**
     * The row of one part, in GUI pixels.
     *
     * @param x            the left edge of the row
     * @param y            the top edge of the row
     * @param width        the whole width: buttons and name
     * @param buttonX      the left edge of each button, in the order the buttons were given
     * @param buttonWidth  the width of each button
     * @param nameX        where the name's text starts
     */
    public record Strip(int x, int y, int width, int[] buttonX, int[] buttonWidth, int nameX) {

        /** True when the point is on the row, name or button. */
        public boolean contains(double pointX, double pointY) {
            return HudSpots.contains(x, y, width, HEIGHT, pointX, pointY);
        }

        /** Which button the point is on, counted from 0, or -1 for the name or for a point off the row. */
        public int buttonAt(double pointX, double pointY) {
            if (!contains(pointX, pointY)) {
                return -1;
            }
            for (int i = 0; i < buttonX.length; i++) {
                if (pointX >= buttonX[i] && pointX < buttonX[i] + buttonWidth[i]) {
                    return i;
                }
            }
            return -1;
        }
    }

    /**
     * Places the row of a part.
     *
     * @param partX            the left edge of the part
     * @param partY            the top edge of the part
     * @param nameWidth        the width to keep for the name: that of its longest form
     * @param buttonTextWidths the width to keep for each button's text: that of its widest text
     */
    public static Strip place(int partX, int partY, int screenWidth, int screenHeight, int nameWidth, int[] buttonTextWidths) {
        int[] widths = new int[buttonTextWidths.length];
        int total = PADDING + Math.max(0, nameWidth) + PADDING;
        for (int i = 0; i < widths.length; i++) {
            widths[i] = Math.max(0, buttonTextWidths[i]) + 2 * PADDING;
            total += GAP + widths[i];
        }
        // Wholly on the screen: the same rule as for a part.
        int x = HudSpots.onScreen(partX, screenWidth, total);
        // Above the part where there is room, otherwise on the part's own top edge.
        int y = HudSpots.onScreen(partY >= HEIGHT ? partY - HEIGHT : partY, screenHeight, HEIGHT);
        int[] lefts = new int[widths.length];
        int next = x;
        for (int i = 0; i < widths.length; i++) {
            next += GAP;
            lefts[i] = next;
            next += widths[i];
        }
        return new Strip(x, y, total, lefts, widths, next + PADDING);
    }
}
