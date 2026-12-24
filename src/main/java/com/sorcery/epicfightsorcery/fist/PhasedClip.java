package com.sorcery.epicfightsorcery.fist;

import yesman.epicfight.api.animation.property.AnimationProperty.PlaybackSpeedModifier;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * A clip whose phases last as long as the config says: the special moves, their ending after a miss, and the
 * hit out of a sprint ({@link SprintHit}). {@link PhaseClock} works the lengths out, {@link StruckPose} holds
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

    /** The moment in the clip from which it allows everything, for a clip that stands at {@code stands}. */
    static float opensAt(float stands) {
        return StruckPoseRules.freeAt(stands, stands + A_MOMENT);
    }

    /**
     * Puts the clock and the struck pose on a clip. Call it last.
     *
     * @param turnsUntil seconds in the clip from which the player cannot turn any more
     * @param onHisFeet  false when he sits or lies in the pose
     */
    static <A extends ActionAnimation & PhasedClip> void hold(A clip, float turnsUntil, float stands, boolean onHisFeet) {
        // A clip that waits for something on its way (the floor, for example) keeps that.
        PlaybackSpeedModifier waits = clip.getProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER).orElse(null);
        clip.addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, (playing, patch, speed, before, now) -> {
            float asked = waits == null ? 1.0F : waits.modify(playing, patch, speed, before, now);
            // The blend into the clip has a clock of its own. While Epic Fight works that blend out it asks with two different times.
            if (playing.isLinkAnimation() || before != now) {
                return 1.0F;
            }
            return asked < 1.0F ? asked : clip.clock(patch).speed(before, TICK);
        });
        StruckPose.hold(clip, turnsUntil, stands, stands + A_MOMENT, new StruckPose.Length() {
            @Override
            public float seconds(LivingEntityPatch<?> patch, float at, float next, float speed) {
                return clip.clock(patch).standSeconds();
            }

            @Override
            public float next(LivingEntityPatch<?> patch, float next) {
                return clip.clock(patch).nextForThePose();
            }

            @Override
            public boolean onHisFeet() {
                return onHisFeet;
            }
        });
    }
}
