package com.sorcery.epicfightsorcery.stance;

/**
 * When a player stands in the Divergent Fist fighting stance. Plain Java, no game classes, so it
 * can be tested without a running game. {@code client/SorcererStance} asks it every tick.
 */
public final class StanceRules {
    private StanceRules() {}

    /**
     * @param sorcerer      the player is on the Sorcerer path
     * @param battleMode    Epic Fight's battle mode is on (the R key)
     * @param emptyMainHand nothing is held in the main hand
     * @param standingStill Epic Fight would play its plain standing idle right now: on the ground,
     *                      not moving, not crouching, not in an attack or another action
     * @return true if the fighting stance replaces the plain idle
     */
    public static boolean takesStance(boolean sorcerer, boolean battleMode, boolean emptyMainHand, boolean standingStill) {
        return sorcerer && battleMode && emptyMainHand && standingStill;
    }
}
