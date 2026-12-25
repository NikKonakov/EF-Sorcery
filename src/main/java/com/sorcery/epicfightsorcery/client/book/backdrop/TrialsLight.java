package com.sorcery.epicfightsorcery.client.book.backdrop;

/**
 * How golden the Trials page is, from 0 to 1 each. It follows what the player has done (the author's
 * wish of 2026-12-25): with every deed of a branch more gold comes in from its side, a branch that is
 * finished also lights its side of the frame, and when everything is done the whole page is gold.
 *
 * @param foot       the light at the foot of the page: the trunk of the tree
 * @param left       the light that comes in from the left
 * @param right      the light that comes in from the right
 * @param frameLeft  the light on the left side of the frame
 * @param frameRight the light on the right side of the frame
 * @param all        the light over the whole page
 */
public record TrialsLight(double foot, double left, double right, double frameLeft, double frameRight, double all) {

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
                between(this.right, other.right, way), between(this.frameLeft, other.frameLeft, way),
                between(this.frameRight, other.frameRight, way), between(this.all, other.all, way));
    }

    /** True when no part of it is weaker than in the other. The light of the frame follows the sides. */
    boolean isAtLeast(TrialsLight other) {
        return this.foot >= other.foot && this.left >= other.left && this.right >= other.right && this.all >= other.all;
    }

    private static double between(double from, double to, double way) {
        return from + (to - from) * way;
    }
}
