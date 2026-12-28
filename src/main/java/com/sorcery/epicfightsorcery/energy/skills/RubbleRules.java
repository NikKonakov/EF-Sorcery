package com.sorcery.epicfightsorcery.energy.skills;

/** How a thrown stone flies and how wide it hits, as plain Java, so that {@code RubbleRulesTest} proves it without the game. The game side is {@link Rubble}. */
public final class RubbleRules {
    private RubbleRules() {}

    /** How fast it falls, in blocks a second, each second: as its flight was drawn. A dropped block of the game falls at 16. */
    public static final double GRAVITY = 9.0;
    /**
     * The most degrees it leaves above the line from the hands to the place. For a place out of its reach too: whoever looks a little past an enemy,
     * at the horizon, must not throw high over him.
     */
    private static final double MOST_LOFT = 12.0;
    /** Nobody is thrown at straight above him or below: the arc needs some way ahead. */
    private static final double LEAST_AHEAD = 0.5;

    /**
     * How much wider than the stone it hits, on each side (the author: the hit boxes "get a little bigger with the distance", so that a throw from far
     * is less frustrating). It grows evenly and then stays.
     *
     * @param flown  blocks since it left the hands
     * @param atHand {@code rubbleWiderAtHand}
     * @param far    {@code rubbleWiderFar}
     * @param from   {@code rubbleWidestFrom}: blocks from the hand at which it hits as wide as it ever does
     */
    public static double wider(double flown, double atHand, double far, double from) {
        double way = Double.isFinite(flown) && from > 0.0 ? Math.clamp(flown / from, 0.0, 1.0) : 0.0;
        return Math.max(0.0, atHand + (far - atHand) * way);
    }

    /**
     * How steeply it has to leave the hands to come down on a place: the lower of the two arcs that lead there, but never much
     * above the line to the place ({@link #MOST_LOFT}); then it comes down before it.
     *
     * @param ahead   blocks over the floor to the place
     * @param up      blocks the place lies higher than the hands; below 0 = lower
     * @param speed   blocks a second, above 0
     * @return degrees above level
     */
    public static double steepness(double ahead, double up, double speed) {
        double way = Math.max(LEAST_AHEAD, ahead);
        double square = speed * speed;
        double root = square * square - GRAVITY * (GRAVITY * way * way + 2.0 * up * square);
        double highest = Math.toDegrees(Math.atan2(up, way)) + MOST_LOFT;
        return root < 0.0 ? highest : Math.min(highest, Math.toDegrees(Math.atan2(square - Math.sqrt(root), GRAVITY * way)));
    }
}
