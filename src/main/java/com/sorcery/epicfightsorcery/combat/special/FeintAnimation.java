package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.gameasset.Armatures;

/**
 * The player has broken the wind-up of Final Blow off and gets back into his stance (the author: "for some time he stays in a small
 * stagger", so whoever watches him can punish it). To its end he can only turn and look: no guard, no dodge, no blow, no step. Nothing protects
 * him, and a blow puts its own stagger in place of this clip. With the blend into it, he is open for {@code special.finalBlowFeintSeconds}.
 */
public final class FeintAnimation extends ActionAnimation {

    /** @param free he is nearly back in his stance, and a guard may come up */
    public FeintAnimation(float blend, float free, AnimationAccessor<? extends FeintAnimation> accessor) {
        super(blend, free, accessor, Armatures.BIPED);
        this.stateSpectrumBlueprint.removeState(EntityState.TURNING_LOCKED);
        addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, (playing, patch, speed, before, now) ->
            playing.isLinkAnimation() ? 1.0F : free / Math.max(0.05F, SorceryConfig.SPECIAL.finalBlowFeintSeconds.get().floatValue() - blend));
    }
}
