package com.sorcery.epicfightsorcery.progress.vow;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * The Ancient Vows: bargains that change how a whole fight is fought. None is bought with points of the skill tree. Each is written on a scroll that lies in the
 * structure it belongs to, and a player keeps one at a time ({@link Vows}). Plain Java: what a vow gives and takes is in {@code energy/vow/}, one class for each.
 */
public enum AncientVow {
    /** A deep reserve, and a fight that fills little. */
    STILL_CORE,
    /** Blood in place of the energy that is missing, and no healing by food in a fight. */
    ASH_AND_BLOOD,
    /** At home in the air, and light on the ground. */
    WEIGHTLESSNESS,
    /** Ears and nerves in place of eyes, and nothing that is thrown. */
    BLIND_SIGHT,
    /** A slow beginning, and more than his strength against one enemy or late in a fight. */
    OVERTIME,
    /** At home in the sea, and heavy on land. */
    CRUSHING_TIDE;

    /** Saved, and part of the names of the scroll and of the texts: it never changes. */
    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public static Optional<AncientVow> byId(String id) {
        return Arrays.stream(values()).filter(vow -> vow.id().equals(id)).findFirst();
    }

    /** The key of its name; with {@code .gift} and {@code .sacrifice} behind it, of what it gives and what it takes. */
    public String nameKey() {
        return "vow.epicfight_sorcery." + this.id();
    }
}
