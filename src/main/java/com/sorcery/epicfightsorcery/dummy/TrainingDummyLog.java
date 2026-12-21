package com.sorcery.epicfightsorcery.dummy;

import java.util.Locale;
import java.util.Optional;

/**
 * The words a training dummy says to the player who hits it (asked for by the author on
 * 2026-12-21, to test one combo move on a target that stands still): the damage of every hit,
 * how long after the punch Divergent Fist's second impact came, and how long a stun lasted.
 * <p>
 * Plain Java with no Minecraft import, so {@code TrainingDummyLogTest} can prove the lines and
 * the counting without a game. {@link TrainingDummy} keeps one of these per dummy and feeds it
 * from the game's events. A game tick is 1/20 of a second.
 */
public final class TrainingDummyLog {

    /** Game time of the latest hit that was not a second impact. Negative: there was none yet. */
    private long lastPunchTime = -1L;

    /** How many ticks in a row the dummy has been stunned. */
    private int stunnedTicks;

    /**
     * A hit took health from the dummy.
     *
     * @param gameTime     the level's game time, in ticks
     * @param damage       the final damage, after armor
     * @param damageType   the short name of the damage type, for example "player_attack"
     * @param secondImpact true for Divergent Fist's second impact, false for every other hit
     * @return the chat line for the attacker
     */
    public String hit(long gameTime, float damage, String damageType, boolean secondImpact) {
        if (!secondImpact) {
            lastPunchTime = gameTime;
            return "[dummy] Hit: " + oneDecimal(damage) + " damage (" + damageType + ").";
        }
        if (lastPunchTime < 0L || gameTime < lastPunchTime) {
            return "[dummy] Second impact: " + oneDecimal(damage) + " damage.";
        }
        long ticks = gameTime - lastPunchTime;
        return "[dummy] Second impact: " + oneDecimal(damage) + " damage, " + ticks(ticks)
            + " after the latest punch.";
    }

    /**
     * Call once every game tick.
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
