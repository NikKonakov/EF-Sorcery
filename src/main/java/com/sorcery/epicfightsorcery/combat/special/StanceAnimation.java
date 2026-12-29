package com.sorcery.epicfightsorcery.combat.special;

import javax.annotation.Nullable;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * A stance that waits for the enemy's blow, and its end when none comes. It has the phases of every special: he goes into it, then it
 * listens, and then he stands open. He turns with the player as long as it listens. What it does with a blow is in {@link Counter} and {@link AnswerStance}.
 */
public final class StanceAnimation extends MissAnimation implements StandsStill {

    private final SpecialTiming timing;
    @Nullable
    private AnimationAccessor<? extends StaticAnimation> shortEntry;

    /** @param timing its attack is the part in which the stance listens */
    public StanceAnimation(float blend, AnimationAccessor<? extends StanceAnimation> accessor, SpecialTiming timing) {
        super(blend, accessor, timing.stands(), timing.onHisFeet(), timing.blendedIn(blend)::clock, timing.closes(), null);
        this.timing = timing;
        StandsStill.staysOnTheSpot(this);
    }

    /** @param clip the way into the stance as it was before it was drawn, for {@link StanceEntry} */
    public StanceAnimation withShortEntry(AnimationAccessor<? extends StaticAnimation> clip) {
        this.shortEntry = clip;
        return this;
    }

    @Override
    public Pose getPoseByTime(LivingEntityPatch<?> patch, float time, float partialTicks) {
        Pose before = StanceEntry.asBefore(this, shortEntry, patch, time, partialTicks);
        return before != null ? before : super.getPoseByTime(patch, time, partialTicks);
    }

    /** @param clipSeconds how far the clip has played, below 0 when another one plays */
    public boolean listensAt(float clipSeconds) {
        return clipSeconds >= timing.strikes() && clipSeconds < timing.closes();
    }
}
