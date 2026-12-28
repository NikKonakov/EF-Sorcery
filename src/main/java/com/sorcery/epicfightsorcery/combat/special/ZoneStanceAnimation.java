package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.combat.fist.PhaseClock.Lengths;
import com.sorcery.epicfightsorcery.combat.fist.PhaseClock.Moments;
import com.sorcery.epicfightsorcery.combat.fist.PhaseClock.Start;
import com.sorcery.epicfightsorcery.combat.fist.PhaseClock;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.function.Supplier;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * The clip in which he stands and charges before a special of the Zone ({@link ZoneForm}). Only the stance itself is played slower or faster, so that he sets out when
 * the setting says ({@link StancePace}). It has no end of its own: before its last picture the next clip takes over. While the player's look may not turn him, every
 * side turns his body by itself.
 */
public abstract class ZoneStanceAnimation extends MissAnimation {

    /** Nothing comes after it, and a clip needs these moments in order. */
    private static final float A_HAIR = 0.001F;

    private final float turnsHimselfFrom;

    /**
     * @param blend            seconds out of the run into its first picture
     * @param attack           seconds from the moment he sets out to the last picture
     * @param turnsHimselfFrom until this moment he turns with the player, as in every wind-up
     */
    ZoneStanceAnimation(float blend, AnimationAccessor<? extends ZoneStanceAnimation> accessor, SpecialPhases phases, StancePace pace, float ends, Supplier<Float> attack,
                        float turnsHimselfFrom) {
        super(blend, accessor, ends - A_HAIR, false, patch -> clock(blend, pace, ends, attack.get()), turnsHimselfFrom,
            (playing, patch, wanted, before, now) -> before < pace.setsOut()
                ? pace.speed(before, TICK, pace.stands(SorceryConfig.SPECIAL.lengths(phases).windUp(), drawnWindUp(blend, pace))) : wanted);
        this.turnsHimselfFrom = turnsHimselfFrom;
        // Third person: without it the camera does not take the player's look along while his body may not turn.
        newTimePair(turnsHimselfFrom, ends).addState(EntityState.LOOK_TARGET, true);
    }

    private static Start start(float blend) {
        return Start.AT_ONCE.blendedIn(blend);
    }

    /** Seconds from the press until he sets out, as drawn. */
    private static float drawnWindUp(float blend, StancePace pace) {
        return start(blend).lasts() + pace.setsOut() - start(blend).enters();
    }

    /** The wind-up as drawn, because only a part of it is stretched, and the rest as long as asked for. */
    private static PhaseClock clock(float blend, StancePace pace, float ends, float attack) {
        return new PhaseClock(new Moments(start(blend), pace.setsOut(), pace.setsOut(), ends - 2.0F * A_HAIR, ends - A_HAIR, ends),
            new Lengths(drawnWindUp(blend, pace), attack, 0.0F, 0.0F, 0.0F), BlowOutcome.MISSED, 0.0F);
    }

    /** The yaw of his body in this tick, in degrees, before the way of this tick. */
    abstract float faces(PlayerPatch<?> patch);

    @Override
    public void tick(LivingEntityPatch<?> patch) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(getAccessor());
        if (patch instanceof PlayerPatch<?> player && !playing.getAnimation().get().isLinkAnimation() && playing.getElapsedTime() >= turnsHimselfFrom) {
            player.setModelYRot(faces(player), false);
        }
        super.tick(patch);
    }
}
