package com.sorcery.epicfightsorcery.combat.fist;

import javax.annotation.Nullable;
import yesman.epicfight.api.animation.property.AnimationProperty.PlaybackSpeedModifier;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * A clip whose phases last as long as the config says: the special moves, their ending after a miss, and the
 * hit out of a sprint ({@link SprintHit}). {@link PhaseClock} works the lengths out, {@link BlowPause} holds
 * the pose. A class that implements this
 * <ol>
 *   <li>gives its (last) strike {@link #opensAt} as the moment from which the next hit may follow,</li>
 *   <li>calls {@link #hold} at the end of its constructor, and</li>
 *   <li>answers every question about its states at {@link PhaseClock#askedAt}.</li>
 * </ol>
 */
public interface PhasedClip {

    /** Seconds of the pose, on the slow clock, after which the clip itself allows everything. Only a mark for {@link PhaseClock#askedAt}. */
    float A_MOMENT = 0.5F;
    float TICK = 0.05F;

    /** Its clock for this fighter now: the config and the outcome can change while it plays. */
    PhaseClock clock(LivingEntityPatch<?> patch);

    /** Is the pose at the end that of somebody who has landed after his blow, and not the blow itself? */
    default boolean endsInALanding() {
        return false;
    }

    /** The moment in the clip from which it allows everything, for a clip that stands at {@code stands}. */
    static float opensAt(float stands) {
        return BlowPauseRules.freeAt(stands, stands + A_MOMENT);
    }

    /**
     * Puts the clock and the struck pose on a clip. Call it last.
     *
     * @param turnsUntil seconds in the clip from which the player cannot turn any more
     * @param onHisFeet  false when he sits or lies in the pose
     * @param waits      for a clip that waits for something on its way, the floor for example: is told the speed of
     *                   this clock and answers with that one or a lower one; null = it never waits
     */
    static <A extends ActionAnimation & PhasedClip> void hold(A clip, float turnsUntil, float stands, boolean onHisFeet,
                                                              @Nullable PlaybackSpeedModifier waits) {
        clip.addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, (playing, patch, speed, before, now) -> {
            // The blend into the clip runs in real time. While Epic Fight works that blend out it asks with two different times.
            if (playing.isLinkAnimation() || before != now) {
                return 1.0F;
            }
            float wanted = clip.clock(patch).speed(before, TICK);
            return waits == null ? wanted : waits.modify(playing, patch, wanted, before, now);
        });
        BlowPause.hold(clip, turnsUntil, stands, opensAt(stands), onHisFeet, patch -> clip.clock(patch).pose(clip.getTotalTime()));
    }
}
