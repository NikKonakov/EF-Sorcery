package com.sorcery.epicfightsorcery.special;

/**
 * The Trickster's special out of a run in the Zone ({@link ZoneShadow}) as plain arithmetic: the moments of its three clips, when he can be seen on his way, and how
 * much of the way belongs to each tick. Plain Java without a Minecraft import, so {@code ZoneShadowRulesTest} proves it without the game.
 */
public final class ZoneShadowRules {
    private ZoneShadowRules() {}

    // Seconds in the clip of the stance.
    /** His left foot has braked the run. */
    static final float BRAKES_UNTIL = 0.440F;
    /** The fingers of the front hand are on the floor. From here to the push only the stance gets longer or shorter. */
    public static final StancePace STANCE = new StancePace(0.600F, 2.280F, 2.460F);
    /** The back leg throws him off, and the floor breaks under it. */
    static final float PUSHES_OFF = 2.360F;
    /** Nobody sees him any more. */
    public static final float GONE = STANCE.setsOut();
    /** The last picture. It is drawn on a little further, for a server that is late. */
    static final float ENDS = 2.560F;

    /** Until this moment of the clip of the ordinary leap he still runs: right after it he crouches for the jump. */
    static final float LEAP_STILL_RUNS = 0.400F;

    // Seconds in the clip of the way.
    /** For so long he is gone. The clip is longer, for the same reason. */
    public static final float IS_GONE_FOR = 0.500F;
    /** Three times on it he is there for a blink, and each time he leaves an image of himself. */
    private static final float[] SEEN_FROM = {0.085F, 0.225F, 0.375F};
    private static final float SEEN_FOR = 0.050F;

    // Seconds in the clip of the blow.
    /** The fist has come from beside the knee up into the body. */
    public static final float HITS = 0.340F;
    /** From here on it meets whoever is there. */
    static final float STRUCK = HITS - 0.030F;

    /** He never goes further in one tick; more would be a jump of the picture. */
    static final double MOST_IN_A_TICK = 1.6;

    /** On his way: can he be seen at this moment of the clip? */
    public static boolean isSeen(float time) {
        for (float from : SEEN_FROM) {
            if (time >= from && time < from + SEEN_FOR) {
                return true;
            }
        }
        return false;
    }

    /**
     * Blocks of this tick, of a way to somebody who may walk meanwhile: he is there at the end of it, and covers the same distance in every tick when nobody moves.
     *
     * @param left    blocks to where he will come out; below 0 he is nearer already
     * @param before  seconds in the clip, before this tick
     * @param now     after it
     * @param arrives seconds in the clip at which he is there
     * @param most    blocks in a tick
     */
    static double blocks(double left, float before, float now, float arrives, double most) {
        if (left <= 0.0 || before >= arrives) {
            return 0.0;
        }
        double part = now >= arrives ? 1.0 : (now - before) / (arrives - before);
        return Math.min(most, left * part);
    }
}
