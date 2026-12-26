package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.special.LariatRules;
import com.sorcery.epicfightsorcery.special.MissAnimation;
import com.sorcery.epicfightsorcery.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import java.util.Optional;
import javax.annotation.Nullable;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.StaticAnimation;

/**
 * Which clips a special move has: one line for each move in {@link #of}. The clips themselves are registered in
 * {@link SorcerySpecials}; what else belongs to a move alone, its phases and blows, stands in {@link SpecialMove}.
 */
public final class SpecialClips {
    private SpecialClips() {}

    /**
     * The ending of a move that met nobody.
     *
     * @param from seconds in the move's clip: its attack is over, and with nobody hit this clip goes on from there
     */
    public record Miss(AnimationAccessor<MissAnimation> clip, float from) {}

    /** The clips of a blow to one side. The two sides are drawn apart, because he begins and ends in his own stance. */
    public record Side(AnimationAccessor<SpecialAnimation> kick, Miss miss) {}

    /**
     * The clips of a move.
     *
     * @param first the clip it begins with; of two for two sides the one for the right side
     * @param miss  how the first one ends when it met nobody; null for a move without a clip of its own for that: he stands
     *              in the pose of the blow then
     * @param right the clips for the right side; null, like {@code left}, for a move that has only one side
     */
    private record Clips(AnimationAccessor<? extends StaticAnimation> first, @Nullable Miss miss, @Nullable Side right, @Nullable Side left) {
        private Clips(AnimationAccessor<? extends StaticAnimation> only) {
            this(only, null, null, null);
        }

        private Clips(AnimationAccessor<? extends StaticAnimation> first, AnimationAccessor<MissAnimation> miss, float from) {
            this(first, new Miss(miss, from), null, null);
        }

        private Clips(Side right, Side left) {
            this(right.kick(), right.miss(), right, left);
        }
    }

    private static Clips of(SpecialMove move) {
        return switch (move) {
            case TWO_HAND_PUSH -> new Clips(SorcerySpecials.TWO_HAND_PUSH, SorcerySpecials.TWO_HAND_PUSH_MISS, SorcerySpecials.PUSHED);
            case FLYING_KICK -> new Clips(SorcerySpecials.FLYING_KICK, SorcerySpecials.FLYING_KICK_MISS, SorcerySpecials.FLYING_KICKED);
            case AXE_KICK -> new Clips(SorcerySpecials.AXE_KICK, SorcerySpecials.AXE_KICK_MISS, SorcerySpecials.AXE_KICKED);
            case RETURN_BLOW -> new Clips(SorcerySpecials.RETURN_BLOW);
            case BACK_KICK -> new Clips(SorcerySpecials.backKickRight, SorcerySpecials.backKickLeft);
            case GUARD_CRASH -> new Clips(SorcerySpecials.GUARD_CRASH, SorcerySpecials.GUARD_CRASH_MISS, SorcerySpecials.CRASH_MISSED);
            case FINAL_BLOW -> new Clips(SorcerySpecials.FINAL_BLOW);
            case SLIDE -> new Clips(SorcerySpecials.SLIDE, SorcerySpecials.SLIDE_MISS, SorcerySpecials.SLIDE_MISSED);
            case LIVER_BLOW -> new Clips(SorcerySpecials.liverRight, SorcerySpecials.liverLeft);
            case KNEE_UP -> new Clips(SorcerySpecials.KNEE_UP, SorcerySpecials.kneeMiss, SorcerySpecials.KNEED);
            case CARTWHEEL_KICK -> new Clips(SorcerySpecials.cartwheelRight, SorcerySpecials.cartwheelLeft);
            case COUNTER_BARRAGE -> new Clips(SorcerySpecials.COUNTER_STANCES.getFirst());
            case RISING_UPPERCUT -> new Clips(SorcerySpecials.RISING_UPPERCUT, SorcerySpecials.RISING_UPPERCUT_MISS, SorcerySpecials.UPPERCUT_MISSED);
            case AIR_KICK -> new Clips(SorcerySpecials.AIR_KICK, SorcerySpecials.AIR_KICK_MISS, SorcerySpecials.AIR_KICKED);
            case GROUND_BLOW -> new Clips(SorcerySpecials.GROUND_BLOW, SorcerySpecials.GROUND_BLOW_MISS, SorcerySpecials.GROUND_BLOW_ENDS);
            case DROPKICK -> new Clips(SorcerySpecials.DROPKICK, SorcerySpecials.DROPKICK_MISS, SorcerySpecials.DROPKICK_MISSED);
            case AIR_LARIAT -> new Clips(SorcerySpecials.AIR_LARIAT, SorcerySpecials.AIR_LARIAT_MISS, LariatRules.LANDS);
            case ELBOW_DROP -> new Clips(SorcerySpecials.ELBOW_DROP, SorcerySpecials.ELBOW_DROP_MISS, SorcerySpecials.ELBOW_DROP_ENDS);
            case HAMMER -> new Clips(SorcerySpecials.HAMMER, SorcerySpecials.HAMMER_MISS, SorcerySpecials.HAMMER_STRUCK);
            case SHOULDER_SHOVE -> new Clips(SorcerySpecials.SHOULDER_SHOVE, SorcerySpecials.SHOULDER_SHOVE_MISS, SorcerySpecials.SHOVE_THROUGH);
            case SIDE_SWEEP -> new Clips(new Side(SorcerySpecials.SIDE_SWEEP_RIGHT, new Miss(SorcerySpecials.SIDE_SWEEP_RIGHT_MISS, SorcerySpecials.SWEPT)),
                new Side(SorcerySpecials.SIDE_SWEEP_LEFT, new Miss(SorcerySpecials.SIDE_SWEEP_LEFT_MISS, SorcerySpecials.SWEPT)));
            case BRACE_ANSWER -> new Clips(SorcerySpecials.BRACE, SorcerySpecials.BRACE_ANSWER_MISS, SorcerySpecials.ANSWERED);
            case CHASE_START -> new Clips(SorcerySpecials.CHASE_START, SorcerySpecials.CHASE_MISS, SorcerySpecials.START_KICKED);
            case CHASE_FORWARD -> new Clips(SorcerySpecials.CHASE_FORWARD, SorcerySpecials.CHASE_FORWARD_MISS, SorcerySpecials.FORWARD_KICKED);
            case CHASE_UP -> new Clips(SorcerySpecials.CHASE_UP, SorcerySpecials.CHASE_UP_MISS, SorcerySpecials.UP_KICKED);
            case CHASE_STORM -> new Clips(SorcerySpecials.CHASE_STORM, SorcerySpecials.CHASE_STORM_MISS, SorcerySpecials.STORM_MISSED);
            case CHASE_DOWN -> new Clips(SorcerySpecials.CHASE_DOWN, SorcerySpecials.CHASE_DOWN_MISS, SorcerySpecials.DOWN_KICKED);
            case CHASE_ROUND -> new Clips(new Side(SorcerySpecials.CHASE_ROUND_RIGHT, new Miss(SorcerySpecials.CHASE_ROUND_RIGHT_MISS, SorcerySpecials.ROUND_KICKED)),
                new Side(SorcerySpecials.CHASE_ROUND_LEFT, new Miss(SorcerySpecials.CHASE_ROUND_LEFT_MISS, SorcerySpecials.ROUND_KICKED)));
            case CHASE_OFF -> new Clips(SorcerySpecials.CHASE_OFF);
            case CHASE_LOW -> new Clips(SorcerySpecials.CHASE_LOW, SorcerySpecials.CHASE_LOW_MISS, SorcerySpecials.LOW_SWEPT);
            case CHASE_HEADBUTT -> new Clips(SorcerySpecials.CHASE_HEADBUTT, SorcerySpecials.CHASE_HEADBUTT_MISS, SorcerySpecials.HEADBUTT_SWUNG);
            case CHASE_STOMP -> new Clips(SorcerySpecials.CHASE_STOMP, SorcerySpecials.CHASE_STOMP_MISS, SorcerySpecials.STOMP_LANDED);
            case CHASE_TOP -> new Clips(SorcerySpecials.CHASE_TOP, SorcerySpecials.CHASE_TOP_MISS, SorcerySpecials.TOP_IS_OVER);
        };
    }

    /** The clip a move begins with. Of two for two sides it is the one for the right side. */
    public static AnimationAccessor<? extends StaticAnimation> firstOf(SpecialMove move) {
        return of(move).first();
    }

    /** The clip for the left side; empty for a move that has only one. */
    public static Optional<AnimationAccessor<SpecialAnimation>> leftOf(SpecialMove move) {
        return Optional.ofNullable(of(move).left()).map(Side::kick);
    }

    /** The clips of a move that has two sides, for one of them. */
    public static Side sideOf(SpecialMove move, boolean toTheLeft) {
        Clips clips = of(move);
        return Optional.ofNullable(toTheLeft ? clips.left() : clips.right()).orElseThrow();
    }

    /**
     * How a move ends that met nobody; empty for one that has no clip of its own for that.
     *
     * @param outOfARun Mahito's first leap was {@link SorcerySpecials#CHASE_RUN}
     */
    public static Optional<Miss> missOf(SpecialMove move, boolean toTheLeft, boolean outOfARun) {
        if (move == SpecialMove.CHASE_START && outOfARun) {
            return Optional.of(new Miss(SorcerySpecials.CHASE_RUN_MISS, SorcerySpecials.START_KICKED));
        }
        return toTheLeft ? Optional.of(sideOf(move, true).miss()) : Optional.ofNullable(of(move).miss());
    }

    // The clips a move goes on with, or has for a special case, end in a clip of their own too.

    /** The end of {@link SorcerySpecials#CHASE_RUSH} when it met nobody. */
    public static Miss missOfTheRush() {
        return new Miss(SorcerySpecials.CHASE_RUSH_MISS, SorcerySpecials.RUSH_PAST_HIM);
    }

    /** The end of {@link SorcerySpecials#DROPKICK_CHASE} when its blow met nobody. */
    public static Miss missOfTheChase() {
        return new Miss(SorcerySpecials.DROPKICK_CHASE_MISS, SorcerySpecials.HAMMER_STRUCK + SorcerySpecials.CHASE_TAKES_LONGER);
    }

    /** The end of {@link SorcerySpecials#CHASE_STORM_HOP} when its first two kicks met nobody. */
    public static Miss missOfTheHop() {
        return new Miss(SorcerySpecials.CHASE_STORM_MISS, SorcerySpecials.STORM_MISSED + SorcerySpecials.STORM_HOP_TAKES);
    }

    /** The end of {@link SorcerySpecials#TWO_HAND_PUSH_NEAR} when it met nobody. */
    public static Miss missOfThePushWithOneStep() {
        return new Miss(SorcerySpecials.TWO_HAND_PUSH_MISS, SorcerySpecials.PUSHED_NEAR);
    }
}
