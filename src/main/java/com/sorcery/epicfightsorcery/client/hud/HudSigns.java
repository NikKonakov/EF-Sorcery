package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.ui.UiSign;

/** The signs a player knows from the energy display, small and still, for a button: the same painters draw them. */
public final class HudSigns {
    private HudSigns() {}

    /** A burning piece of the energy's bar ({@link EnergyFire}): cursed energy. */
    public static final UiSign ENERGY = (graphics, x, y) -> {
        graphics.fill(x, y + 7, x + 12, y + 12, GateArt.IRON_DARK);
        graphics.fill(x + 1, y + 8, x + 11, y + 11, GateArt.ENERGY_BASE);
        // Two pixels longer than the piece: only the end of a bar stays calm.
        EnergyFire.burn(graphics::fill, x + 1, y + 8, 12, 3, 8, 1.0F, 0.6F, 0.7F, false);
    };

    /** The eye wide open ({@link ArmedEye}): the Focus. */
    public static final UiSign FOCUS = (graphics, x, y) -> ArmedEye.eye(graphics::fill, x + 5, y + 5, 5, 3, 1.0F, 0.6F, 0.0F);
}
