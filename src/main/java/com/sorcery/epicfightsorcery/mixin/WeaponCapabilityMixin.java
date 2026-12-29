package com.sorcery.epicfightsorcery.mixin;

import com.sorcery.epicfightsorcery.combat.weapon.StyleWithWeapon;
import java.util.List;
import java.util.Map;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.WeaponCapability;

/**
 * With a weapon of his style a Sorcerer strikes the series of the style and stands in its stance ({@link StyleWithWeapon}). A weapon's
 * moves belong to the item in Epic Fight, and the item does not know who holds it; the two methods here are the ones that are told.
 */
@Mixin(value = WeaponCapability.class, remap = false)
public abstract class WeaponCapabilityMixin {

    @Inject(method = "getAutoAttackMotion", at = @At("RETURN"), cancellable = true)
    private void sorcery$seriesOfTheStyle(PlayerPatch<?> patch, CallbackInfoReturnable<List<AnimationAccessor<? extends AttackAnimation>>> callback) {
        List<AnimationAccessor<? extends AttackAnimation>> hits = callback.getReturnValue();
        List<AnimationAccessor<? extends AttackAnimation>> own = StyleWithWeapon.hits((CapabilityItem) (Object) this, patch, hits);
        if (own != hits) {
            callback.setReturnValue(own);
        }
    }

    @Inject(method = "getLivingMotionModifier", at = @At("RETURN"), cancellable = true)
    private void sorcery$stanceOfTheStyle(LivingEntityPatch<?> patch, InteractionHand hand,
                                          CallbackInfoReturnable<Map<LivingMotion, AnimationAccessor<? extends StaticAnimation>>> callback) {
        Map<LivingMotion, AnimationAccessor<? extends StaticAnimation>> motions = callback.getReturnValue();
        Map<LivingMotion, AnimationAccessor<? extends StaticAnimation>> own = StyleWithWeapon.stance(patch, motions);
        if (own != motions) {
            callback.setReturnValue(own);
        }
    }
}
