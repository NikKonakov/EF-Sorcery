package com.sorcery.epicfightsorcery.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.LowReach;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import java.util.List;
import com.sorcery.epicfightsorcery.energy.skills.KeptShot;
import com.sorcery.epicfightsorcery.energy.skills.PhantomReach;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Whom a hit box meets. Every attack of Epic Fight asks here, and there is no event before it; the mod's own attacks reach down to the
 * floor ({@link LowReach}), and the limb of a special goes past whom he may not hurt, such as his own wolf ({@link BlowTargets}),
 * and an ordinary blow that meets nobody may grow a fist of energy ({@link PhantomReach}).
 * With an ordinary blow a shot he has caught flies off ({@link KeptShot}).
 */
@Mixin(value = AttackAnimation.Phase.class, remap = false)
public abstract class AttackPhaseMixin {

    @WrapMethod(method = "getCollidingEntities")
    private List<Entity> sorcery$reachesTheFloor(LivingEntityPatch<?> patch, AttackAnimation attack, float before, float now, float attackSpeed,
                                                 Operation<List<Entity>> original) {
        List<Entity> met = LowReach.counted(patch, attack, () -> original.call(patch, attack, before, now, attackSpeed));
        KeptShot.goesWithTheBlow(patch, attack);
        return attack instanceof SpecialAnimation && patch.getOriginal() instanceof ServerPlayer player
            ? met.stream().filter(other -> !(other instanceof LivingEntity body) || BlowTargets.mayHurt(player, body)).toList()
            : PhantomReach.reached(patch, attack, met);
    }
}
