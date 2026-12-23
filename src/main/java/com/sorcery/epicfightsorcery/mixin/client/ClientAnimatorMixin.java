package com.sorcery.epicfightsorcery.mixin.client;

import com.sorcery.epicfightsorcery.client.hitstop.HitStopClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.client.animation.ClientAnimator;

/**
 * Lets the hit-stop hold the pose of an entity on the screen.
 * <p>
 * Epic Fight draws every animated entity, in third person and in first person, from the answer
 * of one method: {@code ClientAnimator.getPose(partialTicks)}. The mixin runs at the end of it
 * and passes the answer through {@link HitStopClient#shownPose}, which gives it back unchanged
 * unless that very entity is being held. Epic Fight has a hook just before a model is drawn
 * ({@code PREPARE_MODEL_TO_RENDER}), but it does not fire for the hands in first person.
 * <p>
 * Only what is drawn passes through here. Hit detection and the state of a fight ("can the next
 * punch start?") read the animator's clock, which this does not touch.
 * <p>
 * It is in the list {@code client} of {@code epicfight_sorcery.mixins.json}: a dedicated server
 * has no {@code ClientAnimator}. {@code remap = false}: the target is a class of Epic Fight, so
 * its names are never translated. The full signature is given because {@code ClientAnimator} has
 * a second {@code getPose} with one more parameter.
 */
@Mixin(value = ClientAnimator.class, remap = false)
public abstract class ClientAnimatorMixin {

    @Inject(method = "getPose(F)Lyesman/epicfight/api/animation/Pose;", at = @At("RETURN"), cancellable = true)
    private void sorcery$holdOnHit(float partialTicks, CallbackInfoReturnable<Pose> callback) {
        Pose live = callback.getReturnValue();
        // The double cast is how a mixin refers to the object it is woven into.
        Pose shown = HitStopClient.shownPose((ClientAnimator) (Object) this, live, partialTicks);
        if (shown != live) {
            callback.setReturnValue(shown);
        }
    }
}
