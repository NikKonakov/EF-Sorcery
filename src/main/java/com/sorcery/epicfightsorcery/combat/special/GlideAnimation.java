package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * The stance and the glide of {@link ZoneGlide}. Up to the burst he turns with the player. From then on his body turns to where the player looks, but only by so many
 * degrees a tick ({@code strengthened.glideTurnsDegrees}), and his way goes where the body faces.
 */
public final class GlideAnimation extends ZoneStanceAnimation {

    /** @param blend seconds out of the run into its first picture */
    public GlideAnimation(float blend, AnimationAccessor<? extends GlideAnimation> accessor) {
        super(blend, accessor, SpecialPhases.ZONE_GLIDE, ZoneGlideRules.STANCE, ZoneGlideRules.ENDS, () -> SorceryConfig.SPECIAL.lengths(SpecialPhases.ZONE_GLIDE).attack(),
            ZoneGlideRules.BURSTS);
    }

    @Override
    float faces(PlayerPatch<?> patch) {
        return ZoneGlideRules.turned(patch.getYRot(), patch.getOriginal().getYRot(), SorceryConfig.STRENGTHENED.glideTurnsDegrees.get().floatValue());
    }
}
