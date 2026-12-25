package com.sorcery.epicfightsorcery.client.ui;

import net.minecraft.client.gui.GuiGraphics;

/**
 * The look of the mod's interface in one place: its colors, and how a window, a button and the
 * frame around a movable element are drawn. To change the look of everything built on
 * {@code client/ui}, change this class and nothing else.
 * <p>
 * The direction is the author's choice of 2026-12-20: the violet, gold and red of the source
 * with a dark gothic interface. Everything is plain rectangles, so no texture is needed yet; a
 * window texture can take the place of {@link #window} without touching a screen.
 * <p>
 * Colors are written as 0xAARRGGBB: opacity, red, green, blue. FF is fully opaque.
 */
public final class UiTheme {
    private UiTheme() {}

    /** Tunes the ground of a window: nearly black, with a little violet. */
    public static final int WINDOW = 0xF00C0914;
    /** Tunes the outer line of a window and its corners. */
    public static final int WINDOW_EDGE = 0xFF7A5CC8;
    /** Tunes the thin inner line of a window. */
    public static final int RULE = 0xFF3A2F55;
    /** Tunes the ground of a row in a list, and of the row under the mouse. */
    public static final int ROW = 0xFF161026;
    public static final int ROW_ACTIVE = 0xFF2B2145;

    /** Tunes the ground of a hint on the cursor. */
    public static final int HINT = 0xFF0C0914;
    /** Full opacity, for a colour of {@link UiAccent}. */
    private static final int SOLID = 0xFF000000;

    /** Tunes a button: its ground, its ground under the mouse, its edge. */
    public static final int BUTTON = 0xFF241A3C;
    public static final int BUTTON_HOVER = 0xFF4A3478;
    public static final int BUTTON_EDGE = 0xFF6A55A8;
    /** Tunes the ground of a button whose switch is on. */
    public static final int BUTTON_LIT = 0xFF5C3FA6;
    /** Tunes a button that does nothing right now. */
    public static final int BUTTON_OFF = 0xFF110D1C;
    public static final int BUTTON_OFF_EDGE = 0xFF2A2340;

    /**
     * Tunes a window that stays on the screen while playing, such as a test panel: its ground,
     * see-through enough to watch the fight behind it, and its title bar.
     */
    public static final int PANE = 0xA00C0914;
    public static final int PANE_BAR = 0xD0221838;
    /** Tunes the button that hides a window while the mouse is on it: red, as in Windows. */
    public static final int CLOSE_HOVER = 0xFFB02A3C;

    /** Tunes the texts: what matters, what explains, and what is off. */
    public static final int TEXT = 0xFFE6E0F0;
    public static final int TEXT_DIM = 0xFFA098B4;
    public static final int TEXT_OFF = 0xFF5E5670;
    /** Tunes titles and whatever the mouse is on. */
    public static final int GOLD = 0xFFE8C36A;
    /** Tunes "this is switched off": a hidden element. */
    public static final int RED = 0xFFE0566A;

    /** Tunes cursed energy wherever it is shown. */
    public static final int CURSED_ENERGY = 0xFF7A4DE0;
    /** Tunes the Focus wherever it is shown, and a completely full Focus. */
    public static final int FOCUS = 0xFF2F7BEA;
    public static final int FOCUS_FULL = 0xFF21B6E8;

    /** A window: a dark ground, a double line, and a small pointed stud on each corner. */
    public static void window(GuiGraphics graphics, int x, int y, int width, int height) {
        // fill(left, top, right, bottom, color): right and bottom are not part of the rectangle.
        graphics.fill(x, y, x + width, y + height, WINDOW);
        graphics.renderOutline(x, y, width, height, WINDOW_EDGE);
        graphics.renderOutline(x + 2, y + 2, width - 4, height - 4, RULE);
        stud(graphics, x, y);
        stud(graphics, x + width - 1, y);
        stud(graphics, x, y + height - 1);
        stud(graphics, x + width - 1, y + height - 1);
    }

    /**
     * The ground of a window that stays on the screen while playing, with its top left corner at
     * 0, 0. A bar as high as the window means there is nothing under it.
     *
     * @param live true while its buttons can be clicked: a solid bar and a bright line
     */
    public static void pane(GuiGraphics graphics, int width, int height, int bar, boolean live) {
        graphics.fill(0, bar, width, height, PANE);
        graphics.fill(0, 0, width, bar, live ? SOLID | PANE_BAR : PANE_BAR);
        graphics.fill(0, bar - 1, width, bar, live ? WINDOW_EDGE : RULE);
        graphics.renderOutline(0, 0, width, height, live ? WINDOW_EDGE : RULE);
    }

    /**
     * The box of a hint on the cursor: a dark ground that nothing shines through, a line in the
     * page's colour with its corners cut, and a light point above and below.
     */
    public static void hint(GuiGraphics graphics, int x, int y, int width, int height, UiAccent accent) {
        int right = x + width;
        int bottom = y + height;
        graphics.fill(x - 1, y - 2, right + 1, bottom + 2, SOLID | accent.deep());
        graphics.fill(x - 2, y - 1, right + 2, bottom + 1, SOLID | accent.deep());
        graphics.fill(x, y - 1, right, bottom + 1, SOLID | accent.base());
        graphics.fill(x - 1, y, right + 1, bottom, SOLID | accent.base());
        graphics.fill(x, y, right, bottom, HINT);
        int middleX = x + width / 2;
        for (int edge : new int[] {y - 1, bottom}) {
            graphics.fill(middleX - 2, edge, middleX + 3, edge + 1, SOLID | accent.light());
            graphics.fill(middleX, edge, middleX + 1, edge + 1, SOLID | accent.shine());
        }
    }

    /** A small diamond with its middle on this pixel. */
    private static void stud(GuiGraphics graphics, int x, int y) {
        for (int row = -3; row <= 3; row++) {
            int half = 3 - Math.abs(row);
            graphics.fill(x - half, y + row, x + half + 1, y + row + 1, WINDOW_EDGE);
        }
        graphics.fill(x - 1, y, x + 2, y + 1, GOLD);
        graphics.fill(x, y - 1, x + 1, y + 2, GOLD);
    }

    /** The ground and the edge of a button. */
    public static void button(GuiGraphics graphics, int x, int y, int width, int height, boolean enabled, boolean hovered) {
        graphics.fill(x, y, x + width, y + height, !enabled ? BUTTON_OFF_EDGE : hovered ? GOLD : BUTTON_EDGE);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, !enabled ? BUTTON_OFF : hovered ? BUTTON_HOVER : BUTTON);
    }

    /** The color of the sign or the text on a button. */
    public static int onButton(boolean enabled, boolean hovered) {
        return !enabled ? TEXT_OFF : hovered ? GOLD : TEXT;
    }

    /** How the frame around a movable element looks on the arranging screen. */
    public enum Frame {
        /** Shown in the game. */
        PLAIN(0xFFA58CF0, 0x307A5CC8),
        /** The one the mouse is on, or its row in the list. */
        ACTIVE(GOLD, 0x40E8C36A),
        /** Hidden in the game. */
        HIDDEN(0xFF80788E, 0x60000000);

        private final int line;
        private final int wash;

        Frame(int line, int wash) {
            this.line = line;
            this.wash = wash;
        }
    }

    /** The frame around a movable element: a light wash, so an empty one is seen too, and a line with heavy corners. */
    public static void frame(GuiGraphics graphics, HudBox box, Frame look) {
        graphics.fill(box.x(), box.y(), box.x() + box.width(), box.y() + box.height(), look.wash);
        int left = box.x() - 1;
        int top = box.y() - 1;
        int right = box.x() + box.width() + 1;
        int bottom = box.y() + box.height() + 1;
        graphics.renderOutline(left, top, right - left, bottom - top, look.line);
        int arm = Math.min(5, Math.min(right - left, bottom - top) / 2);
        for (int y : new int[] {top - 1, bottom}) {
            graphics.fill(left - 1, y, left + arm, y + 1, look.line);
            graphics.fill(right - arm, y, right + 1, y + 1, look.line);
        }
        for (int x : new int[] {left - 1, right}) {
            graphics.fill(x, top - 1, x + 1, top + arm, look.line);
            graphics.fill(x, bottom - arm, x + 1, bottom + 1, look.line);
        }
    }
}
