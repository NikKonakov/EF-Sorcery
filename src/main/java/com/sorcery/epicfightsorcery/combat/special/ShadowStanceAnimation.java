package com.sorcery.epicfightsorcery.combat.special;

import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/** The stance of {@link ZoneShadow}. He keeps his eyes on the enemy he has picked and turns with him, wherever the player looks meanwhile. */
public final class ShadowStanceAnimation extends ZoneStanceAnimation {

    /** Degrees in a tick: an enemy who runs round him does not whirl him about. */
    private static final float MOST_IN_A_TICK = 15.0F;

    /** @param blend seconds out of the run into its first picture */
    public ShadowStanceAnimation(float blend, AnimationAccessor<? extends ShadowStanceAnimation> accessor) {
        super(blend, accessor, SpecialPhases.ZONE_SHADOW, ZoneShadowRules.STANCE, ZoneShadowRules.ENDS, () -> ZoneShadowRules.ENDS - ZoneShadowRules.GONE, 0.0F);
    }

    @Override
    float faces(PlayerPatch<?> patch) {
        LivingEntity enemy = ShadowWay.target(patch, getAccessor());
        return enemy == null ? patch.getYRot() : ZoneGlideRules.turned(patch.getYRot(), SpecialPaths.yawTo(patch.getOriginal(), enemy), MOST_IN_A_TICK);
    }
}
