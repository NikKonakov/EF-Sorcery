package com.sorcery.epicfightsorcery.core.data;

import java.util.Optional;

/**
 * The four steps of the cursed energy track that every Sorcerer shares.
 * <p>
 * A step is either unlocked or not; the player data keeps the unlocked ones as a set.
 * The saved name is {@link #id()}.
 */
public enum CeStep {
    /** Passive: cursed energy in the fists, more damage. Given at awakening. */
    REINFORCEMENT("reinforcement"),
    /** On an Epic Fight block, the Focus is spent to cut the damage taken. */
    CE_GUARD("ce_guard"),
    /** The dash attack with a charged Focus: longer, faster, cursed energy damage. */
    CE_RUSH("ce_rush"),
    /** The peak of the track: while the gauge is full, a delivering move that lands is a Black Flash. */
    BLACK_FLASH("black_flash");

    private final String id;

    CeStep(String id) {
        this.id = id;
    }

    /** The saved name, for example {@code "ce_guard"}. */
    public String id() {
        return id;
    }

    /** Finds a step by its saved name. Empty when the name is unknown. */
    public static Optional<CeStep> byId(String id) {
        for (CeStep step : values()) {
            if (step.id.equals(id)) {
                return Optional.of(step);
            }
        }
        return Optional.empty();
    }
}
