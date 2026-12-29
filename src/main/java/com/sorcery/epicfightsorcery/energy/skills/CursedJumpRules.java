package com.sorcery.epicfightsorcery.energy.skills;

/**
 * The numbers of the cursed jump ({@link CursedJump}): how much of a full charge he has, what it costs and how fast he leaves the ground. A charge is
 * 0 for the shortest one and 1 for the full one. Plain Java, no Minecraft.
 */
public final class CursedJumpRules {
    private CursedJumpRules() {}

    /** What the game takes from the speed of a body in the air in each tick, and what it leaves of the rest. */
    private static final double GRAVITY = 0.08;
    private static final double DRAG = 0.98;
    /** The client takes no more, in blocks a tick, and it is enough for any height the config allows. */
    private static final double FASTEST = 3.9;
    private static final int STEPS = 40;
    /** The deep push of the shortest jump and of the full one: how loud, and at which pitch. */
    private static final double QUIETEST_PUSH = 0.3;
    private static final double HIGHEST_PUSH = 1.25;
    private static final double LOWEST_PUSH = 0.8;
    /** How high a plain jump goes. */
    static final double PLAIN_JUMP = 1.25;

    /**
     * @param seconds since he began to go down into the crouch
     * @param sinks   seconds he takes for that; the charge counts from then on
     */
    public static double charge(double seconds, double sinks, double fullSeconds) {
        double counted = seconds - sinks;
        return counted < 0.0 ? 0.0 : fullSeconds <= 0.0 ? 1.0 : Math.min(1.0, counted / fullSeconds);
    }

    /** What this charge costs, as a share of the price of a full one. @param least the share the shortest jump costs */
    public static double priceTimes(double charge, double least) {
        return least + (1.0 - least) * charge;
    }

    /**
     * The biggest charge the bar can pay.
     *
     * @param prices how many full charges the bar holds
     * @return below 0 when it does not hold the shortest one
     */
    public static double payable(double prices, double least) {
        return prices < least ? -1.0 : prices >= 1.0 || least >= 1.0 ? 1.0 : (prices - least) / (1.0 - least);
    }

    /** How high he comes, in blocks. A lowest one set above the highest counts for both: a longer charge never takes him less high. */
    public static double height(double charge, double lowest, double highest) {
        return lowest + Math.max(0.0, highest - lowest) * charge;
    }

    /**
     * How much of a fall counts when the height the jump gave him does not hurt: as much as he lands below the place he jumped from. Whoever something else has
     * thrown higher pays for that part too.
     *
     * @param fallen   blocks from the highest point to where he lands
     * @param jumpedUp blocks the jump gave him
     * @param below    blocks from the place he jumped from down to where he lands; less than 0 when he lands above it
     */
    public static double fallThatCounts(double fallen, double jumpedUp, double below) {
        return Math.clamp(Math.max(below, fallen - jumpedUp), 0.0, Math.max(0.0, fallen));
    }

    /** With this speed straight up, in blocks a tick, a body comes so high. */
    public static double speedFor(double height) {
        double slow = 0.0;
        double fast = FASTEST;
        for (int step = 0; step < STEPS; step++) {
            double middle = (slow + fast) / 2.0;
            if (heightOf(middle) < height) {
                slow = middle;
            } else {
                fast = middle;
            }
        }
        return fast;
    }

    /**
     * How loud the deep push under the jump's burst is, of 1 (the author: the sound should show the charge, "a full charge sounds more bassy,
     * a smaller one less"). The shortest jump has a little of it too: he wanted a little more bass in the jump as it was.
     */
    public static float pushVolume(double charge) {
        return (float) (QUIETEST_PUSH + (1.0 - QUIETEST_PUSH) * Math.clamp(charge, 0.0, 1.0));
    }

    /** The pitch the game plays that push at: the fuller the charge, the lower. */
    public static float pushPitch(double charge) {
        return (float) (HIGHEST_PUSH + (LOWEST_PUSH - HIGHEST_PUSH) * Math.clamp(charge, 0.0, 1.0));
    }

    /** What is left of a speed straight up, or down, one tick later. */
    static double nextTick(double speed) {
        return (speed - GRAVITY) * DRAG;
    }

    /** With this speed straight up, in blocks a tick, a body still comes so many blocks higher. */
    static double heightOf(double speed) {
        double height = 0.0;
        for (double up = speed; up > 0.0; up = nextTick(up)) {
            height += up;
        }
        return height;
    }
}
