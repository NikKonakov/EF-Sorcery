package com.sorcery.epicfightsorcery.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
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
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.particle.HitParticleType;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

/**
 * A block with bare arms has a picture of its own ({@code client/fx/BlockedBlow}), and Epic Fight's flash of two weapons would lie over it.
 * {@code GuardSkill.guard} sends that flash in its middle, with no event and before it is known whether the guard holds, so it is kept back
 * here; {@link CeGuardSkill} sends it itself when the guard breaks. Weapons and every other guard skill keep it.
 * <p>
 * Epic Fight also asks in the middle of its listener whether the blow comes from the front, and leaves the guard out when it does not. The vow of Blind Sight
 * parries what comes from behind ({@link CeGuardSkill#parriesFromBehind}).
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

    /** The number is above 0 for a blow from the front. An arrow from behind is no blow he could answer. */
    @ModifyExpressionValue(method = "lambda$onInitiate$15", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;dot(Lnet/minecraft/world/phys/Vec3;)D"))
    private double sorcery$hearsTheBlowBehindHim(double fromTheFront, @Local(argsOnly = true) SkillContainer container, @Local(argsOnly = true) TakeDamageEvent.Income event) {
        boolean parried = fromTheFront <= 0.0 && (Object) this instanceof CeGuardSkill && event.getDamageSource().isDirect()
            && CeGuardSkill.parriesFromBehind(container.getExecutor().getOriginal());
        return parried ? 1.0 : fromTheFront;
    }
}
