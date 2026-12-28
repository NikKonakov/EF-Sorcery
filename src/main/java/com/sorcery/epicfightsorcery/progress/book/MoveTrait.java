package com.sorcery.epicfightsorcery.progress.book;

import java.util.Locale;

/** What there is to know about a move of the guide in one word: a heading of a {@link MoveOrder}, and a small sign beside the move. */
public enum MoveTrait {
    /** It needs no hit before it. */
    NEUTRAL(false),
    /** It comes from neutral and inside a series. */
    BOTH(false),
    /** It comes only right after a hit. */
    COMBO(false),
    STARTER(false),
    EXTENDER(true),
    COUNTER(true),
    ENDER(true),
    /** It breaks a raised guard: whoever blocked it staggers or falls. */
    BREAKS(true),
    /** It hits as if there were no guard. */
    THROUGH(true),
    /** A raised guard stops it. */
    STOPPED(false),
    /** It meets everybody near. Never a heading. */
    CROWD(true);

    private final boolean marked;

    MoveTrait(boolean marked) {
        this.marked = marked;
    }

    /** Has a move with it a sign beside its name? What is true for most moves has none. */
    boolean isMarked() {
        return this.marked;
    }

    public String nameKey() {
        return "book.epicfight_sorcery.moves.trait." + this.name().toLowerCase(Locale.ROOT);
    }

    public String descriptionKey() {
        return this.nameKey() + ".desc";
    }
}
