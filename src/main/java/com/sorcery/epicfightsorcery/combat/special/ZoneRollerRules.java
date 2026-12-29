package com.sorcery.epicfightsorcery.combat.special;

/** The moments of the Powerhouse's special in the Zone ({@link ZoneRoller}) and how the heap stands before him. Plain Java without a Minecraft import. */
public final class ZoneRollerRules {
    private ZoneRollerRules() {}

    // Seconds in the clip of the stance and the run.
    /** The right foot stamps. */
    static final float STAMPS = 0.280F;
    /** He is down behind his shoulder; this part alone is played slower or faster. */
    static final float STANDS_FROM = 0.470F;
    static final float STANDS_UNTIL = 0.600F;
    /** The right leg drives him off. From here on he runs. */
    public static final float SETS_OUT = 0.660F;
    public static final StancePace STANCE = new StancePace(STANDS_FROM, STANDS_UNTIL, SETS_OUT);
    /** The last picture: the front foot is about to stop him. */
    public static final float ENDS = 1.8333F;
    /** The last picture in which the blow may still take over by itself, a tick and a hair before the clip would be over. */
    public static final float STRIKES_AT_LAST = ENDS - 0.053F;
    /** His feet come down in the run. Under each the floor cracks a little. */
    private static final float[] STEPS = {0.860F, 1.100F, 1.340F, 1.580F};
    public static final ZoneWay WAY = new ZoneWay(SETS_OUT, 6.066F);

    // Seconds in the clip of the blow.
    /** He sits back, and the heap has run on by itself. */
    static final float GATHERS = 0.297F;
    /** Both fists are where they strike. */
    public static final float HITS = 0.417F;

    /** Blocks from his middle to the first one on his shoulder, and how much further each one after him hangs. */
    private static final double FIRST = 1.0;
    private static final double EACH_NEXT = 0.15;
    private static final double FURTHEST = 1.75;
    /** So much further the heap runs when his foot has stopped him. */
    private static final double RUNS_ON = 0.35;

    /** How many of his steps have come down by this moment? */
    static int stepsUntil(float time) {
        int steps = 0;
        for (float step : STEPS) {
            steps += time >= step ? 1 : 0;
        }
        return steps;
    }

    /** Blocks ahead of him at which this one is kept. @param place in the heap, from 0 in the order in which he has met them */
    static double keptAhead(int place) {
        return Math.min(FURTHEST, FIRST + EACH_NEXT * place);
    }

    /** The same once he has stopped. @param time in the clip of the blow */
    static double runsOn(int place, float time) {
        return keptAhead(place) + RUNS_ON * Math.clamp(time / GATHERS, 0.0F, 1.0F);
    }
}
