package com.sorcery.epicfightsorcery.combat.special;

import net.minecraft.util.Mth;

/**
 * Keeps the player's view on an enemy whom he goes round. The mouse still counts: what it adds towards the enemy only brings the
 * view there sooner, and what it adds beyond him fades away. Whoever turns well away from the enemy wants to see something else,
 * and from then on the view is his alone. Only numbers here; {@code client/RoundCamera} asks once in every picture.
 */
public final class EyesOnHim {

    /** Seconds in which the view makes two thirds of the way that is left, and the same just before the end. */
    private static final float FOLLOWS = 0.09F;
    private static final float ARRIVES = 0.025F;
    /** So long before the end it hurries. */
    private static final float HURRIES = 0.12F;
    /** Seconds in which two thirds of what the mouse added beyond the enemy are gone. */
    private static final float FADES = 0.25F;
    /** Degrees of mouse: more than this on the side he goes to does not count, and more on the other side takes the view back. */
    private static final float ENOUGH = 45.0F;

    /** Which way the bearing of the enemy changes: 1 to the right, -1 to the left. */
    private final float way;
    private final float quickest;
    private float left = Float.NaN;
    private float mouse;
    private boolean letGo;

    /**
     * @param degrees  how far he turns on his way, with the sign of a yaw
     * @param quickest degrees a second: no quicker than this
     */
    public EyesOnHim(float degrees, float quickest) {
        this.way = Math.signum(degrees);
        this.quickest = quickest;
    }

    /** Has the player turned away from the enemy by himself? */
    public boolean hasLetGo() {
        return letGo;
    }

    /**
     * One picture.
     *
     * @param view    the yaw the player looks along now, his mouse already in it
     * @param wanted  the yaw at which the enemy is where he should be in the picture
     * @param passed  seconds since the picture before
     * @param untilEnd seconds until the view has to be there
     * @return the degrees to add to the view
     */
    public float follow(float view, float wanted, float passed, float untilEnd) {
        if (letGo) {
            return 0.0F;
        }
        if (!Float.isNaN(left)) {
            float added = Mth.wrapDegrees(view - left);
            float missing = Mth.wrapDegrees(wanted + mouse - left);
            float helps = added * missing > 0.0F ? Math.signum(added) * Math.min(Math.abs(added), Math.abs(missing)) : 0.0F;
            mouse += added - helps;
            if (mouse * way < -ENOUGH) {
                letGo = true;
                return 0.0F;
            }
            mouse = mouse * way > ENOUGH ? way * ENOUGH : mouse;
        }
        mouse *= (float) Math.exp(-passed / (untilEnd < HURRIES ? ARRIVES : FADES));
        float missing = Mth.wrapDegrees(wanted + mouse - view);
        float share = 1.0F - (float) Math.exp(-passed / (untilEnd < HURRIES ? ARRIVES : FOLLOWS));
        float step = Mth.clamp(missing * share, -quickest * passed, quickest * passed);
        left = view + step;
        return step;
    }
}
