package com.sorcery.epicfightsorcery.mixin;

import com.sorcery.epicfightsorcery.combat.rules.HeldStill;
import com.sorcery.epicfightsorcery.energy.skills.PhantomSlip;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Two questions of the game about a living body that have no event.
 * <p>
 * Whoever is held between two blows of a special and has no flinch of Epic Fight's ({@link HeldStill}) cannot move. The game asks
 * this one question before it lets a living thing think, walk and jump. Gravity and pushes go on.
 * <p>
 * And whoever slips away ({@link PhantomSlip}) neither pushes nor is pushed. Both have to be asked: the first is what he does to the bodies he touches in
 * his own tick, the second what they do to him in theirs.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Inject(method = "isImmobile", at = @At("HEAD"), cancellable = true)
    private void sorcery$isHeldStill(CallbackInfoReturnable<Boolean> answer) {
        if (HeldStill.isHeld((LivingEntity) (Object) this)) {
            answer.setReturnValue(true);
        }
    }

    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private void sorcery$isPushedByNobody(CallbackInfoReturnable<Boolean> answer) {
        if (PhantomSlip.isOn((LivingEntity) (Object) this)) {
            answer.setReturnValue(false);
        }
    }

    @Inject(method = "pushEntities", at = @At("HEAD"), cancellable = true)
    private void sorcery$pushesNobody(CallbackInfo callback) {
        if (PhantomSlip.isOn((LivingEntity) (Object) this)) {
            callback.cancel();
        }
    }
}
