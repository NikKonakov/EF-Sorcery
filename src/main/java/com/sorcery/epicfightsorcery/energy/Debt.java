package com.sorcery.epicfightsorcery.energy;

/**
 * Borrowed time as numbers: whom the player owes his life to, and how many blows are still owed ({@link BorrowedTime}).
 * How long he has is not here: his bar of cursed energy is the clock, and it runs down while the debt hangs
 * ({@code CeModel.afterRunningDown}). Plain Java, so that the rules can be tested without the game.
 *
 * @param creditor the entity id of the one who struck the killing blow
 * @param hitsLeft blows on the creditor that are still owed
 */
public record Debt(int creditor, int hitsLeft) {

    /** He owes nothing. */
    public static final Debt NONE = new Debt(0, 0);

    /** A new debt. A number of blows below 1 counts as 1: a debt of nothing is none. */
    public static Debt of(int creditor, int hits) {
        return new Debt(creditor, Math.max(1, hits));
    }

    /** Is there a debt at all? It is paid with the last blow that was owed. */
    public boolean runs() {
        return this.hitsLeft > 0;
    }

    /** One blow of his landed on the creditor: one less is owed. */
    public Debt hit() {
        return runs() ? new Debt(this.creditor, this.hitsLeft - 1) : this;
    }

    /**
     * Somebody struck him while he owes (the author, Dec 26): the blow does not kill him, and one blow more is owed. So nobody
     * runs through a crowd and comes back alive.
     */
    public Debt struck() {
        // Stops below the largest number, so that a crowd cannot turn the count round to nothing.
        return runs() && this.hitsLeft < Integer.MAX_VALUE ? new Debt(this.creditor, this.hitsLeft + 1) : this;
    }
}
