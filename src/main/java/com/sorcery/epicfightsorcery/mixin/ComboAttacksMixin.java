package com.sorcery.epicfightsorcery.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.sorcery.epicfightsorcery.combat.fist.RamFromAfar;
import com.sorcery.epicfightsorcery.combat.rules.Airborne;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.common.ComboAttacks;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Whoever was thrown off the floor by a blow strikes the next hit of the series and not the attack out of a jump
 * ({@link Airborne}). {@code ComboAttacks.executeOnServer} picks the ordinary hit and asks the player himself: not on the floor
 * means the attack in the air, sprinting the attack out of a run. There is no event between the question and the answer, so the
 * two questions are answered anew here, for a Sorcerer's bare hands only. Human, weapons and everybody who jumped are as before.
 */
@Mixin(value = ComboAttacks.class, remap = false)
public abstract class ComboAttacksMixin {

    @ModifyExpressionValue(method = "executeOnServer", at = @At(value = "INVOKE", target = "onGround()Z"))
    private boolean sorcery$thrownIsNotJumped(boolean onTheFloor, @Local(argsOnly = true) SkillContainer container) {
        return onTheFloor || sorcery$isThrown(container.getExecutor());
    }

    /**
     * In the flight he does not run either, though the game still calls him sprinting. And with somebody right in front of him the Powerhouse
     * strikes as if he stood ({@link RamFromAfar}).
     */
    @ModifyExpressionValue(method = "executeOnServer", at = @At(value = "INVOKE", target = "isSprinting()Z"))
    private boolean sorcery$strikesOutOfTheRun(boolean sprinting, @Local(argsOnly = true) SkillContainer container) {
        return sprinting && !sorcery$isThrown(container.getExecutor()) && !sorcery$isTooNear(container);
    }

    /** In the air the key gives the hit in the air, whoever is near. */
    @Unique
    private static boolean sorcery$isTooNear(SkillContainer container) {
        ServerPlayerPatch patch = container.getServerExecutor();
        return patch.getOriginal().onGround() && SpecialPress.styleInHand(patch).filter(style -> RamFromAfar.isTooNear(patch, style)).isPresent();
    }

    @Unique
    private static boolean sorcery$isThrown(PlayerPatch<?> patch) {
        return SpecialPress.styleInHand(patch).isPresent() && Airborne.isThrown(patch.getOriginal());
    }
}
