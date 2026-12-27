package com.sorcery.epicfightsorcery.energy;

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

    /** @param seconds how long he has been charging */
    public static double charge(double seconds, double fullSeconds) {
        return fullSeconds <= 0.0 ? 1.0 : Math.clamp(seconds / fullSeconds, 0.0, 1.0);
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

    /** How high he comes, in blocks. */
    public static double height(double charge, double shortest, double highest) {
        return shortest + (highest - shortest) * charge;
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

    static double heightOf(double speed) {
        double height = 0.0;
        for (double up = speed; up > 0.0; up = (up - GRAVITY) * DRAG) {
            height += up;
        }
        return height;
    }
}
