package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.ui.UiSign;
import java.util.Map;

/** The signs a player knows from the energy display, small and still, for a button: the same painters draw them. */
public final class HudSigns {
    private HudSigns() {}

    /** A little flame in the colors of the energy's bar: cursed energy (the author, Dec 26: "for energy, a little flame"). */
    public static final UiSign ENERGY = UiSign.ofPixels(
        Map.of('d', GateArt.ENERGY_DEEP, 'b', GateArt.ENERGY_BASE, 'l', GateArt.ENERGY_LIGHT, 'h', GateArt.ENERGY_BRIGHT, 'w', GateArt.WHITE),
        "......b.....",
        ".....bb.....",
        ".....blb....",
        "...d.bllb...",
        "...b.bllb.d.",
        "..bb.blhlb..",
        "..blbllhlbb.",
        "..bllhhhllb.",
        "..blhhwhhlb.",
        "..dlhwwwhlb.",
        "...blhwwhld.",
        "....dbllbd..");

    /** The eye wide open ({@link ArmedEye}): the Focus. */
    public static final UiSign FOCUS = (graphics, x, y) -> ArmedEye.eye(graphics::fill, x + 5, y + 5, 5, 3, 1.0F, 0.6F, 0.0F);
}
