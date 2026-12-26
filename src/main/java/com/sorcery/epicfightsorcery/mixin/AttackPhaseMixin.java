package com.sorcery.epicfightsorcery.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.sorcery.epicfightsorcery.combat.LowReach;
import java.util.List;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Whom a hit box meets. Every attack of Epic Fight asks here, and there is no event before it; the mod's own attacks reach down to the
 * floor ({@link LowReach}).
 */
@Mixin(value = AttackAnimation.Phase.class, remap = false)
public abstract class AttackPhaseMixin {

    @WrapMethod(method = "getCollidingEntities")
    private List<Entity> sorcery$reachesTheFloor(LivingEntityPatch<?> patch, AttackAnimation attack, float before, float now, float attackSpeed,
                                                 Operation<List<Entity>> original) {
        return LowReach.counted(patch, attack, () -> original.call(patch, attack, before, now, attackSpeed));
    }
}
