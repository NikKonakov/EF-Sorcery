package com.sorcery.epicfightsorcery.combat.special;

/**
 * The Powerhouse's special in the air as plain arithmetic: which of its three ways he takes, and how fast he moves in each part of it.
 * The clips lift nobody; {@link AirDrop} moves him by these numbers, which are those the clips were drawn to. No Minecraft
 * import, so {@code AirDropRulesTest} proves them without the game.
 */
public final class AirDropRules {
    private AirDropRules() {}

    /** The three ways the special goes. */
    public enum Way {
        /** He has fallen for half a second already: he hangs, raises the elbow and drops. The deeper, the harder. */
        LONG_FALL,
        /** He is still near his jump, and somebody is close: onto his head, up again, a somersault, and the elbow. */
        STOMP,
        /** The same without anybody to jump on: he drops at once. */
        SHORT_FALL
    }

    /** Blocks fallen before the press that make a long fall: about half a second. */
    public static final float LONG_FALL = 4.0F;
    /** With less room than this above the enemy's head he does not jump on him. */
    static final double LEAST_RISE = 1.0;
    /** With less than this he has no time to turn over. */
    static final double SOMERSAULT_NEEDS = 3.0;

    /**
     * @param fallen blocks he has fallen when the key is pressed
     * @param rise   blocks he could rise from the head of whoever is close; 0 when nobody fits
     */
    public static Way way(float fallen, double rise) {
        return fallen >= LONG_FALL ? Way.LONG_FALL : rise >= LEAST_RISE ? Way.STOMP : Way.SHORT_FALL;
    }

    public static boolean turnsOver(double rise) {
        return rise >= SOMERSAULT_NEEDS;
    }

    /**
     * Blocks the elbow counts as fallen.
     *
     * @param fallen what he has really fallen, from the highest point before the press to the floor
     */
    public static float countsAsFallen(Way way, float fallen) {
        // Up there he has thrown himself: worth the shortest of the long falls.
        return way == Way.STOMP ? LONG_FALL : Math.max(0.0F, fallen);
    }

    /**
     * Blocks of a fall he pays for when the elbow is down.
     *
     * @param fallen as in {@link #countsAsFallen}: what he has jumped up from the enemy never counts
     * @param safe   blocks that never hurt whoever lands on somebody
     */
    public static float paysFor(boolean hit, float fallen, float safe) {
        return Math.max(0.0F, hit ? fallen - safe : fallen);
    }

    /**
     * The first ticks after the press: his limbs still fall and the body stops, as if he braked in the air.
     *
     * @param first     while he blends into the clip; a tick later he hangs still
     * @param fallSpeed blocks per tick downward, 0 while he still rises
     * @return blocks upward in this tick
     */
    public static double brakes(boolean first, double fallSpeed) {
        return fallSpeed > 0.0 ? -(first ? 0.30 : 0.08) * fallSpeed : first ? 0.03 : 0.02;
    }

    /** Blocks a tick in a full drop. An ordinary fall is as fast only after about thirty blocks. */
    public static final double DROPS = 1.7;
    private static final double[] FIRST_TICKS_OF_THE_DROP = {0.55, 1.15};

    /** Blocks downward in the tick that ends so many ticks after he has begun to drop. */
    public static double drops(double ticks) {
        int tick = (int) Math.ceil(ticks - 0.01);
        return tick <= 0 ? 0.0 : tick <= FIRST_TICKS_OF_THE_DROP.length ? FIRST_TICKS_OF_THE_DROP[tick - 1] : DROPS;
    }

    /** The bow of the jump onto the enemy's head, in blocks above the straight line. */
    private static final double BOW = 0.6;

    public static double bow(double share) {
        double at = clamp(share);
        return BOW * 4.0 * at * (1.0 - at);
    }

    /** How much of the way up he has made: a burst off the enemy's head, slow at the top. */
    public static double risen(double share) {
        return 1.0 - Math.pow(1.0 - clamp(share), 2.2);
    }

    /** The part of what is left of a way that belongs to this tick. */
    public static double partOf(double from, double to, double end) {
        return end - from <= 0.0001 ? 1.0 : clamp((to - from) / (end - from));
    }

    /**
     * The same, for one who is slow at first.
     *
     * @param later 1 = evenly; more = little of the way at the beginning
     */
    static double partOf(double from, double to, double end, double later) {
        return partOf(Math.pow(Math.max(0.0, from), later), Math.pow(Math.max(0.0, to), later), Math.pow(end, later));
    }

    private static double clamp(double share) {
        return Math.max(0.0, Math.min(1.0, share));
    }
}
