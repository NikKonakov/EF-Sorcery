package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import javax.annotation.Nullable;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.EntityState.StateFactor;
import yesman.epicfight.api.animation.types.LinkAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.utils.datastructure.ParameterizedHashMap;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The Powerhouse stands braced and waits for a blow. It is no attack: when nobody strikes he gets up and is free. How long he gets up depends on whether he
 * has hit somebody before: from neutral he stands open longer, and then {@code SPECIAL_OUTCOME} says "missed", as for every
 * special that came to nothing. What a blow does to him meanwhile decides {@link SpecialMoves}; its answer is a clip of its own.
 */
public class BraceAnimation extends ActionAnimation implements StandsStill {

    private final float from;
    private final float until;
    @Nullable
    private AnimationAccessor<? extends StaticAnimation> shortEntry;

    /**
     * @param from  he has set himself: from here on a blow is answered
     * @param until he lets go. How long it is from one to the other says {@code special.braceWaitSeconds}
     * @param free  he can do something else
     */
    public BraceAnimation(float blend, AnimationAccessor<? extends BraceAnimation> accessor, float from, float until, float free) {
        super(blend, free, accessor, Armatures.BIPED);
        this.from = from;
        this.until = until;
        StandsStill.staysOnTheSpot(this);
        // While he sets himself he may still choose which side is his front.
        this.stateSpectrumBlueprint.removeState(EntityState.TURNING_LOCKED);
        this.stateSpectrumBlueprint.newTimePair(from, free).addState(EntityState.TURNING_LOCKED, true);
        addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, (playing, patch, speed, before, now) ->
            playing.isLinkAnimation() ? 1.0F
                : now < until ? SpecialRules.speedOfTheWait(now, from, until, SorceryConfig.SPECIAL.braceWaitSeconds.get().floatValue())
                : SpecialTiming.outcomeOf(patch) == BlowOutcome.MISSED
                    ? SpecialRules.speedOfTheWait(now, until, free, SorceryConfig.SPECIAL.braceOpenSeconds.get().floatValue()) : 1.0F);
    }

    /** @param clip the way into the stance as it was before it was drawn, for {@link StanceEntry} */
    public BraceAnimation withShortEntry(AnimationAccessor<? extends StaticAnimation> clip) {
        this.shortEntry = clip;
        return this;
    }

    @Override
    public Pose getPoseByTime(LivingEntityPatch<?> patch, float time, float partialTicks) {
        Pose before = StanceEntry.asBefore(this, shortEntry, patch, time, partialTicks);
        return before != null ? before : super.getPoseByTime(patch, time, partialTicks);
    }

    @Override
    public ParameterizedHashMap<StateFactor<?>> getStatesMap(LivingEntityPatch<?> patch, float time) {
        return super.getStatesMap(patch, notPastItsBeginning(patch, time));
    }

    @Override
    public <T> T getState(StateFactor<T> factor, LivingEntityPatch<?> patch, float time) {
        return super.getState(factor, patch, notPastItsBeginning(patch, time));
    }

    /**
     * In the last tick of a blend Epic Fight counts the moment from which the clip goes on twice. A round of the longer wait that begins late in the clip
     * ({@link PowerhouseForms}) was past its end so, and he was free for that tick. As long as he blends, no moment after its first picture counts.
     */
    private float notPastItsBeginning(LivingEntityPatch<?> patch, float time) {
        return patch.getAnimator().getPlayerFor(null).getAnimation().get() instanceof LinkAnimation link && link.getRealAnimation().get() == this
            ? Math.min(time, link.getNextStartTime()) : time;
    }

    /** Would a blow be answered at this moment of the clip? */
    boolean isBracedAt(float time) {
        return time >= from && time < until;
    }
}
