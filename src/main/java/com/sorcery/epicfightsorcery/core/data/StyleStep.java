package com.sorcery.epicfightsorcery.core.data;

import java.util.Optional;

/**
 * How well a Sorcerer knows the bare-hand fighting style: the steps of the style ladder
 * (build plan {@code docs/archive/divergent-fist-v0.1.md}, block 2).
 * <p>
 * Every Sorcerer starts at Lag, and every move works from Lag. A higher step splits one full
 * Focus into more second impacts and is earned in a fight; the rules are in
 * {@code combat/fist/StyleLadderRules}. The progress is one for all four fighting styles. The step after Mastery is of another kind: nothing
 * is counted toward it, and the book keeps its name to itself until it is open ({@code combat/flash/FlashStep}).
 * <p>
 * This is not the technique ladder. {@link TechniqueStage} (Spark, Control, Mastery, Maximum)
 * is kept in the code and in the save for the innate techniques of later releases, and the
 * fists no longer read it. Both ladders have a rung called Mastery; in code the style's is
 * always {@code StyleStep.MASTERY}.
 * <p>
 * The order of the constants is the order of the ladder. Add new steps at the end only; the
 * saved name is {@link #id()}.
 */
public enum StyleStep {
    /** The energy lands a second after the punch and stuns. One impact per full Focus. */
    LAG("lag"),
    /** Two impacts per full Focus, so two stuns can overlap. */
    ECHO("echo"),
    /** Three impacts per full Focus. */
    RHYTHM("rhythm"),
    /** Four impacts per full Focus. */
    MASTERY("mastery"),
    /** The gauge of Black Flash fills. A full Focus holds as many impacts as at Mastery. */
    BLACK_FLASH("black_flash");

    private final String id;

    StyleStep(String id) {
        this.id = id;
    }

    /** The saved name, for example {@code "echo"}. */
    public String id() {
        return id;
    }

    /** The step's place on the ladder: 0 for Lag, 3 for Mastery, 4 for Black Flash. The book's Style tab counts the same way. */
    public int place() {
        return ordinal();
    }

    /** True when this step is {@code other} or a later one. */
    public boolean isAtLeast(StyleStep other) {
        return ordinal() >= other.ordinal();
    }

    /** The step that is counted toward at this one. Empty at Mastery, because the step after it comes by itself, and at the last step. */
    public Optional<StyleStep> countedNext() {
        return this == MASTERY || this == BLACK_FLASH ? Optional.empty() : Optional.of(values()[ordinal() + 1]);
    }

    /** Finds a step by its saved name. Empty when the name is unknown. */
    public static Optional<StyleStep> byId(String id) {
        for (StyleStep step : values()) {
            if (step.id.equals(id)) {
                return Optional.of(step);
            }
        }
        return Optional.empty();
    }

    /**
     * The step of a player whose save was written before the style ladder existed: whoever had
     * reached Control or a later stage of the old ladder knew two impacts per Focus and starts
     * at Echo; everybody else starts at Lag.
     */
    public static StyleStep fromOldStage(TechniqueStage stage) {
        return stage != null && stage.isAtLeast(TechniqueStage.CONTROL) ? ECHO : LAG;
    }
}
