package com.sorcery.epicfightsorcery.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.sorcery.epicfightsorcery.combat.rules.Pushes;
import java.util.function.Consumer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import yesman.epicfight.api.event.impl.VanillaEntityEventHooks;
import yesman.epicfight.world.capabilities.entitypatch.HurtableEntityPatch;

/** Epic Fight divides the push of every hit by the weight, inside the rule for damage, with no event in between ({@link Pushes}). */
@Mixin(value = VanillaEntityEventHooks.class, remap = false)
public abstract class VanillaEntityEventHooksMixin {

    @WrapOperation(method = "onCalculateDamagePre",
        at = @At(value = "INVOKE", target = "Lyesman/epicfight/world/capabilities/entitypatch/HurtableEntityPatch;getWeight()F"))
    private static float sorcery$nobodyIsTooLight(HurtableEntityPatch<?> target, Operation<Float> original, LivingEntity hit, DamageSource source, float amount,
                                                  Consumer<Float> modifiedDamage) {
        return Pushes.weightInTheHit(source, original.call(target));
    }
}
