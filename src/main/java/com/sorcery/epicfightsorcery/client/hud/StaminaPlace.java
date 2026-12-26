package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.ui.HudBox;
import com.sorcery.epicfightsorcery.client.ui.UiSize;

/**
 * Where the stamina bar and the plate with the dodges stand. The bar stands where the player put Epic Fight's; only on
 * a screen so narrow that it would reach under the hotbar it is shorter. The plate stands on its left end. Plain
 * arithmetic in GUI pixels, proven by {@code StaminaPlaceTest}.
 *
 * @param left      the first column of the bar on the screen
 * @param width     how long the bar is
 * @param plateLeft the plate's upper left corner, counted from the bar's
 * @param plateTop  the same downwards
 */
record StaminaPlace(int left, int width, int plateLeft, int plateTop) {

    /** The frame reaches this far beyond the bar: to the left, above and below, and to the right. */
    static final int FRAME_LEFT = 7;
    static final int FRAME_ABOVE = 5;
    static final int FRAME_BELOW = 3;
    static final int FRAME_RIGHT = 2;
    /** The plate begins above the frame's outer post and ends on its beam. */
    private static final int PLATE_LEFT = -6;
    private static final int PLATE_TOP = -20;
    static final int PLATE_HEIGHT = 17;
    /** The ornaments on the plate. */
    static final int ORNAMENTS = 6;

    private static final int HOTBAR_HEIGHT = 22;
    /** Shorter than this it says nothing any more; then it rather lies under the hotbar, as Epic Fight's does. */
    static final int SHORTEST = 40;

    /** The bar alone, without a plate. */
    static StaminaPlace barOn(UiSize screen, int left, int top, int hotbarEnds) {
        int from = hotbarEnds + 1 + FRAME_LEFT;
        int right = left + StaminaBar.WIDTH;
        boolean underHotbar = top + StaminaBar.HEIGHT > screen.height() - HOTBAR_HEIGHT && left < from && right > hotbarEnds;
        return underHotbar && right - from >= SHORTEST ? new StaminaPlace(from, right - from, 0, 0) : new StaminaPlace(left, StaminaBar.WIDTH, 0, 0);
    }

    /**
     * @param left       where the player's setting puts the bar
     * @param top        the same for its upper edge
     * @param hotbarEnds the column behind the hotbar and what belongs to it
     * @param plate      how wide the plate is
     * @param special    what the special's icon takes, with its windows
     */
    static StaminaPlace on(UiSize screen, int left, int top, int hotbarEnds, int plate, HudBox special) {
        StaminaPlace bar = barOn(screen, left, top, hotbarEnds);
        int plateTop = top + PLATE_TOP - ORNAMENTS >= 0 ? PLATE_TOP : StaminaBar.HEIGHT + FRAME_BELOW + ORNAMENTS;
        HudBox box = new HudBox(bar.left + PLATE_LEFT, top + plateTop, plate, PLATE_HEIGHT);
        if (!box.overlaps(special)) {
            return new StaminaPlace(bar.left, bar.width, PLATE_LEFT, plateTop);
        }
        // Over the special and its small windows, at the right end.
        return new StaminaPlace(bar.left, bar.width, bar.width - plate, special.y() - 1 - PLATE_HEIGHT - top);
    }

    /** The plate stands on the frame, and not somewhere else. */
    boolean isPlateOnFrame() {
        return this.plateTop == PLATE_TOP && this.plateLeft == PLATE_LEFT;
    }

    /** What the bar and its frame take of the screen. */
    HudBox box(int top) {
        return new HudBox(this.left - FRAME_LEFT, top - FRAME_ABOVE, FRAME_LEFT + this.width + FRAME_RIGHT, FRAME_ABOVE + StaminaBar.HEIGHT + FRAME_BELOW);
    }
}
