package com.sorcery.epicfightsorcery.combat.flash;

import java.util.Arrays;

/**
 * What a player's Zone looks like on his body. He chooses it for himself on F7, and everybody near sees his choice: that is why both sides
 * know it. It changes no rule.
 * <p>
 * No Minecraft import. It travels as its place in this list, so another order needs another version of the packets
 * ({@code core/network/SorceryPayloads}).
 */
public enum ZoneLook {
    /** Black spikes out of his back. Who never chose has these. */
    SPIKES("spikes"),
    /** Black balls on a ring behind him. */
    BALLS("balls"),
    /** Tails from his hips, which fall apart from the tip on. */
    TAILS("tails"),
    /** Rings round his forearms and upper arms. */
    RINGS("rings"),
    /** Frozen bolts out of his back. */
    BOLTS("bolts");

    private final String id;

    ZoneLook(String id) {
        this.id = id;
    }

    /** The word his choice is kept under on his computer. It never changes. */
    public String id() {
        return id;
    }

    /** The look with this word, and the first one for a word that is unknown or null. */
    public static ZoneLook of(String id) {
        return Arrays.stream(values()).filter(look -> look.id.equals(id)).findFirst().orElse(SPIKES);
    }
}
