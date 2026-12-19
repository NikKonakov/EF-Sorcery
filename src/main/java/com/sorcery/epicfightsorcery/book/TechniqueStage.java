package com.sorcery.epicfightsorcery.book;

/**
 * The Divergent Fist ladder (design doc section 7). A new Sorcerer starts at
 * {@link #NONE}: awakened, with Reinforcement, but with no technique stage yet.
 */
public enum TechniqueStage {

    NONE("none"),
    SPARK("spark"),
    CONTROL("control"),
    MASTERY("mastery"),
    MAXIMUM("maximum");

    private final String id;

    TechniqueStage(String id) {
        this.id = id;
    }

    public String id() {
        return this.id;
    }

    public String nameKey() {
        return "book.epicfight_sorcery.stage." + this.id;
    }

    public String descriptionKey() {
        return "book.epicfight_sorcery.stage." + this.id + ".desc";
    }

    /** True when the player has reached this stage or a later one. */
    public boolean reachedBy(TechniqueStage current) {
        return this != NONE && current.ordinal() >= this.ordinal();
    }
}
