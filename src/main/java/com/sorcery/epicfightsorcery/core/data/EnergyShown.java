package com.sorcery.epicfightsorcery.core.data;

/**
 * What everybody sees of the Focus a player is about to spend. Worked out on the server ({@code energy/focus/FocusSignals}) and sent in
 * {@link SorceryView}, because the others are told neither how much Focus he has nor that he holds the energy key.
 */
public enum EnergyShown {
    /** Nothing: his next blow is a plain one. Also an invisible player and a spectator. */
    NONE,
    /** The key is on and the Focus is enough: the next blow carries energy. Also while the Focus is on its way to the special he is in. */
    NEXT_BLOW,
    /** The special that runs began with energy. */
    SPECIAL
}
