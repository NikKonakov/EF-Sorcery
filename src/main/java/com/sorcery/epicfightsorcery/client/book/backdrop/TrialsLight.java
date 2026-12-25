package com.sorcery.epicfightsorcery.client.book.backdrop;

/**
 * How golden the Trials page is, from 0 to 1 each. It follows what the player has done (the author's
 * wish of 2026-12-25): a branch that is finished lights its side of the page, and when everything is
 * done the whole page is gold.
 *
 * @param foot  the light at the foot of the page: the trunk of the tree
 * @param left  the light that comes in from the left
 * @param right the light that comes in from the right
 * @param all   the light over the whole page
 */
public record TrialsLight(double foot, double left, double right, double all) {

    public static final TrialsLight NONE = new TrialsLight(0.0, 0.0, 0.0, 0.0);

    /** The light on the way from this one to another: 0 is this one, 1 the other. */
    TrialsLight towards(TrialsLight other, double way) {
        return new TrialsLight(between(this.foot, other.foot, way), between(this.left, other.left, way),
                between(this.right, other.right, way), between(this.all, other.all, way));
    }

    /** True when no part of it is weaker than in the other. */
    boolean isAtLeast(TrialsLight other) {
        return this.foot >= other.foot && this.left >= other.left && this.right >= other.right && this.all >= other.all;
    }

    private static double between(double from, double to, double way) {
        return from + (to - from) * way;
    }
}
