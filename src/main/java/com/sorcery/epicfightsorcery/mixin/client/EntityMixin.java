package com.sorcery.epicfightsorcery.mixin.client;

import com.sorcery.epicfightsorcery.client.fx.SensedOnes;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The colour of the outline round somebody whom the Cursed Sense shows ({@link SensedOnes}). The game asks the entity for the colour of its team, white
 * without one, and only for the outline. The class exists on a server too, but nothing there asks this, so the mixin is on the list of the client.
 */
@Mixin(Entity.class)
public abstract class EntityMixin {

    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void sorcery$theColorOfASensedOne(CallbackInfoReturnable<Integer> callback) {
        if (SensedOnes.isSensed((Entity) (Object) this)) {
            callback.setReturnValue(SensedOnes.color());
        }
    }
}
