package com.sorcery.epicfightsorcery.combat;

/**
 * How the clip of whoever was hit fills the time of his stun: at the speed it was drawn with, and then he stays in its last
 * picture until the stun is over. A stun shorter than the clip plays all of it faster. Epic Fight stretches the blend into
 * the clip in place of that, so its flinch is one stiff picture, however hard the blow.
 * <p>
 * Plain Java with no Minecraft import, so {@code StunPaceTest} can prove it without a game.
 *
 * @param speed seconds of the clip in one real second, until the last picture
 * @param stays seconds in the last picture
 */
public record StunPace(float speed, float stays) {

    private static final float TICK = 0.05F;
    /** A blend of one tick lasts two: Epic Fight moves on in the first tick past its end. */
    private static final int BLEND_TICKS = 2;
    /** What {@link #secondsAfterTheBlend} gives for one tick. Nothing is over sooner. */
    private static final float SHORTEST = 0.5F * TICK;
    /** The last tick of the clip is the picture he stays in. */
    private static final float LAST_PICTURE = TICK;

    /**
     * @param clipSeconds what of the clip is still to come
     * @param lasts       real seconds it should take
     */
    public static StunPace filling(float clipSeconds, float lasts) {
        return lasts >= clipSeconds ? new StunPace(1.0F, lasts - clipSeconds) : new StunPace(clipSeconds / Math.max(SHORTEST, lasts), 0.0F);
    }

    /**
     * The other way to fill a long stun: all of the clip, slower. For one that ends on his feet: to stay in that picture would
     * look like somebody who may walk again.
     */
    public static StunPace stretched(float clipSeconds, float lasts) {
        return new StunPace(clipSeconds / Math.max(SHORTEST, lasts), 0.0F);
    }

    /** Real seconds for a clip after a blend of one tick, so that both together take so many ticks. */
    public static float secondsAfterTheBlend(int ticks) {
        // Half a tick before the last one, so that rounding cannot move the end.
        return (Math.max(1, ticks - BLEND_TICKS) - 0.5F) * TICK;
    }

    /** What {@link #secondsAfterTheBlend} was asked for. */
    public static int ticksOf(float seconds) {
        return (int) Math.floor(seconds / TICK + 0.01F) + 1 + BLEND_TICKS;
    }

    /** Seconds of the clip that pass in the next tick, from this moment of it on. */
    public float inOneTick(float time, float clipLength) {
        float drawn = Math.max(0.0F, Math.min(speed * TICK, clipLength - LAST_PICTURE - time));
        return drawn + (TICK - drawn / speed) * lastSpeed();
    }

    /** Real seconds until the clip is over. */
    public float secondsLeft(float time, float clipLength) {
        float drawn = Math.max(0.0F, clipLength - LAST_PICTURE - time);
        return drawn / speed + (Math.max(0.0F, clipLength - time) - drawn) / lastSpeed();
    }

    private float lastSpeed() {
        return LAST_PICTURE / (LAST_PICTURE / speed + stays);
    }
}
