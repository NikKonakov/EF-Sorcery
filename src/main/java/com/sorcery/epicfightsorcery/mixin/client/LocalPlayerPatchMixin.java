package com.sorcery.epicfightsorcery.mixin.client;

import com.sorcery.epicfightsorcery.client.dig.BattleDig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;

/**
 * Turns Epic Fight's "hit" into "dig" while the test switch of {@link BattleDig} says so.
 * <p>
 * {@code canPlayAttackAnimation} is the one place where Epic Fight chooses between hitting and
 * digging. Its attack, its block on the plain game's left button, the crosshair's sign and the
 * outline of the block all ask it, so one changed answer changes all of them together. There is
 * no event at this place and no other way in.
 * <p>
 * Only "hit" is ever changed. Where Epic Fight digs by itself, as with an empty hand, nothing
 * happens here, and with the switch off every answer passes through untouched.
 * <p>
 * The class it is woven into exists only on a game client, so {@code epicfight_sorcery.mixins.json}
 * lists it under {@code client}: a dedicated server never loads it. {@code remap = false}: the
 * target is a class of Epic Fight, not of Minecraft, so its names are never translated.
 * {@code require = 0}: players have this mixin too, but not the switch. If an Epic Fight update
 * renames the method, their game must start all the same.
 */
@Mixin(value = LocalPlayerPatch.class, remap = false)
public abstract class LocalPlayerPatchMixin {

    @Inject(method = "canPlayAttackAnimation", at = @At("RETURN"), cancellable = true, require = 0)
    private void sorcery$digTheBlockUnderTheCrosshair(CallbackInfoReturnable<Boolean> callback) {
        // "this" is the Epic Fight patch the method was called on; the double cast is how a mixin says so.
        if (callback.getReturnValue() && BattleDig.digsNow((LocalPlayerPatch) (Object) this)) {
            callback.setReturnValue(false);
        }
    }
}
