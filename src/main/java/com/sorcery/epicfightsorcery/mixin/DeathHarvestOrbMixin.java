package com.sorcery.epicfightsorcery.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.entity.DeathHarvestOrb;

/**
 * An orb of Epic Fight's passive skill Death Harvest flies to the player for up to two seconds
 * after a kill and then charges the skill of the weapon. It takes for granted that there is one,
 * and would stop the server if not. This mod empties that slot ({@code combat/special/SpecialSlot}), for
 * example when the kill has awakened the player. Such an orb has nothing to charge and vanishes.
 */
@Mixin(value = DeathHarvestOrb.class, remap = false)
public abstract class DeathHarvestOrbMixin {

    /** The player it flies to. Null on clients. */
    @Shadow
    private Player dest;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void sorcery$nothingToCharge(CallbackInfo callback) {
        ServerPlayerPatch patch = EpicFightCapabilities.getUnparameterizedEntityPatch(this.dest, ServerPlayerPatch.class).orElse(null);
        if (patch != null && !patch.getSkill(SkillSlots.WEAPON_INNATE).hasSkill()) {
            ((Entity) (Object) this).discard();
            callback.cancel();
        }
    }
}
