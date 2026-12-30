package com.sorcery.epicfightsorcery.energy.focus;

/**
 * What a skill of cursed energy costs, before the balance profile has its say: a number of points and a share of the full bar.
 * <p>
 * It exists because one of the two alone is unfair once the bar has another size: with points only, a big bar would pay for an
 * escape again and again; with a share only, a big bar would buy nothing more than a small one. Most skills cost points. The few
 * that get somebody out of trouble or clear the ground round him cost both.
 *
 * @param points          cursed energy, the same for a bar of every size
 * @param shareOfCapacity what comes on top, as a share of the full bar, 0 to 1
 */
public record CeCost(float points, float shareOfCapacity) {
    /** A price in points alone. */
    public static CeCost flat(float points) {
        return new CeCost(points, 0.0F);
    }
}
