package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.fist.PhaseClock;
import com.sorcery.epicfightsorcery.fist.PhasedClip;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.EntityState.StateFactor;
import yesman.epicfight.api.utils.datastructure.ParameterizedHashMap;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** The ending of a special that met nobody, where that has a clip of its own: nothing but the endlag. */
public class MissAnimation extends ActionAnimation implements PhasedClip {

    private final SpecialTiming timing;

    /**
     * @param stands seconds in the clip at which he has caught himself and stands open
     * @param next   the way back is over
     */
    public MissAnimation(AnimationAccessor<? extends MissAnimation> accessor, SpecialPhases phases, float stands, float next) {
        super(0.0F, PhasedClip.opensAt(stands), accessor, Armatures.BIPED);
        this.timing = SpecialTiming.goesOn(phases, 0.0F, stands, next);
        PhasedClip.hold(this, 0.0F, stands, true, null);
    }

    @Override
    public PhaseClock clock(LivingEntityPatch<?> patch) {
        return timing.clock(patch);
    }

    @Override
    public ParameterizedHashMap<StateFactor<?>> getStatesMap(LivingEntityPatch<?> patch, float time) {
        return super.getStatesMap(patch, clock(patch).askedAt(time, timing.opens()));
    }

    @Override
    public <T> T getState(StateFactor<T> factor, LivingEntityPatch<?> patch, float time) {
        return super.getState(factor, patch, clock(patch).askedAt(time, timing.opens()));
    }
}
