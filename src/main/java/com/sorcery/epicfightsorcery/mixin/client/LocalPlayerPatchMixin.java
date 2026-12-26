package com.sorcery.epicfightsorcery.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.sorcery.epicfightsorcery.client.EmptySlotClient;
import com.sorcery.epicfightsorcery.client.FistsInBattle;
import com.sorcery.epicfightsorcery.client.dig.BattleDig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;

/**
 * Lets {@link BattleDig} change Epic Fight's choice between hitting and digging: "dig" becomes "hit" for a
 * Sorcerer's bare hands in battle mode, and "hit" becomes "dig" while the test switch is on.
 * <p>
 * {@code canPlayAttackAnimation} is the one place where Epic Fight chooses between hitting and
 * digging. Its attack, its block on the plain game's left button, the crosshair's sign and the
 * outline of the block all ask it, so one changed answer changes all of them together. There is
 * no event at this place and no other way in.
 * <p>
 * The rules are in {@code BattleDigRules}. For a Human, and with anything in the main hand, every answer
 * passes through untouched while the switch is off.
 * <p>
 * It also joins the empty slot to battle mode ({@link FistsInBattle}): a Sorcerer's hand goes there before
 * Epic Fight tells the server that battle mode begins, and the empty hand does not end it again.
 * <p>
 * The class it is woven into exists only on a game client, so {@code epicfight_sorcery.mixins.json}
 * lists it under {@code client}: a dedicated server never loads it. {@code remap = false}: the
 * target is a class of Epic Fight, not of Minecraft, so its names are never translated.
 * {@code require = 0}: if an Epic Fight update renames the method, a player's game must start all the
 * same. {@code LocalPlayerPatchMixinTest} turns red in the build then.
 */
@Mixin(value = LocalPlayerPatch.class, remap = false)
public abstract class LocalPlayerPatchMixin {

    @Inject(method = "canPlayAttackAnimation", at = @At("RETURN"), cancellable = true, require = 0)
    private void sorcery$hitOrDig(CallbackInfoReturnable<Boolean> callback) {
        // "this" is the Epic Fight patch the method was called on; the double cast is how a mixin says so.
        LocalPlayerPatch patch = (LocalPlayerPatch) (Object) this;
        if (callback.getReturnValue() ? BattleDig.digsNow(patch) : BattleDig.strikesNow(patch)) {
            callback.setReturnValue(!callback.getReturnValue());
        }
    }

    /** First of all in the method: next it sends the packet, and the server looks at the hand when that arrives. */
    @Inject(method = "toEpicFightMode", at = @At("HEAD"), require = 0)
    private void sorcery$fistsComeFirst(boolean synchronize, CallbackInfo callback) {
        LocalPlayerPatch patch = (LocalPlayerPatch) (Object) this;
        if (!patch.isEpicFightMode()) {
            FistsInBattle.onBattleModeBegins(patch);
        }
    }

    /**
     * Epic Fight can switch battle mode by the held item (its setting "Switching Mode"). Its list of things
     * to work with is every item that is no weapon, and "no item" is among them: the empty slot would
     * end battle mode at once. An empty ordinary slot does so as before.
     */
    @WrapOperation(method = "updateHeldItem(Lyesman/epicfight/world/capabilities/item/CapabilityItem;Lyesman/epicfight/world/capabilities/item/CapabilityItem;)V",
        require = 0, at = @At(value = "INVOKE",
        target = "Lyesman/epicfight/client/world/capabilites/entitypatch/player/LocalPlayerPatch;toVanillaMode(Z)V"))
    private void sorcery$theEmptySlotIsForFighting(LocalPlayerPatch patch, boolean synchronize, Operation<Void> endBattleMode) {
        if (!EmptySlotClient.isChosen()) {
            endBattleMode.call(patch, synchronize);
        }
    }
}
