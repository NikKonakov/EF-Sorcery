package com.sorcery.epicfightsorcery.fist;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.fist.PhaseClock.Lengths;
import com.sorcery.epicfightsorcery.fist.PhaseClock.Moments;
import com.sorcery.epicfightsorcery.fist.PhaseClock.Start;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.DashAttackAnimation;
import yesman.epicfight.api.animation.types.EntityState.StateFactor;
import yesman.epicfight.api.utils.datastructure.ParameterizedHashMap;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The hit out of a sprint of a bare-hand fighting style. It closes the distance and opens no series at once
 * (the author's rule of 2026-12-24): an enemy sees it coming, and after the contact the next hit and the next
 * step wait ({@code style.sprint} in the config). A dodge and a block may follow right after the contact, as after
 * Epic Fight's own, and so may Mahito's leap when the hit has landed. Any other special waits like the next hit.
 */
public class SprintHit extends DashAttackAnimation implements PhasedClip {

    private final Start start;
    private final float stands;
    private final float next;

    /**
     * @param stands seconds in the clip at which he stands in the struck pose
     * @param next   the way back is over
     * @param strike its {@code antic} is the moment up to which the wind-up may be shown slowly, its
     *               {@code recovery} is {@link PhasedClip#opensAt}
     */
    public SprintHit(float blend, AnimationAccessor<DashAttackAnimation> accessor, float stands, float next, Phase strike) {
        super(blend, accessor, Armatures.BIPED, strike);
        this.start = Start.AT_ONCE.blendedIn(blend);
        this.stands = stands;
        this.next = next;
        PhasedClip.hold(this, strike.antic, stands, true, null);
    }

    @Override
    public PhaseClock clock(LivingEntityPatch<?> patch) {
        Phase strike = this.phases[0];
        float rest = SorceryConfig.STYLE_SPRINT_NEXT_HIT_SECONDS.get().floatValue();
        // It is the same whether it lands or not, so it is never asked what it has come to.
        return new PhaseClock(new Moments(this.start, strike.antic, strike.preDelay, strike.contact, this.stands, this.next),
            new Lengths(SorceryConfig.STYLE_SPRINT_WIND_UP_SECONDS.get().floatValue(), strike.contact - strike.preDelay, rest, rest, rest),
            BlowOutcome.HIT, SorceryConfig.STYLE_HIT_PAUSE_SECONDS.get().floatValue());
    }

    @Override
    public ParameterizedHashMap<StateFactor<?>> getStatesMap(LivingEntityPatch<?> patch, float time) {
        return super.getStatesMap(patch, clock(patch).askedAt(time, PhasedClip.opensAt(this.stands)));
    }

    @Override
    public <T> T getState(StateFactor<T> factor, LivingEntityPatch<?> patch, float time) {
        return super.getState(factor, patch, clock(patch).askedAt(time, PhasedClip.opensAt(this.stands)));
    }
}
