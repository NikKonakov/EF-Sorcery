package com.sorcery.epicfightsorcery.book;

/**
 * The three paths shown on the book's Path tab (design doc section 3).
 * <p>
 * Stand-in type: step 1.2 (player data) will own the real "path" value.
 * When it lands, the book can use that type instead of this one.
 */
public enum SorceryPath {

    /** Plain Epic Fight. The default if the player never chooses. */
    HUMAN("human", true),
    /** Cursed Energy, the CE track and the technique track. */
    SORCERER("sorcerer", true),
    /** Shown on the choice screen, but locked in v0.1. */
    HEAVENLY_RESTRICTION("heavenly_restriction", false);

    private final String id;
    private final boolean playable;

    SorceryPath(String id, boolean playable) {
        this.id = id;
        this.playable = playable;
    }

    /** Lower-case name used in language keys, for example "sorcerer". */
    public String id() {
        return this.id;
    }

    /** False for a path that can be seen but not picked in this version. */
    public boolean playable() {
        return this.playable;
    }

    public String nameKey() {
        return "book.epicfight_sorcery.path." + this.id;
    }

    public String descriptionKey() {
        return "book.epicfight_sorcery.path." + this.id + ".desc";
    }
}
