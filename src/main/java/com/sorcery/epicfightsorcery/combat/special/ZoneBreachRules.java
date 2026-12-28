package com.sorcery.epicfightsorcery.combat.special;

/** The moments of the Base style's special in the Zone ({@link ZoneBreach}). Plain Java without a Minecraft import. */
public final class ZoneBreachRules {
    private ZoneBreachRules() {}

    // Seconds in the clip of the stance and the run.
    /** The forearms are up before him; this part alone is played slower or faster. */
    static final float STANDS_FROM = 0.400F;
    static final float STANDS_UNTIL = 0.530F;
    /** The back leg drives him off. From here on he runs, and the forearms stop what comes from the front. */
    public static final float SETS_OUT = 0.580F;
    public static final StancePace STANCE = new StancePace(STANDS_FROM, STANDS_UNTIL, SETS_OUT);
    /** The last picture: the forearms are about to open. */
    public static final float ENDS = 1.500F;
    /** The last picture in which the blow may still take over by itself, a tick and a hair before the clip would be over. */
    public static final float STRIKES_AT_LAST = ENDS - 0.053F;
    public static final ZoneWay WAY = new ZoneWay(SETS_OUT, 6.600F);

    /** Seconds in the clip of the blow: the right fist is where it strikes. */
    public static final float HITS = 0.290F;
}
