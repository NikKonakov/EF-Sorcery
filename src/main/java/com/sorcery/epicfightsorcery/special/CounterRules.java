package com.sorcery.epicfightsorcery.special;

/**
 * The rules of Itadori's Counter Barrage as plain arithmetic: which stance he takes, and whose blow sets the answer off. No Minecraft
 * import, so {@code CounterRulesTest} proves them without the game; {@link Counter} connects them to it.
 */
public final class CounterRules {
    private CounterRules() {}

    /** Blocks between the middles of the two: whoever strikes from further away hits him. The hook gets as far as this. */
    public static final double REACH = 3.0;
    /** In the answer: up to here the slip carries him out of every other blow from close by as well. */
    public static final float SLIPS_UNTIL = 0.25F;

    /** What comes at him in the stance. */
    public enum Incoming {
        /** A blow of somebody who stands there: he slips it. */
        CLOSE_BLOW,
        /** An arrow, a bolt, something thrown. */
        SHOT,
        /** Fire, an explosion, magic, a fall, a blow over the whole floor. */
        ANYTHING_ELSE
    }

    /** Does this set the answer off? From the front half only: he does not see what comes from behind. */
    public static boolean slips(Incoming what, double blocksAway, boolean fromTheFront) {
        return what == Incoming.CLOSE_BLOW && fromTheFront && blocksAway <= REACH;
    }

    /**
     * Which stance he takes this time. All of them do the same.
     *
     * @param roll   a new random number, 0 up to but not 1
     * @param chance how often it is a rare one, 0 to 1; the rare ones share it evenly
     * @param rare   how many rare ones there are
     * @return 0 for the usual one, else the number of the rare one
     */
    public static int stance(float roll, float chance, int rare) {
        return rare > 0 && roll < chance ? 1 + Math.min(rare - 1, (int) (roll / chance * rare)) : 0;
    }
}
