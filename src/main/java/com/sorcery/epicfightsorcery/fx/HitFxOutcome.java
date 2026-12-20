package com.sorcery.epicfightsorcery.fx;

/**
 * What kind of hit a "hit effect" packet reports ({@link HitFxPayload}).
 * <p>
 * The packet writes the position in this list, so <b>add new outcomes at the end and never
 * reorder them</b>; a changed list needs a higher version in {@code SorceryFx}. Milestone M4
 * will add Black Flash here.
 */
public enum HitFxOutcome {
    /** A Sorcerer's melee hit that spent no Focus. */
    HIT,
    /** A melee hit that spent the Focus for extra damage. */
    CHARGED_HIT
}
