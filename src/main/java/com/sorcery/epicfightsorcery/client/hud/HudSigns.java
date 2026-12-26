package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.ui.UiSign;

/** The signs a player knows from the energy display, small and still, for a button: the same painters draw them. */
public final class HudSigns {
    private HudSigns() {}

    /** The little flame that says what a blow costs ({@link EffortFlame}): cursed energy. */
    public static final UiSign ENERGY = (graphics, x, y) -> EffortFlame.draw(graphics::fill, x + 5, y + 12, 12, 5, 0.7F, 0.7F);

    /** The eye wide open ({@link ArmedEye}): the Focus. */
    public static final UiSign FOCUS = (graphics, x, y) -> ArmedEye.eye(graphics::fill, x + 5, y + 5, 5, 3, 1.0F, 0.6F, 0.0F);
}
