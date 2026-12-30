package com.sorcery.epicfightsorcery.mixin.client;

import com.sorcery.epicfightsorcery.client.EmptySlotClient;
import com.sorcery.epicfightsorcery.client.fx.SensedOnes;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The number keys and the pick key lead out of the empty slot ({@code combat/hotbar/EmptySlot}). There is
 * no event for them, and the number of the selected slot does not tell: with the sixth slot
 * beside the empty one, the key 6 selects what is selected already.
 * <p>
 * {@code opcode = 181} is PUTFIELD, the moment the game writes the number. {@code require = 0}: if
 * another mod has rebuilt these methods, the game still starts, and only that one key does nothing
 * then. {@code MixinTargetsTest} looks for both places in the Minecraft the mod is built against.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @Inject(method = {"handleKeybinds", "pickBlock"}, require = 0, at = @At(value = "FIELD", opcode = 181,
        target = "Lnet/minecraft/world/entity/player/Inventory;selected:I", shift = At.Shift.AFTER))
    private void sorcery$aSlotWasSelected(CallbackInfo callback) {
        EmptySlotClient.onSlotSelected();
    }

    /** Whom the Cursed Sense shows gets the outline of a spectral arrow. Epic Fight asks the same method for the bodies it draws. */
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void sorcery$isSensed(Entity entity, CallbackInfoReturnable<Boolean> callback) {
        if (SensedOnes.isSensed(entity)) {
            callback.setReturnValue(true);
        }
    }
}
