package com.sorcery.epicfightsorcery.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.sorcery.epicfightsorcery.energy.vow.CrushingTide;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import yesman.epicfight.skill.dodge.DodgeSkill;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * Epic Fight lets nobody dodge in water, and asks it in the middle of its conditions, with no event. Whoever keeps the vow of the Crushing Tide dodges on the
 * floor of the sea too. The other conditions stay Epic Fight's.
 */
@Mixin(value = DodgeSkill.class, remap = false)
public abstract class DodgeSkillMixin {

    @ModifyExpressionValue(method = "isExecutableState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isInWater()Z"))
    private boolean sorcery$theTideHindersHimNot(boolean isInWater, @Local(argsOnly = true) PlayerPatch<?> executor) {
        return isInWater && !CrushingTide.fightsInWater(executor.getOriginal());
    }
}
