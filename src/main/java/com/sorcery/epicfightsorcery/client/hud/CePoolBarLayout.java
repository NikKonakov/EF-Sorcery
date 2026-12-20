package com.sorcery.epicfightsorcery.client.hud;

/**
 * Where the cursed energy bar and its number sit and how much of the bar is filled, as plain
 * arithmetic. {@link CePoolBar} draws what this class works out; {@code CePoolBarLayoutTest}
 * checks it without a game window.
 * <p>
 * The cursed energy bar is the Buffer bar's twin: the same size, one pixel further away from the
 * hotbar. The number stands above the two bars and grows away from the hotbar, so it never
 * reaches the experience bar, which runs above the whole hotbar.
 * <p>
 * All numbers are GUI pixels, like in {@link BufferBarLayout}.
 */
public final class CePoolBarLayout {
    private CePoolBarLayout() {}

    /** Tunes the gap between the cursed energy bar and the Buffer bar. */
    static final int GAP_TO_BUFFER_BAR = 1;

    /** Tunes the gap between the top of the bars and the bottom of the number. Minecraft's digits are 8 high. */
    static final int TEXT_GAP = 1;
    static final int TEXT_HEIGHT = 8;

    /**
     * The left edge of the cursed energy bar.
     *
     * @param bufferBarX the left edge of the Buffer bar, from {@link BufferBarLayout#x}
     * @param onLeftSide true when the bars stand left of the hotbar (a right-handed player)
     */
    public static int x(int bufferBarX, boolean onLeftSide) {
        return onLeftSide
            ? bufferBarX - GAP_TO_BUFFER_BAR - BufferBarLayout.WIDTH
            : bufferBarX + BufferBarLayout.WIDTH + GAP_TO_BUFFER_BAR;
    }

    /** How full the pool is, 0 to 1. A capacity of 0 or less shows an empty bar. */
    public static float fraction(float cursedEnergy, float capacity) {
        if (!(cursedEnergy > 0.0F) || !(capacity > 0.0F)) {
            // Also true for NaN.
            return 0.0F;
        }
        return Math.min(1.0F, cursedEnergy / capacity);
    }

    /** How many of the bar's inner pixels are filled, by the same rounding as the Buffer bar. */
    public static int filledPixels(float cursedEnergy, float capacity) {
        return BufferBarLayout.filledPixels(fraction(cursedEnergy, capacity));
    }

    /**
     * How many pixels above the inner bottom the reserve mark sits, or -1 for no mark.
     * <p>
     * The mark shows the level cursed energy creeps back to out of combat. There is none when
     * the reserve is 0 or is the whole bar.
     */
    public static int reserveMarkRow(float reserve, float capacity) {
        if (!(reserve > 0.0F) || !(capacity > 0.0F) || reserve >= capacity) {
            return -1;
        }
        int row = Math.round(reserve / capacity * BufferBarLayout.INNER_HEIGHT);
        return Math.max(1, Math.min(BufferBarLayout.INNER_HEIGHT - 1, row));
    }

    /**
     * The number next to the bar: whole cursed energy, rounded down, so "20" always means
     * "enough for something that costs 20".
     */
    public static String text(float cursedEnergy) {
        if (!(cursedEnergy > 0.0F)) {
            return "0";
        }
        return Integer.toString((int) Math.floor(cursedEnergy));
    }

    /**
     * The left edge of the number. Its side toward the hotbar is lined up with the Buffer bar's,
     * and it grows away from the hotbar.
     *
     * @param bufferBarX the left edge of the Buffer bar
     * @param textWidth  the width of the number in the game's font
     * @param onLeftSide true when the bars stand left of the hotbar
     */
    public static int textX(int bufferBarX, int textWidth, boolean onLeftSide) {
        return onLeftSide ? bufferBarX + BufferBarLayout.WIDTH - textWidth : bufferBarX;
    }

    /** The top edge of the number: just above the bars. */
    public static int textY(int barTop) {
        return barTop - TEXT_GAP - TEXT_HEIGHT;
    }
}
