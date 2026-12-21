package com.sorcery.epicfightsorcery.dummy;

import java.util.Locale;
import java.util.Optional;

/**
 * The words a training dummy says to the player who hits it (asked for by the author on
 * 2026-12-21, to test one combo move on a target that stands still): the damage and the move of
 * every hit, how long after its punch Divergent Fist's second impact came, and how long a stun
 * lasted.
 * <p>
 * Plain Java with no Minecraft import, so {@code TrainingDummyLogTest} can prove the lines and
 * the counting without a game. {@link TrainingDummy} keeps one of these per dummy and feeds it
 * from the game's events. A game tick is 1/20 of a second.
 */
public final class TrainingDummyLog {

    /** How many ticks in a row the dummy has been stunned. */
    private int stunnedTicks;

    /**
     * A hit that is not a second impact took health from the dummy.
     *
     * @param damage     the final damage, after armor
     * @param damageType the short name of the damage type, for example "player_attack"
     * @param move       the short name of the attack clip the attacker was in, for example
     *                   "divergent_fist_auto_2"; empty when it is not known (a vanilla punch)
     * @return the chat line for the attacker
     */
    public String hit(float damage, String damageType, String move) {
        return "[dummy] Hit: " + oneDecimal(damage) + " damage (" + damageType + ")"
            + (move == null || move.isEmpty() ? "." : ", move " + move + ".");
    }

    /**
     * Divergent Fist's second impact took health from the dummy.
     *
     * @param damage          the final damage, after armor
     * @param ticksSincePunch ticks since the punch that fired this impact landed; negative when not known
     * @return the chat line for the attacker
     */
    public String secondImpact(float damage, long ticksSincePunch) {
        if (ticksSincePunch < 0L) {
            return "[dummy] Second impact: " + oneDecimal(damage) + " damage.";
        }
        return "[dummy] Second impact: " + oneDecimal(damage) + " damage, " + ticks(ticksSincePunch)
            + " after the punch that fired it.";
    }

    /**
     * Call once every game tick.
     * <p>
     * Stuns that follow each other without a gap are counted as one: the flinch of a combo
     * punch and the stun of a second impact that lands during it come out as one number. To
     * measure one stun alone, punch once and wait.
     *
     * @param stunned true while Epic Fight holds the dummy in a hit animation
     * @return a line when a stun has just ended, with how long it lasted
     */
    public Optional<String> tick(boolean stunned) {
        if (stunned) {
            stunnedTicks++;
            return Optional.empty();
        }
        if (stunnedTicks == 0) {
            return Optional.empty();
        }
        int lasted = stunnedTicks;
        stunnedTicks = 0;
        return Optional.of("[dummy] Stunned for " + ticks(lasted) + ". It can act again.");
    }

    private static String ticks(long ticks) {
        return ticks + (ticks == 1L ? " tick (" : " ticks (") + oneDecimal(ticks / 20.0F) + " s)";
    }

    private static String oneDecimal(float value) {
        // Locale.ROOT keeps the decimal point a point on every computer.
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
