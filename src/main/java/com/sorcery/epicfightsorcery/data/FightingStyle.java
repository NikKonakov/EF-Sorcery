package com.sorcery.epicfightsorcery.data;

import java.util.Optional;

/**
 * The fighting style of a Sorcerer's bare hands: which variant of the Divergent Fist moveset
 * they swing, and three numbers that go with it. The author asked for these "sub-styles" on
 * Dec 20, built from the three movesets the animation side is making, one per character.
 * <p>
 * A style is not a technique stage. The stage (Spark, Control, ...) says how the technique
 * fires; the style says how the fists move and what they are good at. A player has one of each.
 * <p>
 * The constants are named after what the style does. The {@link #id} is the name used in saves,
 * in {@code /sorcery style} and in the config, and for the three character styles it is the
 * character's name. What each style means in play is in {@code fist/FightingStyleRules} and the
 * config section {@code style}.
 */
public enum FightingStyle {
    /** The plain Divergent Fist moveset. Every Sorcerer starts with it. The book calls it Base, because all four use the Divergent Fist. */
    DIVERGENT("divergent"),
    /** Close-range pressure: faster hits, each a little weaker. */
    STEP_IN("itadori"),
    /** Heavy hits: slower, each one stronger. */
    BRACED("todo"),
    /** Relentless follow-up: weaker fists, a stronger second impact, and leaps after an enemy who was hit. */
    FOLDING("mahito");

    /** The style of a player who never chose one. */
    public static final FightingStyle DEFAULT = DIVERGENT;

    private final String id;

    FightingStyle(String id) {
        this.id = id;
    }

    /** The name in saves, commands and config keys. Never changes once released. */
    public String id() {
        return id;
    }

    /** Finds a style by its {@link #id}. Empty for an unknown or missing name. */
    public static Optional<FightingStyle> byId(String id) {
        for (FightingStyle style : values()) {
            if (style.id.equals(id)) {
                return Optional.of(style);
            }
        }
        return Optional.empty();
    }
}
