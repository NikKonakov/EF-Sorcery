package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSize;

/**
 * Where the empty slot stands: right of the hotbar, as its tenth place. Plain arithmetic, proven by
 * {@code EmptySlotPlaceTest}; {@link EmptySlotCell} draws it. All numbers are GUI pixels.
 * <p>
 * Minecraft puts two things into the same corner, never both: for a left-handed player the slot of
 * the off hand, and for a right-handed one the attack indicator, if he has set it to "Hotbar".
 * The empty slot stands right of them then. The mod's own bars are always on the left.
 */
final class EmptySlotPlace {
    private EmptySlotPlace() {}

    /** The cell is 22 x 22 like one of the hotbar, with the frame of the chosen one around it. Beside the hotbar the lower line of that frame is below the screen, as Minecraft's is. */
    static final int WIDTH = 24;
    static final int HEIGHT = 23;
    /** Free pixels between the hotbar and the frame. */
    static final int GAP = 1;
    /** Minecraft draws the attack indicator 6 pixels right of the hotbar and 18 wide. */
    static final int INDICATOR_WIDTH = 24;

    /**
     * @param besideOffhand   true while the slot of the off hand is drawn right of the hotbar
     * @param besideIndicator true while the attack indicator has its place right of the hotbar
     */
    static UiPlace.Corner on(UiSize screen, UiSize element, boolean besideOffhand, boolean besideIndicator) {
        int left = screen.width() / 2 + CeHudLayout.HOTBAR_HALF_WIDTH + GAP
            + (besideOffhand ? CeHudLayout.OFFHAND_SLOT_WIDTH : 0)
            + (besideIndicator ? INDICATOR_WIDTH : 0);
        return new UiPlace.Corner(left, screen.height() - element.height());
    }
}
