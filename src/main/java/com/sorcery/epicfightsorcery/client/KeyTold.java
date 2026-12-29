package com.sorcery.epicfightsorcery.client;

/**
 * What the server was last told about one key that is held, and for which player entity it was told: the client's half of
 * a "key down, key up" packet. Plain Java without a Minecraft import, so the player is only an object to compare.
 * <p>
 * Used by {@link SkillKeyClient}. The energy key's client ({@code client/charge/SorceryChargeClient}) keeps the same two
 * fields by hand and can move here.
 */
public final class KeyTold {
    private boolean told;
    private Object toldFor;

    /**
     * Call every client tick in a world.
     *
     * @param player the player entity of this client now
     * @param held   the key is down now
     * @return must the server be told? Yes when the key changed, and for a new player entity, which appears after joining,
     *         respawning or changing dimension: the server may remember the old state or may have forgotten it
     */
    public boolean changes(Object player, boolean held) {
        if (player == toldFor && held == told) {
            return false;
        }
        toldFor = player;
        told = held;
        return true;
    }

    /** Not in a world: the next player entity is told afresh. */
    public void forget() {
        told = false;
        toldFor = null;
    }
}
