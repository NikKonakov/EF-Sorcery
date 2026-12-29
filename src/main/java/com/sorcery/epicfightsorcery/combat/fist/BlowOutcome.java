package com.sorcery.epicfightsorcery.combat.fist;

/** What became of a heavy blow. It decides how long the one who struck it stands open ({@link PhaseClock}). */
public enum BlowOutcome {
    /** It has met nobody, or it has not landed yet. */
    MISSED,
    /** Somebody's block has stopped it. */
    BLOCKED,
    /** It took health, through a block too when it breaks one. */
    HIT
}
