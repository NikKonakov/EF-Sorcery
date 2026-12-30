package com.sorcery.epicfightsorcery.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.sorcery.epicfightsorcery.energy.vow.AshAndBlood;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A full stomach heals with no event that says where the health comes from. The vow of {@link AshAndBlood} ends that healing alone, for the time of a fight. */
@Mixin(FoodData.class)
public abstract class FoodDataMixin {

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean sorcery$noHealingInAFight(boolean heals, @Local(argsOnly = true) Player player) {
        return heals && AshAndBlood.isHealedByFood(player);
    }
}
