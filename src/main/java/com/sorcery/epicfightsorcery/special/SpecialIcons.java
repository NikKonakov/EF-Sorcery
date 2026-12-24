package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.resources.ResourceLocation;

/**
 * The icon of a special move. The file has the name of the move's id, so a new move needs a picture
 * and no line here; {@code SpecialIconsTest} fails while the picture is missing. Whatever shows a
 * special asks here: the slot on the screen does, the book can.
 */
public final class SpecialIcons {
    private SpecialIcons() {}

    private static final String FOLDER = "textures/gui/skills/weapon_innate/special/";

    /** The texture of this move's icon, 34 x 34 pixels: a sign of up to 32 with a dark edge of one pixel around it. */
    public static ResourceLocation of(SpecialMove move) {
        return ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, FOLDER + move.id() + ".png");
    }
}
