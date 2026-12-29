package com.sorcery.epicfightsorcery.combat.special;

/**
 * Finds the tick in which a fighter comes down again after a special has lifted him, from how high his body is above the floor. No clip
 * says when that is: some draw the leap, others lift the player himself, and the freeze of a hit moves all of it.
 * <p>
 * Plain Java without a Minecraft import. One for each special, kept by its {@link SpecialCast}.
 */
final class ComesDown {

    /** What met the floor in this tick. */
    enum With { NOTHING, FEET, BODY }

    /** Blocks above the floor from which on he is in the air. A step or a deep lunge lifts no foot so high while the other one is up too. */
    private static final double ALOFT = 0.35;
    /** So near the floor he is down. The drawn feet are seldom exactly on it. */
    private static final double DOWN = 0.12;
    /** Ticks he has to be in the air: a shorter hop makes no sound anybody would miss. */
    private static final int A_LEAP = 3;
    /** Half a body, from its middle line to the back. */
    private static final double HALF_A_BODY = 0.12;
    /** With the middle of his body this low he lies or sits. In the deepest crouch any clip lands in, it is higher. */
    private static final double LIES = 0.45;

    private int ticksAloft;

    /**
     * Once a tick.
     *
     * @param foot  blocks from the floor to the lower foot
     * @param trunk blocks from the floor to the lowest of hips, chest and head
     */
    With tick(double foot, double trunk) {
        double lowest = Math.min(foot, trunk - HALF_A_BODY);
        if (lowest > ALOFT) {
            ticksAloft++;
            return With.NOTHING;
        }
        if (lowest >= DOWN) {
            return With.NOTHING;
        }
        boolean leapt = ticksAloft >= A_LEAP;
        ticksAloft = 0;
        return !leapt ? With.NOTHING : trunk < LIES ? With.BODY : With.FEET;
    }
}
