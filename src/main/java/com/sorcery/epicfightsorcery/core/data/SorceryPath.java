package com.sorcery.epicfightsorcery.core.data;

import java.util.Optional;

/**
 * The path a player walks. Every player is {@link #HUMAN} until they choose or awaken.
 * <p>
 * Each value has a lowercase {@link #id()}. The id is what gets saved and what the
 * {@code /sorcery} command accepts, so renaming a Java constant never breaks a save.
 */
public enum SorceryPath {
    /** Plain Epic Fight. The default. */
    HUMAN("human", true),
    /** Cursed energy, the CE track and the technique track. */
    SORCERER("sorcerer", true),
    /** Shown on the choice screen in v0.1, but nobody can pick it yet. */
    HEAVENLY_RESTRICTION("heavenly_restriction", false);

    private final String id;
    private final boolean playable;

    SorceryPath(String id, boolean playable) {
        this.id = id;
        this.playable = playable;
    }

    /** The saved name, for example {@code "sorcerer"}. */
    public String id() {
        return id;
    }

    /** False for a path that is only shown as locked in this version. */
    public boolean playable() {
        return playable;
    }

    /** Finds a path by its saved name. Empty when the name is unknown. */
    public static Optional<SorceryPath> byId(String id) {
        for (SorceryPath path : values()) {
            if (path.id.equals(id)) {
                return Optional.of(path);
            }
        }
        return Optional.empty();
    }
}
