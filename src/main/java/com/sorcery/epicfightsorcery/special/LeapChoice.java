package com.sorcery.epicfightsorcery.special;

import java.util.Optional;

/**
 * What the key gives while a leap of Mahito's chase may follow. The server works it out when a hit
 * lands and sends it to the player's client ({@link ChasePayload}), so that both answer the same
 * for the movement key that is held at any moment: the server at the press, the client for the icon
 * in the slot.
 * <p>
 * Plain Java without a Minecraft import.
 *
 * @param fits    the leap without a movement key
 * @param byKey   a held movement key may choose another one: a combo hit has landed
 * @param notThis the leap before, which no key gives again at once; empty when there was none
 */
public record LeapChoice(SpecialMove fits, boolean byKey, Optional<SpecialMove> notThis) {

    /** The leap with this movement key held. Whether the way round an enemy is free is asked elsewhere. */
    public SpecialMove with(ChaseRules.Held held) {
        SpecialMove wanted = byKey ? ChaseRules.towards(held) : null;
        return wanted == null || notThis.filter(wanted::equals).isPresent() ? fits : wanted;
    }
}
