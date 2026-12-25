package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.ui.UiTheme;

/**
 * The drawing of the empty slot: a cell as large as one of the hotbar, in the violet of the mod, with
 * a fist in it. While it is chosen the fist is lit and a bright frame stands around the cell, as
 * Minecraft's own does around the chosen slot. Plain arithmetic on a {@link PixelGrid}, so a unit
 * test can look at it; {@link EmptySlotCell} draws it in the game.
 */
final class EmptySlotPicture {
    private EmptySlotPicture() {}

    /**
     * Knuckles towards the viewer: the back of the fingers above, the thumb across them, the wrist.
     * '#' is the hand, '+' its lit upper side, 'o' its shadow, 'w' the wrist, '-' a dark line.
     */
    private static final String[] FIST = {
        "...-------......",
        "..-++-++-++---..",
        ".-+##-##-##-++-.",
        ".-###-##-##-##-.",
        ".-###-##-##-##-.",
        ".-##o-#o-#o-#o-.",
        ".--------------.",
        ".-++++++++-+##-.",
        ".-#########-##-.",
        ".-o########-#o-.",
        "..-oo######-o-..",
        "...----------...",
        "....-wwwwww-....",
        "....-wwwwww-....",
        "....--------...."};

    /** Tunes the cell: see-through like the hotbar, its line, and the thin lighter line inside. */
    private static final int GROUND = 0xA00C0914;
    private static final int GROUND_CHOSEN = 0xC0241A3C;
    private static final int EDGE = 0xFF0C0914;
    private static final int RIM = 0xFF6A55A8;
    private static final int RIM_CHOSEN = UiTheme.WINDOW_EDGE;
    /** Tunes the frame of the chosen cell, from the outside in. */
    private static final int FRAME_OUTER = 0xFF0C0914;
    private static final int FRAME_INNER = UiTheme.TEXT;

    /** Tunes the hand: its lit side, itself, its shadow, the wrist, the lines. First at rest, then chosen. */
    private static final int[] HAND = {0xFFB4ABC6, 0xFF8F86A4, 0xFF6C6483, 0xFF5E5670, 0xFF191227};
    private static final int[] HAND_CHOSEN = {0xFFFFFFFF, 0xFFE6E0F0, 0xFFB58BFF, 0xFF7D45EF, 0xFF191227};

    private static final PixelGrid AT_REST = paint(false);
    private static final PixelGrid CHOSEN = paint(true);

    static PixelGrid of(boolean chosen) {
        return chosen ? CHOSEN : AT_REST;
    }

    private static PixelGrid paint(boolean chosen) {
        PixelGrid grid = new PixelGrid(EmptySlotPlace.WIDTH, EmptySlotPlace.HEIGHT);
        // The cell is one row lower than the picture's top. Its last row ends with the screen, as the hotbar's does.
        cell(grid, 1, 1, 22, 22, chosen);
        if (chosen) {
            frame(grid, 0, 0, FRAME_OUTER);
            frame(grid, 1, 1, FRAME_INNER);
        }
        int[] hand = chosen ? HAND_CHOSEN : HAND;
        int left = (EmptySlotPlace.WIDTH - FIST[0].length()) / 2;
        int top = 1 + (22 - FIST.length) / 2;
        for (int row = 0; row < FIST.length; row++) {
            for (int column = 0; column < FIST[row].length(); column++) {
                int part = "+#ow-".indexOf(FIST[row].charAt(column));
                if (part >= 0) {
                    grid.set(left + column, top + row, hand[part]);
                }
            }
        }
        return grid;
    }

    private static void cell(PixelGrid grid, int x, int y, int width, int height, boolean chosen) {
        grid.fill(x, y, x + width, y + height, EDGE);
        grid.fill(x + 1, y + 1, x + width - 1, y + height - 1, chosen ? RIM_CHOSEN : RIM);
        grid.fill(x + 2, y + 2, x + width - 2, y + height - 2, chosen ? GROUND_CHOSEN : GROUND);
    }

    /** A line around the whole picture, this far inside it. Like Minecraft's own frame it has no lower line: the screen ends there. */
    private static void frame(PixelGrid grid, int inset, int top, int color) {
        int right = EmptySlotPlace.WIDTH - inset;
        grid.fill(inset, top, right, top + 1, color);
        grid.fill(inset, top, inset + 1, EmptySlotPlace.HEIGHT, color);
        grid.fill(right - 1, top, right, EmptySlotPlace.HEIGHT, color);
    }
}
