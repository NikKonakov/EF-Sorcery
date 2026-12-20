package com.sorcery.epicfightsorcery.fx;

/**
 * What a "Focus effect" packet says ({@link FocusFxPayload}): one change in what a Sorcerer is
 * doing with the Focus. The presentation side draws an aura, particles and sound from these.
 * <p>
 * There are two independent things a Sorcerer can be doing, and each has its own phases:
 * <ul>
 *   <li>charging with the Charge key: {@code CHARGE_START}, then {@code CHARGE_FULL} or
 *       {@code CHARGE_HOLD}, then {@code CHARGE_END};</li>
 *   <li>the battle-mode stance: {@code STANCE_START}, then {@code STANCE_DONE} or
 *       {@code STANCE_CANCELLED}.</li>
 * </ul>
 * The packet writes the position of the phase in this list, so <b>add new phases at the end and
 * never reorder them</b>; a changed list needs a higher version in {@code SorceryFx}.
 */
public enum FocusFxPhase {
    /** The Focus started to grow: the key is held and cursed energy is flowing in. */
    CHARGE_START,
    /** The Focus became full this tick while charging. The key is still held. */
    CHARGE_FULL,
    /** The key is held with a Focus that was full already: nothing grows, the charge is held ready. */
    CHARGE_HOLD,
    /** Charging stopped: the key was released, the pool ran dry, or the player can no longer be seen charging. */
    CHARGE_END,
    /** The stance's wind-up began. The packet's duration says how long it lasts. */
    STANCE_START,
    /** The wind-up ran to its end and the Focus took the stance's charge. */
    STANCE_DONE,
    /** The wind-up ended early with no charge: the player was hit, left battle mode or died. */
    STANCE_CANCELLED;

    /** True for the three phases of the stance, false for the four of charging with the key. */
    public boolean isStance() {
        return this == STANCE_START || this == STANCE_DONE || this == STANCE_CANCELLED;
    }
}
