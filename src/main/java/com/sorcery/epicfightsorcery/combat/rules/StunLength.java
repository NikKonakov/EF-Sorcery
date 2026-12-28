package com.sorcery.epicfightsorcery.combat.rules;

/**
 * Turns "this many game ticks" into the number Epic Fight wants for a stun. Its flinch is a short clip
 * after a blend into it, and the number it takes only makes the blend longer. Handed over as it is, a
 * stun would come out longer than asked by the clip and the blend.
 * <p>
 * Plain Java with no Minecraft import, so {@code StunLengthTest} can prove it without a game.
 */
public final class StunLength {
    private StunLength() {}

    private static final float TICK = 0.05F;

    /**
     * The seconds to add to the blend, so that blend and clip together take {@code ticks}. Never below 0:
     * the clip itself and one tick of blend are the shortest stun there is.
     *
     * @param blendSeconds the blend every clip has of its own
     * @param clipSeconds  the length of the clip after it
     */
    public static float extraBlend(int ticks, float blendSeconds, float clipSeconds) {
        // Epic Fight moves on in the first tick that is past the end: a clip of 0.05 s takes two ticks.
        int clipTicks = (int) Math.floor(clipSeconds / TICK + 0.01F) + 1;
        int blendTicks = Math.max(1, ticks - clipTicks);
        // Half a tick before the last one, so that rounding cannot move the end.
        return Math.max(0.0F, (blendTicks - 0.5F) * TICK - blendSeconds);
    }

    /** How many ticks a stun takes with this much extra blend. */
    public static int ticks(float extraBlend, float blendSeconds, float clipSeconds) {
        return (int) Math.floor((extraBlend + blendSeconds) / TICK + 0.01F) + 1
            + (int) Math.floor(clipSeconds / TICK + 0.01F) + 1;
    }
}
