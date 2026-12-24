package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.special.SpecialIcons;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * The icon in the slot of the special moves. One skill stands for all of them, so its icon has to
 * change with what the player does. Epic Fight asks a skill for its texture without saying whose
 * skill it is; on the screen it is always the one who sits at this computer.
 */
public final class SpecialSlotIcon {
    private SpecialSlotIcon() {}

    /** The icon for this moment; empty for a Human and with a weapon in hand. Asked in every frame. */
    public static Optional<ResourceLocation> now() {
        LocalPlayer player = Minecraft.getInstance().player;
        LocalPlayerPatch patch = player == null ? null : EpicFightCapabilities.getEntityPatch(player, LocalPlayerPatch.class);
        return patch == null ? Optional.empty() : SpecialMoves.moveShown(patch).map(SpecialIcons::of);
    }
}
