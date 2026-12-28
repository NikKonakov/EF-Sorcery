package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.Optional;
import javax.annotation.Nullable;

/**
 * What the special key gives while the way is open: an ordinary hit has landed, or a leap of the Trickster's chase. The server works
 * it out and sends it to the player's client ({@link ChasePayload}), so that both answer the same for the movement
 * key that is held at any moment: the server at the press, the client for the icon in the slot.
 * <p>
 * Plain Java without a Minecraft import.
 *
 * @param style   whose follow-up it is: with another style in hand it says nothing
 * @param fits    the move without a movement key; empty when the style has none, and then the key gives what it gives without a hit
 * @param keys    after which hit the movement keys choose, by the rows of {@link FollowUps}; empty when no key counts
 * @param notThis the leap before, which no key gives again at once; empty when there was none
 */
public record FollowUpChoice(FightingStyle style, Optional<SpecialMove> fits, Optional<ChaseRules.Opening> keys, Optional<SpecialMove> notThis) {

    /** The move with this movement key held; null for none. Whether the way round an enemy is free is asked elsewhere. */
    @Nullable
    public SpecialMove with(ChaseRules.Held held) {
        return ofKey(held).filter(move -> notThis.filter(move::equals).isEmpty()).or(() -> fits).orElse(null);
    }

    /** The move that this movement key alone asks for, also when it may not come now; empty without a key and for one without a row. */
    Optional<SpecialMove> ofKey(ChaseRules.Held held) {
        return held == ChaseRules.Held.NONE ? Optional.empty() : keys.flatMap(hit -> FollowUps.of(style, hit, held));
    }
}
