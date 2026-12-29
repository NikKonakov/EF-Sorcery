package com.sorcery.epicfightsorcery.energy.skills;

import java.util.HashMap;
import java.util.Map;

/**
 * Borrowed time as numbers: whom the player owes his life to, and how many blows are still owed ({@link BorrowedTime}).
 * How long he has is not here: his bar of cursed energy is the clock, and it runs down while the debt hangs
 * ({@code CeModel.afterRunningDown}). Plain Java, so that the rules can be tested without the game.
 *
 * @param creditor the entity id of the one who struck the killing blow
 * @param hitsLeft blows on the creditor that are still owed
 * @param countedAt entity id to the game time at which a blow of this one last added to the debt
 */
public record Debt(int creditor, int hitsLeft, Map<Integer, Long> countedAt) {

    /** He owes nothing. */
    public static final Debt NONE = new Debt(0, 0, Map.of());

    /**
     * A new debt. A number of blows below 1 counts as 1: a debt of nothing is none.
     *
     * @param now the game time of the killing blow, which is the creditor's last one so far
     */
    public static Debt of(int creditor, int hits, long now) {
        return new Debt(creditor, Math.max(1, hits), Map.of(creditor, now));
    }

    /** Is there a debt at all? It is paid with the last blow that was owed. */
    public boolean runs() {
        return this.hitsLeft > 0;
    }

    /** One blow of his landed on the creditor: one less is owed. */
    public Debt hit() {
        return runs() ? new Debt(this.creditor, this.hitsLeft - 1, this.countedAt) : this;
    }

    /**
     * Somebody struck him while he owes: the blow does not kill him, and one blow more is owed. So nobody
     * runs through a crowd and comes back alive.
     * <p>
     * Each enemy adds one blow in so many ticks and not more: a stopped blow leaves none of the half second in which the game lets nobody be
     * hurt again, so a slime, which hurts by its touch, would strike in every tick (the author, playing: "the whole screen is full of them").
     *
     * @param striker     the entity id of whoever struck
     * @param pauseTicks  how long after a blow of his that counted the next one counts; 0 = every blow
     */
    public Debt struck(int striker, long now, int pauseTicks) {
        Long last = this.countedAt.get(striker);
        // Stops below the largest number, so that a crowd cannot turn the count round to nothing.
        if (!runs() || this.hitsLeft == Integer.MAX_VALUE || last != null && now >= last && now - last < pauseTicks) {
            return this;
        }
        Map<Integer, Long> counted = new HashMap<>(this.countedAt);
        counted.put(striker, now);
        return new Debt(this.creditor, this.hitsLeft + 1, Map.copyOf(counted));
    }
}
