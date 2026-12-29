package com.sorcery.epicfightsorcery.client.ui;

import net.minecraft.client.gui.GuiGraphics;

/**
 * The look of the mod's interface in one place: its colors, and how a window, a button and the
 * frame around a movable element are drawn. To change the look of everything built on
 * {@code client/ui}, change this class and nothing else.
 * <p>
 * The direction is the author's choice: the violet, gold and red of the source
 * with a dark gothic interface. Everything is plain rectangles, so no texture is needed.
 * <p>
 * Colors are written as 0xAARRGGBB: opacity, red, green, blue. FF is fully opaque.
 */
public final class UiTheme {
    private UiTheme() {}

    /** Tunes the ground of a part that is not see-through: nearly black, with a little violet. */
    public static final int WINDOW = 0xF00C0914;
    /** Tunes the line around a window while its buttons can be pressed. */
    public static final int WINDOW_EDGE = 0xFF7A5CC8;
    /** Tunes the thin line around a window in play. */
    public static final int RULE = 0xFF3A2F55;
    /** Tunes the ground of a small sign, such as that of a key in the book. */
    public static final int ROW = 0xFF161026;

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
    /** Tunes a warning: an enemy that attacks, a test switch that must not be forgotten. */
    public static final int RED = 0xFFE0566A;

    /** Tunes what lies on the screen as if it were cut out of the book: its paper, the same paper in the shade, and the ink on it. */
    public static final int PAPER = 0xFFF0E2BC;
    public static final int PAPER_DIM = 0xFF7D7059;
    public static final int INK = 0xFF17101C;

    /** Tunes cursed energy wherever it is shown. */
    public static final int CURSED_ENERGY = 0xFF7A4DE0;
    /** Tunes the Focus wherever it is shown, and a completely full Focus. */
    public static final int FOCUS = 0xFF2F7BEA;
    public static final int FOCUS_FULL = 0xFF21B6E8;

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

    /** The ground and the edge of a button. */
    public static void button(GuiGraphics graphics, int x, int y, int width, int height, boolean enabled, boolean hovered) {
        graphics.fill(x, y, x + width, y + height, !enabled ? BUTTON_OFF_EDGE : hovered ? GOLD : BUTTON_EDGE);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, !enabled ? BUTTON_OFF : hovered ? BUTTON_HOVER : BUTTON);
    }

    /** The color of the sign or the text on a button. */
    public static int onButton(boolean enabled, boolean hovered) {
        return !enabled ? TEXT_OFF : hovered ? GOLD : TEXT;
    }

    /** How the frame around a movable element looks on the F7 screen. */
    public enum Frame {
        /** Shown in the game. */
        PLAIN(0xFFA58CF0, 0x307A5CC8),
        /** The one the mouse is on. */
        ACTIVE(GOLD, 0x40E8C36A),
        /** Hidden in the game: what is under it is a dim ghost. */
        HIDDEN(0xFF80788E, 0xB0100C18);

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
