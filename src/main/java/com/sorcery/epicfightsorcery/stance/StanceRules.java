package com.sorcery.epicfightsorcery.stance;

/**
 * When a player is shown in the Divergent Fist stance. Plain Java, no game classes, so it can be
 * tested without a running game. The stance belongs to the wind-up a Sorcerer goes through on
 * entering battle mode ({@code ce/BufferCharge.beginStance}, milestone M2); it is not the pose
 * for standing still.
 */
public final class StanceRules {
    private StanceRules() {}

    /**
     * Asked on a client every tick, for every player it draws.
     *
     * @param windingUp the server said this player is winding the battle-mode stance up
     * @param onFeet    Epic Fight would play its standing idle, its walk or its run right now.
     *                  False while crouching, swimming, falling, riding, or in an attack
     * @return true if the stance pose replaces what Epic Fight would play
     */
    public static boolean showsStance(boolean windingUp, boolean onFeet) {
        return windingUp && onFeet;
    }

    /**
     * Asked on the server every tick, for every player.
     *
     * @param windingUp   the player is winding the stance up right now
     * @param toldAsShown the clients were last told that this player is in the stance
     * @return true if the clients have to be told the new state; they hear only of changes
     */
    public static boolean mustTellClients(boolean windingUp, boolean toldAsShown) {
        return windingUp != toldAsShown;
    }
}
