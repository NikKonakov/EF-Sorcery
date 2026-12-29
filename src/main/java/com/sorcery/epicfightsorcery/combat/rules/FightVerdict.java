package com.sorcery.epicfightsorcery.combat.rules;

/**
 * The answer to "does this count as a real fight?", with the reason
 * (in debug mode the limits are lifted, and the fight log says when that was the only
 * reason a kill counted). Plain Java, so {@code FightVerdictTest} proves it without the game;
 * {@link CombatTracker} gathers the facts.
 *
 * @param counts it counts
 * @param limit  when it does not count: what stops it. When it does: the limit that only debug
 *               mode lifted, or {@link Limit#NONE} for a fight that counts for every player
 */
public record FightVerdict(boolean counts, Limit limit) {

    /** What can keep a fight from counting. */
    public enum Limit {
        NONE("nothing", false),
        DEAD("you are dead", false),
        SPECTATOR("spectator", false),
        CREATIVE("creative", true),
        PEACEFUL("Peaceful", true),
        /** An armor stand, a boat, another player: nothing that could be farmed or tested as an enemy. */
        NOT_A_MOB("not a mob", false),
        EXCLUDED("a mob on the exclusion tag", true),
        SPAWNER("from a spawner", true),
        /** The mob is not after the player and never attacked, or that fight is over: 10 quiet seconds, or it was too far away. */
        NO_FIGHT("not a fight it began", true);

        private final String words;
        private final boolean liftedInDebugMode;

        Limit(String words, boolean liftedInDebugMode) {
            this.words = words;
            this.liftedInDebugMode = liftedInDebugMode;
        }

        /** The reason in two or three words, for the fight log and the test panel. */
        public String words() {
            return words;
        }
    }

    /**
     * Weighs every limit that was found.
     *
     * @param debugLifts debug mode is on for this player ({@link CombatTracker#debugLifts})
     * @param found      the limits in the order they are named; {@link Limit#NONE} for "no limit here"
     */
    static FightVerdict of(boolean debugLifts, Limit... found) {
        Limit lifted = Limit.NONE;
        for (Limit limit : found) {
            if (limit == Limit.NONE) {
                continue;
            }
            if (!debugLifts || !limit.liftedInDebugMode) {
                return new FightVerdict(false, limit);
            }
            if (lifted == Limit.NONE) {
                lifted = limit;
            }
        }
        return new FightVerdict(true, lifted);
    }

    /** True when it counts only because debug mode is on. */
    public boolean onlyByDebugMode() {
        return counts && limit != Limit.NONE;
    }
}
