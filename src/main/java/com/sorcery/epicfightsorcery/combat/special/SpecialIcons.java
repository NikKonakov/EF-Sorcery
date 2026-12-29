package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import net.minecraft.resources.ResourceLocation;

/**
 * The icon of a special move. The file has the name of the move's id, so a new move needs a picture
 * and no line here, unless it is a second way into another one ({@link SpecialMove#strikesAs}) and shows that one's; {@code SpecialIconsTest} fails while the picture is missing. Whatever shows a
 * special asks here: the slot on the screen does, the book can.
 */
public final class SpecialIcons {
    private SpecialIcons() {}

    private static final String FOLDER = "textures/gui/skills/weapon_innate/special/";
    private static final String FOLDER_WITH_FOCUS = "textures/gui/skills/weapon_innate/with_focus/";
    private static final String ZONE_FOLDER = "textures/gui/skills/weapon_innate/zone/";

    /** The texture of this move's icon, 34 x 34 pixels: a sign of up to 32 with a dark edge of one pixel around it. */
    public static ResourceLocation of(SpecialMove move) {
        return ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, FOLDER + move.strikesAs().id() + ".png");
    }

    /** The icon of what it becomes with Focus: its own, unless that is another move. */
    public static ResourceLocation withFocus(SpecialMove move) {
        return switch (move) {
            case SLIDE -> ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, FOLDER_WITH_FOCUS + "vanishing_sprint.png");
            case AIR_LARIAT -> of(SpecialMove.ELBOW_DROP);
            default -> of(move);
        };
    }

    /** The icon of what the special out of a run without Focus is in the state after a Black Flash. */
    public static ResourceLocation of(ZoneMove move) {
        return ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, FOLDER_WITH_FOCUS + move.id() + ".png");
    }

    /** The icon of the style's Zone, of the same size. It is no special move, but the special key gives it out of a block. */
    public static ResourceLocation zone(FightingStyle style) {
        return ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, ZONE_FOLDER + style.commandWord() + ".png");
    }
}
