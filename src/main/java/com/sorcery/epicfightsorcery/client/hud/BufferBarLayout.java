package com.sorcery.epicfightsorcery.client.hud;

/**
 * Where the Buffer bar sits and how much of it is filled, as plain arithmetic (roadmap step 2.5).
 * {@link BufferBar} draws what this class works out; {@code BufferBarLayoutTest} checks it
 * without a game window.
 * <p>
 * The bar is a thin upright strip next to the hotbar, on the side of the offhand slot: the left
 * side for a right-handed player. The other side is busy in Epic Fight's battle mode, where the
 * stamina bar and the skill icons are drawn. When an item is in the offhand, vanilla draws its
 * slot right next to the hotbar, and the bar moves outside that slot.
 * <p>
 * All numbers are GUI pixels, the unit Minecraft scales with the "GUI Scale" option.
 */
public final class BufferBarLayout {
    private BufferBarLayout() {}

    /** Tunes the outer size of the bar, frame included. The hotbar is 22 high. */
    public static final int WIDTH = 5;
    public static final int HEIGHT = 20;

    /** The frame is one pixel thick, so this much of the height can fill. */
    public static final int INNER_HEIGHT = HEIGHT - 2;

    /** Tunes the gap between the bar and what it stands next to. */
    static final int GAP = 2;

    /** Vanilla's hotbar is 182 wide and centered; its offhand slot sprite is 29 wide. */
    static final int HOTBAR_HALF_WIDTH = 91;
    static final int OFFHAND_SLOT_WIDTH = 29;

    /**
     * The left edge of the bar.
     *
     * @param guiWidth         the width of the screen in GUI pixels
     * @param onLeftSide       true to stand left of the hotbar (a right-handed player)
     * @param offhandSlotShown true while vanilla draws the offhand slot on that side
     */
    public static int x(int guiWidth, boolean onLeftSide, boolean offhandSlotShown) {
        int center = guiWidth / 2;
        int reach = HOTBAR_HALF_WIDTH + GAP + (offhandSlotShown ? OFFHAND_SLOT_WIDTH : 0);
        return onLeftSide ? center - reach - WIDTH : center + reach;
    }

    /** The top edge of the bar: its bottom stands one pixel above the bottom of the screen, like the hotbar's. */
    public static int y(int guiHeight) {
        return guiHeight - 1 - HEIGHT;
    }

    /**
     * How many of the {@link #INNER_HEIGHT} pixels are filled for a Buffer from 0 to 1.
     * <p>
     * Any charge at all shows at least one pixel, so "a little" never looks like "empty", and
     * only a completely full Buffer fills the last pixel, so "almost full" never looks like "full".
     */
    public static int filledPixels(float buffer) {
        if (!(buffer > 0.0F)) {
            // Also true for NaN.
            return 0;
        }
        if (buffer >= 1.0F) {
            return INNER_HEIGHT;
        }
        int pixels = (int) (buffer * INNER_HEIGHT);
        return Math.max(1, Math.min(INNER_HEIGHT - 1, pixels));
    }
}
