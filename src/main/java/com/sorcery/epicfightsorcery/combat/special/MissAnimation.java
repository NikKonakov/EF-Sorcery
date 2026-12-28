package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.fist.PhaseClock;
import com.sorcery.epicfightsorcery.combat.fist.PhasedClip;
import java.util.function.Function;
import javax.annotation.Nullable;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.property.AnimationProperty.PlaybackSpeedModifier;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.EntityState.StateFactor;
import yesman.epicfight.api.utils.datastructure.ParameterizedHashMap;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** The ending of a blow that met nobody, where that has a clip of its own: nothing but the endlag. For specials and for the hit out of a sprint. Also {@link StanceAnimation}. */
public class MissAnimation extends ActionAnimation implements PhasedClip {

    private final float opens;
    private final Function<LivingEntityPatch<?>, PhaseClock> clock;

    /** @param timing its struck pose is the one in which he has caught himself and stands open; the attack is over at 0 */
    public MissAnimation(AnimationAccessor<? extends MissAnimation> accessor, SpecialTiming timing) {
        this(0.0F, accessor, timing.stands(), timing.onHisFeet(), timing::clock, 0.0F, null);
    }

    /** @param waits slows the clip down where it has to wait for something, for example for the floor */
    public MissAnimation(AnimationAccessor<? extends MissAnimation> accessor, SpecialTiming timing, PlaybackSpeedModifier waits) {
        this(0.0F, accessor, timing.stands(), timing.onHisFeet(), timing::clock, 0.0F, waits);
    }

    /**
     * For a movement that comes before the blow of a special.
     *
     * @param turnsUntil seconds in the clip from which the player cannot turn any more
     */
    public MissAnimation(float blend, AnimationAccessor<? extends MissAnimation> accessor, SpecialTiming timing, float turnsUntil) {
        this(blend, accessor, timing.stands(), timing.onHisFeet(), timing::clock, turnsUntil, null);
    }

    /**
     * For a blow that is no special.
     *
     * @param stands    seconds in the clip at which he has caught himself
     * @param onHisFeet false when he sits or lies there
     * @param clock     how long it lasts for this fighter now; asked while the clip plays
     */
    public MissAnimation(AnimationAccessor<? extends MissAnimation> accessor, float stands, boolean onHisFeet, Function<LivingEntityPatch<?>, PhaseClock> clock) {
        this(0.0F, accessor, stands, onHisFeet, clock, 0.0F, null);
    }

    /**
     * @param turnsUntil seconds in the clip from which the player cannot turn any more
     * @param waits      null = never
     */
    protected MissAnimation(float blend, AnimationAccessor<? extends MissAnimation> accessor, float stands, boolean onHisFeet,
                            Function<LivingEntityPatch<?>, PhaseClock> clock, float turnsUntil, @Nullable PlaybackSpeedModifier waits) {
        super(blend, PhasedClip.opensAt(stands), accessor, Armatures.BIPED);
        this.opens = PhasedClip.opensAt(stands);
        this.clock = clock;
        PhasedClip.hold(this, turnsUntil, stands, onHisFeet, waits);
    }

    @Override
    public PhaseClock clock(LivingEntityPatch<?> patch) {
        return clock.apply(patch);
    }

    @Override
    public ParameterizedHashMap<StateFactor<?>> getStatesMap(LivingEntityPatch<?> patch, float time) {
        return super.getStatesMap(patch, clock(patch).askedAt(time, opens));
    }

    @Override
    public <T> T getState(StateFactor<T> factor, LivingEntityPatch<?> patch, float time) {
        return super.getState(factor, patch, clock(patch).askedAt(time, opens));
    }
}
