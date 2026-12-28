package com.sorcery.epicfightsorcery.mixin;

import com.sorcery.epicfightsorcery.combat.hotbar.EmptySlot;
import com.sorcery.epicfightsorcery.combat.hotbar.EmptySlotHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The other half of {@link InventoryMixin}: an item put into the main hand while the empty slot is
 * chosen. Minecraft would lay it into the selected slot, which is not in the hand then, and the
 * item that lies there would be gone. It waits in the hand instead, until {@link EmptySlot} moves
 * it into the inventory at the next tick.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {

    @Inject(method = "setItemSlot", at = @At("HEAD"), cancellable = true)
    private void sorcery$notIntoTheSlotBeside(EquipmentSlot slot, ItemStack stack, CallbackInfo callback) {
        Player player = (Player) (Object) this;
        if (slot == EquipmentSlot.MAINHAND && EmptySlot.isChosen(player)) {
            ((EmptySlotHolder) player.getInventory()).sorcery$setPassing(stack);
            callback.cancel();
        }
    }
}
