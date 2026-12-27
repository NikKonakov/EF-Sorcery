package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.fist.PhaseClock;
import com.sorcery.epicfightsorcery.fist.PhaseClock.Lengths;
import com.sorcery.epicfightsorcery.fist.PhaseClock.Moments;
import com.sorcery.epicfightsorcery.fist.PhaseClock.Start;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * The stance and the glide of {@link ZoneGlide}. Up to the burst he turns with the player as in every wind-up. From then on his body turns to where the player
 * looks, but only by so many degrees a tick ({@code strengthened.glideTurnsDegrees}), and his way goes where the body faces. It has no end of its own: before its
 * last picture the blow takes over.
 */
public final class GlideAnimation extends MissAnimation {

    /** Nothing comes after it, and a clip needs these moments in order. */
    private static final float A_HAIR = 0.001F;

    /** @param blend seconds out of the run into its first picture */
    public GlideAnimation(float blend, AnimationAccessor<? extends GlideAnimation> accessor) {
        super(blend, accessor, ZoneGlideRules.ENDS - A_HAIR, false, patch -> clock(blend), ZoneGlideRules.BURSTS,
            (playing, patch, wanted, before, now) -> before < ZoneGlideRules.BURSTS ? ZoneGlideRules.speed(before, TICK, stands(blend)) : wanted);
        // Third person: without it the camera does not take the player's look along while his body may not turn.
        newTimePair(ZoneGlideRules.BURSTS, ZoneGlideRules.ENDS).addState(EntityState.LOOK_TARGET, true);
    }

    private static Start start(float blend) {
        return Start.AT_ONCE.blendedIn(blend);
    }

    /** Seconds from the press to the burst, as drawn. */
    private static float drawnWindUp(float blend) {
        return start(blend).lasts() + ZoneGlideRules.BURSTS - start(blend).enters();
    }

    private static float stands(float blend) {
        return ZoneGlideRules.stands(SorceryConfig.SPECIAL.lengths(SpecialPhases.ZONE_GLIDE).windUp(), drawnWindUp(blend));
    }

    /** The wind-up as drawn, because only a part of it is stretched, and the glide as long as set. */
    private static PhaseClock clock(float blend) {
        float ends = ZoneGlideRules.ENDS;
        return new PhaseClock(new Moments(start(blend), ZoneGlideRules.BURSTS, ZoneGlideRules.BURSTS, ends - 2.0F * A_HAIR, ends - A_HAIR, ends),
            new Lengths(drawnWindUp(blend), SorceryConfig.SPECIAL.lengths(SpecialPhases.ZONE_GLIDE).attack(), 0.0F, 0.0F, 0.0F), BlowOutcome.MISSED, 0.0F);
    }

    /** Every side turns him by itself, before the way of this tick. */
    @Override
    public void tick(LivingEntityPatch<?> patch) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(getAccessor());
        if (patch instanceof PlayerPatch<?> player && !playing.getAnimation().get().isLinkAnimation() && playing.getElapsedTime() >= ZoneGlideRules.BURSTS) {
            player.setModelYRot(ZoneGlideRules.turned(player.getYRot(), player.getOriginal().getYRot(), SorceryConfig.STRENGTHENED.glideTurnsDegrees.get().floatValue()), false);
        }
        super.tick(patch);
    }
}
