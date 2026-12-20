package com.sorcery.epicfightsorcery.data;

import java.util.Optional;

/**
 * How far a Sorcerer has climbed the technique ladder (Divergent Fist in v0.1).
 * <p>
 * What Spark and Control do was reworded by the author on Dec 20; the rules are in
 * {@code technique/DivergentFistRules}.
 * <p>
 * The order of the constants is the order of the ladder, so {@link #isAtLeast} can compare
 * stages. Add new stages at the end of the ladder only; the saved name is {@link #id()}.
 */
public enum TechniqueStage {
    /** Awakened, but the technique has not shown itself yet. */
    NONE("none"),
    /** A fist hit that puts a full Buffer into the blow fires the technique. The whole Buffer is spent. */
    SPARK("spark"),
    /** The technique fires the same way for a part of the Buffer, so one full Buffer holds several. */
    CONTROL("control"),
    /** Not built yet; works like Control. The design doc: a shorter, cheaper technique that fits into combos. */
    MASTERY("mastery"),
    /** Not built yet; works like Control. The design doc: the delayed impact becomes a wave around the target. */
    MAXIMUM("maximum");

    private final String id;

    TechniqueStage(String id) {
        this.id = id;
    }

    /** The saved name, for example {@code "control"}. */
    public String id() {
        return id;
    }

    /** True when this stage is {@code other} or a later one. */
    public boolean isAtLeast(TechniqueStage other) {
        return ordinal() >= other.ordinal();
    }

    /** Finds a stage by its saved name. Empty when the name is unknown. */
    public static Optional<TechniqueStage> byId(String id) {
        for (TechniqueStage stage : values()) {
            if (stage.id.equals(id)) {
                return Optional.of(stage);
            }
        }
        return Optional.empty();
    }
}
