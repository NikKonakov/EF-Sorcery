package com.sorcery.epicfightsorcery.combat.stance;

/**
 * What a fighter does when he stands still for a while. Each is one clip per fighting style
 * ({@code registry/SorceryIdleScenes}); {@link IdleClock} says when.
 */
public enum IdleScene {
    /** A habit of the style, in the guard: instead of one round of the stance. Begins and ends in the stance. */
    VARIATION_1,
    VARIATION_2,
    /** He puts the guard away and goes over into the stance of a player who is away. */
    AFK_IN,
    /** That stance. It repeats; {@link #AFK_1} and {@link #AFK_2} come now and then instead of a round of it. */
    AFK_LOOP,
    AFK_1,
    AFK_2,
    /** The guard comes back. */
    AFK_OUT;

    public boolean isVariation() {
        return this == VARIATION_1 || this == VARIATION_2;
    }

    /** Whether the clip repeats and never ends by itself. */
    public boolean isLoop() {
        return this == AFK_LOOP;
    }
}
