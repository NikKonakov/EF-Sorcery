package com.sorcery.epicfightsorcery.client.book.window;

/**
 * How much of the Trials page's frame burns golden, from 0 to 1 each. It follows what the player has
 * done (the author's wishes of 2026-12-25): the page itself stays a black sky, and the gold is on the
 * frame. It climbs a side with every deed of that side's branch, a finished branch sets its side on
 * fire, and when everything is done the whole frame burns.
 *
 * @param foot      the trunk of the tree: the light in the lower beam
 * @param left      how far the light has climbed the left side
 * @param right     the same on the right side
 * @param leftDone  the fire on the left side
 * @param rightDone the fire on the right side
 * @param all       the fire around the whole frame
 */
public record TrialsLight(double foot, double left, double right, double leftDone, double rightDone, double all) {

    public static final TrialsLight NONE = of(0.0, 0.0, 0.0, false);

    /**
     * The light of a player's progress.
     *
     * @param trunk how much of the trunk is done, 0 to 1; {@code left} and {@code right} the same for the side branches
     * @param all   true when no deed is left
     */
    public static TrialsLight of(double trunk, double left, double right, boolean all) {
        return new TrialsLight(trunk, left, right, left >= 1.0 ? 1.0 : 0.0, right >= 1.0 ? 1.0 : 0.0, all ? 1.0 : 0.0);
    }

    /** The light on the way from this one to another: 0 is this one, 1 the other. */
    TrialsLight towards(TrialsLight other, double way) {
        return new TrialsLight(between(this.foot, other.foot, way), between(this.left, other.left, way),
                between(this.right, other.right, way), between(this.leftDone, other.leftDone, way),
                between(this.rightDone, other.rightDone, way), between(this.all, other.all, way));
    }

    /** True when no part of it is weaker than in the other. The fire follows the sides. */
    boolean isAtLeast(TrialsLight other) {
        return this.foot >= other.foot && this.left >= other.left && this.right >= other.right && this.all >= other.all;
    }

    private static double between(double from, double to, double way) {
        return from + (to - from) * way;
    }
}
