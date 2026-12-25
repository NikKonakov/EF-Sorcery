package com.sorcery.epicfightsorcery.fist;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.StyleStep;

/**
 * The rules of choosing a fighting style in the book (the author's design of Dec 25): the step
 * Rhythm calls the player once and that choice is free; staying with the style one has is a
 * choice too. Every later change uses up Cursed Relics.
 * <p>
 * The class has no Minecraft import and keeps no state. The server decides with it
 * ({@link StyleChoice}); the book asks it what to offer.
 */
public final class StyleChoiceRules {
    private StyleChoiceRules() {}

    /** The step that calls the player to choose. */
    public static final StyleStep FROM = StyleStep.RHYTHM;

    /** What comes of a wish for a style. */
    public enum Answer {
        /** The first choice: it costs nothing. */
        FREE,
        /** A later change: it is made and the relics are used up. */
        FOR_RELICS,
        /** A Human has no fighting style. */
        NO_SORCERER,
        /** The player has not reached {@link #FROM} yet. */
        TOO_EARLY,
        /** The player chose this style already: nothing changes, so nothing is taken. */
        SAME_STYLE,
        /** The player does not carry enough relics. */
        NO_RELIC,
        /** A fight or a blow is under way. */
        IN_A_FIGHT;

        public boolean isYes() {
            return this == FREE || this == FOR_RELICS;
        }
    }

    /**
     * What the answer depends on.
     *
     * @param chosen  true once the player has made the first choice
     * @param current the style the player has now
     * @param relics  how many Cursed Relics the player carries
     * @param price   how many a change uses up ({@code style.changeRelics})
     * @param busy    true in a fight and while a blow is under way
     */
    public record Situation(boolean sorcerer, StyleStep step, boolean chosen, FightingStyle current, int relics, int price,
                            boolean busy) {
    }

    /** True while the step {@link #FROM} calls the player to choose for the first time. */
    public static boolean calls(boolean sorcerer, StyleStep step, boolean chosen) {
        return sorcerer && !chosen && step.isAtLeast(FROM);
    }

    /** True when the player carries what a later change uses up. */
    public static boolean canPay(int relics, int price) {
        return relics >= price;
    }

    public static Answer answer(Situation now, FightingStyle wanted) {
        if (!now.sorcerer()) {
            return Answer.NO_SORCERER;
        }
        if (!now.step().isAtLeast(FROM)) {
            return Answer.TOO_EARLY;
        }
        if (now.chosen() && wanted == now.current()) {
            return Answer.SAME_STYLE;
        }
        if (now.chosen() && !canPay(now.relics(), now.price())) {
            return Answer.NO_RELIC;
        }
        if (now.busy()) {
            return Answer.IN_A_FIGHT;
        }
        return now.chosen() ? Answer.FOR_RELICS : Answer.FREE;
    }
}
