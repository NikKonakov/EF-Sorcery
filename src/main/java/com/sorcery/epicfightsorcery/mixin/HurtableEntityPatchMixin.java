package com.sorcery.epicfightsorcery.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.sorcery.epicfightsorcery.energy.vow.Weightlessness;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import yesman.epicfight.world.capabilities.entitypatch.HurtableEntityPatch;

/** Epic Fight pushes whoever is hit by changing his movement at once, past the event the game has for a push. The vow of {@link Weightlessness} asks for both. */
@Mixin(value = HurtableEntityPatch.class, remap = false)
public abstract class HurtableEntityPatchMixin {

    @WrapMethod(method = "knockBackEntity")
    private void sorcery$pushesFartherWhoWeighsNothing(Vec3 from, float power, Operation<Void> pushes) {
        pushes.call(from, power * Weightlessness.pushedFarther(((HurtableEntityPatch<?>) (Object) this).getOriginal()));
    }
}
