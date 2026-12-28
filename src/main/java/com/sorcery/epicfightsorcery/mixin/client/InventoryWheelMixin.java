package com.sorcery.epicfightsorcery.mixin.client;

import com.sorcery.epicfightsorcery.client.EmptySlotClient;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The mouse wheel and the shoulder buttons of a controller reach the empty slot
 * ({@code combat/hotbar/EmptySlot}). Both go through this one method, which only a client calls; Epic Fight
 * stops them at the same place while a blow runs.
 */
@Mixin(Inventory.class)
public abstract class InventoryWheelMixin {

    @Inject(method = "swapPaint", at = @At("HEAD"), cancellable = true)
    private void sorcery$throughTheEmptySlot(double direction, CallbackInfo callback) {
        if (EmptySlotClient.turn((Inventory) (Object) this, direction)) {
            callback.cancel();
        }
    }
}
