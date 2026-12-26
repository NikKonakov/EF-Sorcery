package com.sorcery.epicfightsorcery.mixin.client;

import com.sorcery.epicfightsorcery.client.EmptySlotClient;
import net.minecraft.client.gui.Gui;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * While the empty slot is chosen, the bright frame leaves the hotbar: it would mark an item that is
 * not in the hand. The empty slot draws a frame of its own ({@code client/hud/EmptySlotCell}).
 * <p>
 * {@code require = 0}: a mod that draws a hotbar of its own may have taken this method apart. Then
 * two frames are seen and nothing else happens.
 */
@Mixin(Gui.class)
public abstract class GuiMixin {

    @Unique
    private static final String SELECTION_FRAME = "hud/hotbar_selection";
    /** Far outside every screen. */
    @Unique
    private static final int OUT_OF_SIGHT = -10_000;

    /** @param x the left edge, the argument that is changed; the others only say which picture it is */
    @ModifyArg(method = "renderItemHotbar", index = 1, require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"))
    private int sorcery$noFrameOnTheHotbar(ResourceLocation sprite, int x, int y, int width, int height) {
        return sprite.getPath().equals(SELECTION_FRAME) && EmptySlotClient.isChosen() ? OUT_OF_SIGHT : x;
    }
}
