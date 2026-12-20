package com.sorcery.epicfightsorcery.mixin;

import com.sorcery.epicfightsorcery.fist.SorcererFist;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

/**
 * The one mixin of this mod (roadmap step 3.1): it makes a Sorcerer's empty main hand a weapon
 * with the Divergent Fist moveset.
 * <p>
 * A mixin is code that is woven into another mod's class when the game loads that class. It is
 * the last resort, used here because Epic Fight has no hook for this: an empty hand has no item,
 * so Epic Fight gives it the one shared "nothing" capability, whose fist moves are fixed in code
 * ({@code CapabilityItem.EMPTY}; {@code docs/research/bare-hand-divergent-fist.md} has the dead
 * ends that were tried first).
 * <p>
 * Epic Fight asks "what does this entity hold in this hand?" in exactly one method,
 * {@code LivingEntityPatch.getHoldingItemCapability}. Combos, the standing and running clips and
 * the guard all go through it. This mixin runs at the end of that method and swaps the answer in
 * one case only: the main hand, the answer was "nothing", and the entity is a player whose bare
 * hands use Divergent Fist. Everything else passes through untouched, so a Human, a mob and a
 * Sorcerer with a sword are exactly as before.
 * <p>
 * The method runs every tick and every frame for every living entity, so the test is ordered
 * from cheap to less cheap and the real work is in {@link SorcererFist}, which keeps the built
 * weapon data ready.
 * <p>
 * {@code remap = false}: the target is a class of Epic Fight, not of Minecraft, so its names are
 * never translated. The mixin is listed in {@code epicfight_sorcery.mixins.json}, which
 * {@code neoforge.mods.toml} names.
 */
@Mixin(value = LivingEntityPatch.class, remap = false)
public abstract class LivingEntityPatchMixin {

    @Inject(method = "getHoldingItemCapability", at = @At("RETURN"), cancellable = true)
    private void sorcery$bareHandMoveset(InteractionHand hand, CallbackInfoReturnable<CapabilityItem> callback) {
        if (hand != InteractionHand.MAIN_HAND || !callback.getReturnValue().isEmpty()) {
            return;
        }
        // "this" is the Epic Fight patch the method was called on. The double cast is how a mixin
        // refers to the object it is woven into.
        LivingEntityPatch<?> patch = (LivingEntityPatch<?>) (Object) this;
        if (patch.getOriginal() instanceof Player player) {
            CapabilityItem fist = SorcererFist.capabilityFor(player);
            if (fist != null) {
                callback.setReturnValue(fist);
            }
        }
    }
}
