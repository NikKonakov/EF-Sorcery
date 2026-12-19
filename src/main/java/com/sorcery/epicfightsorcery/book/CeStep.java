package com.sorcery.epicfightsorcery.book;

/**
 * The four shared steps of the CE track, in the order the book lists them
 * (design doc section 5). Each step opens with one feat, so any mix of open
 * and locked steps is possible.
 */
public enum CeStep {

    REINFORCEMENT("reinforcement"),
    CE_GUARD("ce_guard"),
    CE_RUSH("ce_rush"),
    BLACK_FLASH("black_flash");

    private final String id;

    CeStep(String id) {
        this.id = id;
    }

    public String id() {
        return this.id;
    }

    public String nameKey() {
        return "book.epicfight_sorcery.ce_step." + this.id;
    }

    public String descriptionKey() {
        return "book.epicfight_sorcery.ce_step." + this.id + ".desc";
    }
}
