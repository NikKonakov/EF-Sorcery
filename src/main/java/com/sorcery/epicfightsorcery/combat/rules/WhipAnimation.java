package com.sorcery.epicfightsorcery.combat.rules;

import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import javax.annotation.Nullable;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.AnimationVariables;
import yesman.epicfight.api.animation.AnimationVariables.SharedVariableKey;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.LinkAnimation;
import yesman.epicfight.api.animation.types.LongHitAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.utils.TimePairList;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Whoever a wide blow has met goes with it: his body whips the way the fist went (the author on the Powerhouse's series:
 * the blows are wide, "but no impact is felt"). It is the picture of a stun and nothing else: how long that lasts is
 * decided where every other stun's length is ({@link Stuns}), and the clip fills it ({@link StunPace}). Epic Fight's own
 * stagger can be played like this too, by whoever must not be stunned a moment longer than asked.
 * <p>
 * The number Epic Fight hands on from the server to everybody who watches is the seconds this clip should take. Below 0 it
 * goes on from where he is in it, because his stun was made longer. Everywhere else in Epic Fight that number makes the
 * blend longer, or below 0 leaves out the beginning.
 */
public final class WhipAnimation extends LongHitAnimation {

    /** Into the first picture within a tick, or the blow would be over before he moves. */
    private static final float BLEND = 0.05F;
    private static final float TICK = 0.05F;

    /** Of the last whip that began on him. Not one of Epic Fight's variables of a clip: it forgets those whenever a clip ends. */
    private static final SharedVariableKey<StunPace> PACE = AnimationVariables.unsynchShared(animator -> new StunPace(1.0F, 0.0F), true);

    private boolean stretches;
    /** Seconds of the clip in which he is folded over the fist, and the kind of blow whose impact they last; null = the clip goes on at once. */
    private float folded;
    @Nullable private HitKind waitsFor;

    /**
     * @param moves seconds in the clip until which the drawing itself moves him; 0 = only a push does. Never both: after a
     *              move of the clip's own the game takes him for somebody in the air, and a push would carry him three times as far
     */
    public WhipAnimation(AnimationAccessor<WhipAnimation> accessor, float moves) {
        super(BLEND, accessor, Armatures.BIPED);
        this.addProperty(ActionAnimationProperty.REMOVE_DELTA_MOVEMENT, false);
        this.addProperty(ActionAnimationProperty.STOP_MOVEMENT, false);
        this.addProperty(ActionAnimationProperty.MOVE_ON_LINK, false);
        this.addProperty(ActionAnimationProperty.MOVE_TIME, moves > 0.0F ? TimePairList.create(0.0F, moves) : TimePairList.create());
        this.addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, (playing, patch, speed, before, now) ->
            // The blend into it runs in real time. While Epic Fight works that blend out it asks with two different times.
            playing.isLinkAnimation() || before != now ? speed : before < this.folded ? this.folded / waits()
                : pace(patch).inOneTick(before, this.getTotalTime()) / TICK);
    }

    /**
     * For a blow with an impact of its own ({@code combat/special/HeavyImpact}): he hangs over it in the first pictures as long as the attacker's
     * clip waits, and the seconds that this clip was given count from the touch on.
     */
    public WhipAnimation waitsFolded(float seconds, HitKind kind) {
        this.folded = seconds;
        this.waitsFor = kind;
        return this;
    }

    /** Real seconds of that wait after the blend. */
    private float waits() {
        return this.waitsFor == null ? 0.0F : Math.max(TICK, SorceryConfig.HIT_STOP.impactSeconds(this.waitsFor) - StunPace.BLEND_TICKS * TICK);
    }

    private float secondsLeftAt(StunPace pace, float time) {
        return time < this.folded ? (this.folded - time) / this.folded * waits() + pace.secondsLeft(this.folded, this.getTotalTime())
            : pace.secondsLeft(time, this.getTotalTime());
    }

    /** This one plays slower in a long stun, in place of staying in its last picture: {@link StunPace#stretched}. */
    public WhipAnimation slowerInALongStun() {
        this.stretches = true;
        return this;
    }

    private StunPace pace(LivingEntityPatch<?> patch) {
        return patch.getAnimator().getVariables().getOrDefaultSharedVariable(PACE);
    }

    /** The one of these clips he is in; null = none. */
    @Nullable
    static WhipAnimation playedBy(LivingEntityPatch<?> patch) {
        return patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof WhipAnimation whip ? whip : null;
    }

    @Override
    public void setLinkAnimation(AssetAccessor<? extends DynamicAnimation> from, Pose startPose, boolean isOnSameLayer, float seconds,
                                 LivingEntityPatch<?> patch, LinkAnimation link) {
        // Asked before the clip is put on: the player still holds what he was in.
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        boolean goesOn = seconds < 0.0F && playing.getAnimation().get() == this;
        float enters = goesOn ? Math.min(playing.getElapsedTime(), this.getTotalTime() - TICK) : 0.0F;
        boolean waits = enters < this.folded;
        float left = this.getTotalTime() - Math.max(enters, this.folded);
        float lasts = Math.abs(seconds) - (waits ? (this.folded - enters) / this.folded * waits() : 0.0F);
        patch.getAnimator().getVariables().putSharedVariable(PACE, this.stretches ? StunPace.stretched(left, lasts) : StunPace.filling(left, lasts));
        super.setLinkAnimation(from, startPose, isOnSameLayer, -enters, patch, link);
    }

    /** Real seconds until this clip is over, the blend into it included. */
    float secondsLeft(LivingEntityPatch<?> patch, AnimationPlayer playing) {
        if (playing.getAnimation().get() instanceof LinkAnimation link) {
            return link.getTotalTime() - playing.getElapsedTime() + secondsLeftAt(pace(patch), link.getNextStartTime());
        }
        return secondsLeftAt(pace(patch), playing.getElapsedTime());
    }
}
