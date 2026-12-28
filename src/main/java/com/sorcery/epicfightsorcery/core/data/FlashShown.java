package com.sorcery.epicfightsorcery.core.data;

/**
 * What everybody sees of a player's gauge of Black Flash: bolts on his fists once it is nearly full. Worked out on the server
 * ({@code combat/flash/FlashGauge}) and sent in {@link SorceryView}. How full it is in numbers, only his own game is told.
 */
public enum FlashShown {
    /** Nothing: it is less than two thirds full. Also an invisible player and a spectator. */
    NONE,
    /** The last third fills: a bolt on a fist now and then. */
    NOW_AND_THEN,
    /** Full and locked: his next blow may be a Black Flash, and the fists spark without a pause. */
    ALWAYS
}
