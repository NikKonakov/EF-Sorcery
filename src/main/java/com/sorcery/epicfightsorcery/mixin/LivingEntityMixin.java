package com.sorcery.epicfightsorcery.mixin;

import com.sorcery.epicfightsorcery.combat.rules.HeldStill;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Whoever is held between two blows of a special and has no flinch of Epic Fight's ({@link HeldStill}) cannot move. The game asks
 * this one question before it lets a living thing think, walk and jump, and has no event for it. Gravity and pushes go on.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Inject(method = "isImmobile", at = @At("HEAD"), cancellable = true)
    private void sorcery$isHeldStill(CallbackInfoReturnable<Boolean> answer) {
        if (HeldStill.isHeld((LivingEntity) (Object) this)) {
            answer.setReturnValue(true);
        }
    }
}
