package com.sorcery.epicfightsorcery.combat.defense;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;

/**
 * The perfect dodge of the four bare-hand styles, as plain rules (the author: "if you dodged in time, that is the attack should have hit
 * you but missed because of the perfect timing of the dodge, then the dodges come back to you, and the stamina you spent comes back").
 * <p>
 * {@code StyleDefense} already knows when a blow went past because of a dash or a dodge. This class says which of those dodges are
 * perfect, what comes back for one, and how often. {@link PerfectDodges} does it in the running game. Plain Java, no Minecraft import:
 * {@code PerfectDodgeRulesTest} proves it.
 */
public final class PerfectDodgeRules {
    private PerfectDodgeRules() {}

    /** What went past him. */
    public enum Blow {
        /** A blow of an enemy whom Epic Fight animates and who is striking: a hand, a weapon. */
        HAND,
        /** An arrow, a bolt, something thrown. */
        SHOT,
        /** Damage with no swing to see: the touch of a slime, thorns, the bite of a creature Epic Fight does not animate. */
        TOUCH
    }

    /**
     * The settings, read once for a dodge.
     *
     * @param on                the perfect dodge exists at all
     * @param lastMomentSeconds for Base, Brawler and Powerhouse: so soon after the move began the blow has to come
     * @param tricksterSeconds  the same for the Trickster; longer than his protection means that every blow he dodges counts
     * @param oneForOne         after a perfect dodge the next one needs a blow of his own that landed
     */
    public record Tuning(boolean on, float lastMomentSeconds, float tricksterSeconds, boolean oneForOne) {
        /** The start values of the config. */
        public static final Tuning START = new Tuning(true, 0.2F, 1.0F, true);

        /** For somebody who has so many times as long. */
        public Tuning longer(float times) {
            return new Tuning(on, lastMomentSeconds * times, tricksterSeconds * times, oneForOne);
        }
    }

    /** What a perfect dodge gives back: the stamina of this move, and all dodges or the dash, whichever of the two this move used. */
    public record Back(float stamina, boolean dodges, boolean dash) {}

    /** Only a blow somebody struck counts: an arrow that flies past is no feat of timing, and a touch is no blow. */
    public static boolean counts(Blow blow) {
        return blow == Blow.HAND;
    }

    /** How long after the move began a blow still makes it a perfect one. */
    public static float windowSeconds(FightingStyle style, Tuning tuning) {
        return style == FightingStyle.FOLDING ? tuning.tricksterSeconds() : tuning.lastMomentSeconds();
    }

    /**
     * Did the blow come at the last moment?
     *
     * @param secondsInTheMove how long ago the dash or dodge began when the blow went past
     */
    public static boolean isInTime(FightingStyle style, float secondsInTheMove, Tuning tuning) {
        return tuning.on() && secondsInTheMove <= windowSeconds(style, tuning);
    }

    /**
     * What comes back for this move.
     *
     * @param dashRestsAlone the dash of this style has a rest of its own; false where it uses up a dodge
     * @param paid           the stamina this move cost
     */
    public static Back comesBack(DefenseMove move, boolean dashRestsAlone, float paid) {
        boolean dash = move == DefenseMove.DASH && dashRestsAlone;
        return new Back(Math.max(0.0F, paid), !dash, dash);
    }
}
