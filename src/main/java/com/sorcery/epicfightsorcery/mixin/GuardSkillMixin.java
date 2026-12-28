package com.sorcery.epicfightsorcery.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.sorcery.epicfightsorcery.combat.guard.BareHandGuard;
import com.sorcery.epicfightsorcery.combat.guard.CeGuardSkill;
import java.util.function.BiFunction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import yesman.epicfight.particle.HitParticleType;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

/**
 * A block with bare arms has a picture of its own ({@code client/fx/BlockedBlow}), and Epic Fight's flash of two weapons would lie over it.
 * {@code GuardSkill.guard} sends that flash in its middle, with no event and before it is known whether the guard holds, so it is kept back
 * here; {@link CeGuardSkill} sends it itself when the guard breaks. Weapons and every other guard skill keep it.
 */
@Mixin(value = GuardSkill.class, remap = false)
public abstract class GuardSkillMixin {

    @WrapWithCondition(method = "guard", at = @At(value = "INVOKE", target = "Lyesman/epicfight/particle/HitParticleType;spawnParticleWithArgument("
        + "Lnet/minecraft/server/level/ServerLevel;Ljava/util/function/BiFunction;Ljava/util/function/BiFunction;"
        + "Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V"))
    private boolean sorcery$armsMakeNoFlash(HitParticleType flash, ServerLevel level, BiFunction<Entity, Entity, Vector3d> place, BiFunction<Entity, Entity, Vector3d> argument,
                                            Entity player, Entity offender, @Local(argsOnly = true) CapabilityItem item) {
        return !((Object) this instanceof CeGuardSkill) || !BareHandGuard.blocksWithArms(item);
    }
}
