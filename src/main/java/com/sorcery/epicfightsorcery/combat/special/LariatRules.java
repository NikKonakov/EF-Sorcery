package com.sorcery.epicfightsorcery.combat.special;

/**
 * The Powerhouse's lariat as plain arithmetic: how high and how far he flies, and whom the arm meets on the way. The numbers are those its
 * clip was drawn to. No Minecraft import, so {@code LariatRulesTest} proves them without the game.
 */
public final class LariatRules {
    private LariatRules() {}

    /** Seconds in the clip: the arm is back and he throws himself forward; the blow begins; and the front foot is on the floor. */
    public static final float THROWS = 0.360F;
    public static final float STRIKES = 0.430F;
    public static final float LANDS = 0.600F;

    /** Blocks above the floor from which the clip is drawn, a little under the top of a jump. Higher up he waits until he has come down to it. */
    public static final double FROM = 1.15;
    /** From lower down he would land before the blow, so he is lifted up to here first, and by so much in a tick. */
    static final double LEAST = 0.90;
    static final double LIFTS = 0.30;
    /** Nothing falls faster, in blocks per tick. */
    private static final double FASTEST = 1.7;

    private static final float[] MOMENTS = {THROWS, 0.400F, 0.490F, LANDS};
    private static final double[] HEIGHTS = {1.06, 0.90, 0.42, 0.0};

    /** Where he is drawn at this moment, in blocks above the floor. Before he throws himself forward he hangs. */
    static double drawnHeight(float time) {
        return between(MOMENTS, HEIGHTS, time);
    }

    /**
     * What he rises or sinks in one tick, in blocks. It is worked out from where he is and not from where he began, so he is on the floor
     * when the foot is, on a slope too.
     *
     * @param above  blocks between his feet and the floor
     * @param before seconds in the clip a tick ago, below 0 or 0 while the body still blends into it
     * @param falls  blocks the game would let him fall in this tick
     */
    static double sinks(double above, float before, float now, double falls) {
        if (now <= THROWS) {
            return above > FROM ? -Math.min(falls, above - FROM) : Math.max(0.0, Math.min(LIFTS, LEAST - above));
        }
        if (before >= LANDS) {
            return 0.0; // He is down, and the game's gravity holds him there.
        }
        double left = drawnHeight(now) / drawnHeight(Math.max(before, THROWS));
        return Math.max(-FASTEST, above * (left - 1.0));
    }

    /** Blocks he is drawn to go from the press until the foot is on the floor. The first of them come in the wind-up already. */
    public static final double WAY = 3.6;

    /** From this many blocks away the arm meets somebody at the drawn moment: a tall one, and one so low that the arm has to come down to him. */
    private static final double DRAWN_FOR = 3.7;
    private static final double DRAWN_FOR_A_LOW_ONE = 4.1;
    private static final double LOW = 1.2;
    private static final double SHORTEST_FLIGHT = 0.25;

    private static final float[] WIND_UP_MOMENTS = {0.0F, 0.100F, 0.200F, THROWS};
    private static final double[] WIND_UP_WAY = {0.0, 0.23, 0.55, 1.09};

    /**
     * The part of the drawn way he makes when somebody is near, or he would fly past that one. After the landing he steps as drawn.
     *
     * @param blocks to that one's middle from where he is now, infinite when nobody is there
     * @param tall   how high he is, in blocks
     * @param time   seconds in the clip: what he has gone in the wind-up is behind him
     * @param flight blocks he may go when nobody is there, a setting; drawn are {@link #WAY}
     */
    static double shareOfTheFlight(double blocks, double tall, float time, double flight) {
        double left = (tall < LOW ? DRAWN_FOR_A_LOW_ONE : DRAWN_FOR) - between(WIND_UP_MOMENTS, WIND_UP_WAY, time);
        double all = flight / WAY;
        return Math.min(all, Math.max(SHORTEST_FLIGHT, blocks / left));
    }

    /** Blocks beside the line up to which somebody shortens it: the wind-up carries him so far that whoever stands near and beside him would be passed before the blow begins. */
    static final double BESIDE = 1.2;

    /** Nobody further away than this shortens his flight. @param flight see {@link #shareOfTheFlight} */
    static double looks(double flight) {
        return DRAWN_FOR_A_LOW_ONE * Math.max(1.0, flight / WAY);
    }

    private static final float[] ARM_MOMENTS = {0.450F, 0.475F, 0.500F, 0.520F, 0.540F, 0.590F};
    private static final double[] ARM_HEIGHTS = {1.50, 1.40, 1.26, 1.06, 0.85, 0.49};
    /** So far above and below the arm somebody is still met. More than an arm is thick, or whoever stands near and beside him is passed before it is down at his neck. */
    private static final double THICK = 0.5;
    /**
     * Blocks from his middle to the edge of a body, ahead and to each side. That is more than the arm: up to the fist it is 1.0, and his chest is at 0.0
     * (the lariat is hard to land). He flies 0.4 to the left of the line he aims along, so it is about as far to both sides of that line.
     */
    private static final double REACH = 1.3;
    private static final double TO_THE_RIGHT = 1.4;
    private static final double TO_THE_LEFT = -0.6;
    /** Half his own body: whoever he flies over is met too. */
    private static final double HIS_BACK = 0.3;

    /** How high the arm is over his own feet, in blocks: at the neck of whoever stands there, and at the end at his own knee. */
    static double armHeight(float time) {
        return between(ARM_MOMENTS, ARM_HEIGHTS, time);
    }

    /** How many ticks the server is behind at most, with a usual connection. */
    private static final double TICKS_BEHIND = 3.0;

    /**
     * What he still has to go when the server asks for the last time, in blocks. It sees him two or three ticks behind his own screen, more than a block at this speed, and
     * without this everybody at the end of the way would be passed through.
     *
     * @param went   blocks from where he pressed the key
     * @param step   blocks in the last tick: less in a shorter flight, and none when a wall has stopped him
     * @param flight see {@link #shareOfTheFlight}
     */
    static double stillToGo(double went, double step, double flight) {
        return Math.max(0.0, Math.min(flight - went, step * TICKS_BEHIND));
    }

    /** The corner of a wide body is further away than its side. */
    private static final double CORNER = 0.5;

    /** Nobody whose edge is further from his middle is met. @param times see {@link #meets} */
    static double furthest(double stillToGo, double times) {
        return Math.hypot(REACH * times + stillToGo, TO_THE_RIGHT * times) + CORNER;
    }

    /**
     * Is somebody in the way of the arm at this moment? Asked with the edges of his body, seen from the player's feet, in blocks.
     *
     * @param times    how many times as far as usual it meets somebody, ahead and to the sides: the setting for the size of the hit boxes
     * @param nearest  ahead, and {@code furthest}
     * @param left     to the right, negative to the left, and {@code right}
     * @param lowest   up, and {@code highest}
     */
    static boolean meets(double nearest, double furthest, double left, double right, double lowest, double highest, float time, double times) {
        double arm = armHeight(time);
        return nearest <= REACH * times && furthest >= -HIS_BACK && left <= TO_THE_RIGHT * times && right >= TO_THE_LEFT * times
            && lowest <= arm + THICK && highest >= arm - THICK;
    }

    private static double between(float[] moments, double[] values, float time) {
        for (int next = 1; next < moments.length; next++) {
            if (time < moments[next]) {
                double share = Math.max(0.0, (time - moments[next - 1]) / (moments[next] - moments[next - 1]));
                return values[next - 1] + share * (values[next] - values[next - 1]);
            }
        }
        return values[values.length - 1];
    }
}
