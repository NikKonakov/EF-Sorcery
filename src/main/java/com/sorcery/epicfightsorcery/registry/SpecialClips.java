package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.combat.special.LariatRules;
import com.sorcery.epicfightsorcery.combat.special.MissAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import java.util.ArrayList;
import java.util.List;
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

    /**
     * The clips of a blow to one side. The two sides are drawn apart, because he begins and ends in his own stance.
     *
     * @param afterADodge the drawing of the blow for the one that follows a dodge ({@code combat/special/SideAfterDodge}); null when that is the same one
     */
    public record Side(AnimationAccessor<SpecialAnimation> kick, Miss miss, @Nullable AnimationAccessor<SpecialAnimation> afterADodge) {
        public Side(AnimationAccessor<SpecialAnimation> kick, Miss miss) {
            this(kick, miss, null);
        }
    }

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
            case TWO_HAND_PUSH -> new Clips(SorcerySpecials.TWO_HAND_PUSH, SorcerySpecials.TWO_HAND_PUSH_MISS, PlainSpecials.PUSHED);
            case FLYING_KICK -> new Clips(SorcerySpecials.FLYING_KICK, SorcerySpecials.FLYING_KICK_MISS, PlainSpecials.FLYING_KICKED);
            case AXE_KICK -> new Clips(SorcerySpecials.AXE_KICK, SorcerySpecials.AXE_KICK_MISS, PlainSpecials.AXE_KICKED);
            case RETURN_BLOW -> new Clips(SorcerySpecials.RETURN_BLOW);
            case ANSWER_STANCE -> new Clips(SorcerySpecials.ANSWER_STANCE);
            case BACK_KICK -> new Clips(SorcerySpecials.backKickRight, SorcerySpecials.backKickLeft);
            case GUARD_CRASH -> new Clips(SorcerySpecials.GUARD_CRASH, SorcerySpecials.GUARD_CRASH_MISS, PlainSpecials.CRASH_MISSED);
            case FINAL_BLOW -> new Clips(SorcerySpecials.FINAL_BLOW);
            case SLIDE -> new Clips(SorcerySpecials.SLIDE, SorcerySpecials.SLIDE_MISS, StepInSpecials.SLIDE_MISSED);
            case LIVER_BLOW -> new Clips(SorcerySpecials.liverRight, SorcerySpecials.liverLeft);
            case KNEE_UP -> new Clips(SorcerySpecials.KNEE_UP, SorcerySpecials.kneeMiss, StepInSpecials.KNEED);
            case CARTWHEEL_KICK -> new Clips(SorcerySpecials.cartwheelRight, SorcerySpecials.cartwheelLeft);
            case COUNTER_BARRAGE -> new Clips(SorcerySpecials.COUNTER_STANCES.getFirst());
            case RISING_UPPERCUT -> new Clips(SorcerySpecials.RISING_UPPERCUT, SorcerySpecials.RISING_UPPERCUT_MISS, StepInSpecials.UPPERCUT_MISSED);
            case AIR_KICK -> new Clips(SorcerySpecials.AIR_KICK, SorcerySpecials.AIR_KICK_MISS, StepInSpecials.AIR_KICKED);
            case GROUND_BLOW -> new Clips(SorcerySpecials.GROUND_BLOW, SorcerySpecials.GROUND_BLOW_MISS, BracedSpecials.GROUND_BLOW_ENDS);
            case DROPKICK -> new Clips(SorcerySpecials.DROPKICK, SorcerySpecials.DROPKICK_MISS, BracedSpecials.DROPKICK_MISSED);
            case AIR_LARIAT -> new Clips(SorcerySpecials.AIR_LARIAT, SorcerySpecials.AIR_LARIAT_MISS, LariatRules.LANDS);
            case ELBOW_DROP -> new Clips(SorcerySpecials.ELBOW_DROP, SorcerySpecials.ELBOW_DROP_MISS, BracedSpecials.ELBOW_DROP_ENDS);
            case HAMMER -> new Clips(SorcerySpecials.HAMMER, SorcerySpecials.HAMMER_MISS, BracedSpecials.HAMMER_STRUCK);
            case SHOULDER_SHOVE -> new Clips(SorcerySpecials.SHOULDER_SHOVE, SorcerySpecials.SHOULDER_SHOVE_MISS, BracedSpecials.SHOVE_THROUGH);
            case SIDE_SWEEP -> new Clips(new Side(SorcerySpecials.SIDE_SWEEP_RIGHT, new Miss(SorcerySpecials.SIDE_SWEEP_RIGHT_MISS, BracedSpecials.SWEPT)),
                new Side(SorcerySpecials.SIDE_SWEEP_LEFT, new Miss(SorcerySpecials.SIDE_SWEEP_LEFT_MISS, BracedSpecials.SWEPT)));
            case BRACE_ANSWER -> new Clips(SorcerySpecials.BRACE, SorcerySpecials.BRACE_ANSWER_MISS, BracedSpecials.ANSWERED);
            case CHASE_START -> new Clips(SorcerySpecials.CHASE_START, SorcerySpecials.CHASE_MISS, FoldingSpecials.START_KICKED);
            case CHASE_FORWARD -> new Clips(SorcerySpecials.CHASE_FORWARD, SorcerySpecials.CHASE_FORWARD_MISS, FoldingSpecials.FORWARD_KICKED);
            case CHASE_UP -> new Clips(SorcerySpecials.CHASE_UP, SorcerySpecials.CHASE_UP_MISS, FoldingSpecials.UP_KICKED);
            case CHASE_STORM -> new Clips(SorcerySpecials.CHASE_STORM, SorcerySpecials.CHASE_STORM_MISS, FoldingSpecials.STORM_MISSED);
            case CHASE_DOWN -> new Clips(SorcerySpecials.CHASE_DOWN, SorcerySpecials.CHASE_DOWN_MISS, FoldingSpecials.DOWN_KICKED);
            case CHASE_ROUND -> new Clips(new Side(SorcerySpecials.CHASE_ROUND_RIGHT, new Miss(SorcerySpecials.CHASE_ROUND_RIGHT_MISS, FoldingSpecials.ROUND_KICKED)),
                new Side(SorcerySpecials.CHASE_ROUND_LEFT, new Miss(SorcerySpecials.CHASE_ROUND_LEFT_MISS, FoldingSpecials.ROUND_KICKED)));
            case CHASE_OFF -> new Clips(SorcerySpecials.CHASE_OFF);
            case CHASE_LOW -> new Clips(SorcerySpecials.CHASE_LOW, SorcerySpecials.CHASE_LOW_MISS, FoldingSpecials.LOW_SWEPT);
            case CHASE_HEADBUTT -> new Clips(SorcerySpecials.CHASE_HEADBUTT, SorcerySpecials.CHASE_HEADBUTT_MISS, FoldingSpecials.HEADBUTT_SWUNG);
            case CHASE_STOMP -> new Clips(SorcerySpecials.CHASE_STOMP, SorcerySpecials.CHASE_STOMP_MISS, FoldingSpecials.STOMP_LANDED);
            case CHASE_TOP -> new Clips(SorcerySpecials.CHASE_TOP, SorcerySpecials.CHASE_TOP_MISS, FoldingSpecials.TOP_IS_OVER);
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

    /** The drawing of its own for a blow to the side that follows a dodge; empty when the usual one only begins later. */
    public static Optional<AnimationAccessor<SpecialAnimation>> afterADodge(SpecialMove move, boolean toTheLeft) {
        Clips clips = of(move);
        return Optional.ofNullable(toTheLeft ? clips.left() : clips.right()).map(Side::afterADodge);
    }

    /**
     * How a move ends that met nobody; empty for one that has no clip of its own for that.
     *
     * @param outOfARun the Trickster's first leap was {@link SorcerySpecials#CHASE_RUN}
     */
    public static Optional<Miss> missOf(SpecialMove move, boolean toTheLeft, boolean outOfARun) {
        if (move == SpecialMove.CHASE_START && outOfARun) {
            return Optional.of(new Miss(SorcerySpecials.CHASE_RUN_MISS, FoldingSpecials.START_KICKED));
        }
        return toTheLeft ? Optional.of(sideOf(move, true).miss()) : Optional.ofNullable(of(move).miss());
    }

    /** The ending of a miss out of a run as it was before Dec 27 ({@code combat/special/RunEndings}); every other one as it is. */
    public static Miss asBefore(Miss miss) {
        AnimationAccessor<MissAnimation> before = miss.clip() == SorcerySpecials.FLYING_KICK_MISS ? SorcerySpecials.FLYING_KICK_MISS_BEFORE
            : miss.clip() == SorcerySpecials.SLIDE_MISS ? SorcerySpecials.SLIDE_MISS_BEFORE
            : miss.clip() == SorcerySpecials.DROPKICK_MISS ? SorcerySpecials.DROPKICK_MISS_BEFORE
            : miss.clip() == SorcerySpecials.CHASE_RUN_MISS ? SorcerySpecials.CHASE_RUN_MISS_BEFORE : miss.clip();
        return new Miss(before, miss.from());
    }

    // The clips a move goes on with, or has for a special case, end in a clip of their own too.

    /** The end of {@link SorcerySpecials#CHASE_RUSH} when it met nobody. */
    public static Miss missOfTheRush() {
        return new Miss(SorcerySpecials.CHASE_RUSH_MISS, FoldingSpecials.RUSH_PAST_HIM);
    }

    /** The end of {@link SorcerySpecials#DROPKICK_CHASE} when its blow met nobody. */
    public static Miss missOfTheChase() {
        return new Miss(SorcerySpecials.DROPKICK_CHASE_MISS, BracedSpecials.HAMMER_STRUCK + BracedSpecials.CHASE_TAKES_LONGER);
    }

    /** The end of {@link SorcerySpecials#CHASE_STORM_HOP} when its first two kicks met nobody. */
    public static Miss missOfTheHop() {
        return new Miss(SorcerySpecials.CHASE_STORM_MISS, FoldingSpecials.STORM_MISSED + FoldingSpecials.STORM_HOP_TAKES);
    }

    /** The end of {@link SorcerySpecials#CHASE_RUN_OVER} when he was gone, or gave way. */
    public static Miss missOfTheLeapOverThem() {
        return new Miss(SorcerySpecials.CHASE_RUN_MISS, FoldingSpecials.OVER_KICKED);
    }

    /** The end of {@link SorcerySpecials#TWO_HAND_PUSH_NEAR} when it met nobody. */
    public static Miss missOfThePushWithOneStep() {
        return new Miss(SorcerySpecials.TWO_HAND_PUSH_MISS, PlainSpecials.PUSHED_NEAR);
    }

    /** With Focus, once Base's Back Kick has met somebody: he pushes himself off and lands away from him. */
    public static AnimationAccessor<MissAnimation> awayAfterTheBackKick(boolean toTheLeft) {
        return toTheLeft ? SorcerySpecials.backKickAwayLeft : SorcerySpecials.backKickAwayRight;
    }

    /** With Focus, once the Powerhouse's sweep has passed everybody: he rakes them into one heap in front of him. */
    public static AnimationAccessor<MissAnimation> rakeAfterTheSweep(boolean toTheLeft) {
        return toTheLeft ? SorcerySpecials.sideSweepRakeLeft : SorcerySpecials.sideSweepRakeRight;
    }

    // Another drawing of a run-up for an enemy who is near.

    /**
     * Another drawing of a run-up for an enemy who is near: he gathers over one long braking step in place of running on the spot. Its moments are those of the
     * first drawing, and from the picture in which he leaves the floor on the two are the same.
     *
     * @param upTo blocks to the enemy when the blow arrives, at most
     */
    private record Near(SpecialPhases phases, float upTo, AnimationAccessor<SpecialAnimation> clip) {}

    /** Blocks to the enemy up to which there is no room for a bound before the braking step. */
    private static final float ONE_FOOT_STANDS = 3.2F;

    /** The nearest first. */
    static final List<Near> NEAR = new ArrayList<>();

    /** The drawing for that much room, if this move out of a run has one. */
    public static Optional<AnimationAccessor<SpecialAnimation>> nearOf(SpecialPhases phases, double room) {
        return NEAR.stream().filter(near -> near.phases == phases && room <= near.upTo).findFirst().map(Near::clip);
    }

    /** All of them, for the GameTests. */
    public static List<AnimationAccessor<SpecialAnimation>> nearOf(SpecialPhases phases) {
        return NEAR.stream().filter(near -> near.phases == phases).map(Near::clip).toList();
    }

    /** The two drawings of a run-up for somebody near. */
    static void near(SpecialPhases phases, float upTo, AnimationAccessor<SpecialAnimation> onOneFoot, AnimationAccessor<SpecialAnimation> outOfABound) {
        NEAR.add(new Near(phases, ONE_FOOT_STANDS, onOneFoot));
        NEAR.add(new Near(phases, upTo, outOfABound));
    }
}
