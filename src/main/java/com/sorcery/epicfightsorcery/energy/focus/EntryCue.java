package com.sorcery.epicfightsorcery.energy.focus;

/**
 * A moment inside a style's way into the stance that is to be heard or seen ({@code registry/SorceryEntries} has the
 * moments). What each one sounds and looks like is decided in {@link ChargeEffects#entryCue} and nowhere else.
 *
 * @param tick how many game ticks after the stance began
 * @param kind what happens then
 */
public record EntryCue(int tick, Kind kind) {

    public enum Kind {
        /** The Powerhouse claps his hands in front of his chest. */
        CLAP,
        /** The Trickster's neck cracks, first to one side and then to the other. */
        CRACK,
        /** The cursed energy bursts out of the plain style's fists. */
        ENERGY
    }
}
