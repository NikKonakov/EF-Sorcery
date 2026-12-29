package com.sorcery.epicfightsorcery.progress.book;

import com.sorcery.epicfightsorcery.core.data.SorceryPath;

/**
 * The rule for the one-time path choice, in plain Java.
 * <p>
 * The server uses it to decide, and the client uses the same rule to know
 * which cards to offer. Only the server's answer changes anything.
 */
public final class BookRules {

    /** Why a path choice is accepted or refused. */
    public enum ChoiceResult {
        /** The choice is allowed. */
        OK,
        /** The path is shown but not playable in this version. */
        LOCKED_PATH,
        /** The player has already made the one-time choice. */
        ALREADY_CHOSEN,
        /** The player is no longer Human, for example after awakening. */
        NOT_HUMAN
    }

    /**
     * @param current       the player's path now
     * @param alreadyChosen true once the player has used the choice
     * @param wanted        the card the player picked
     */
    public static ChoiceResult checkChoice(SorceryPath current, boolean alreadyChosen, SorceryPath wanted) {
        if (wanted == null || !wanted.playable()) {
            return ChoiceResult.LOCKED_PATH;
        }
        if (alreadyChosen) {
            return ChoiceResult.ALREADY_CHOSEN;
        }
        // A Human who awakened with a relic never used the cards, but has a path already.
        if (current != SorceryPath.HUMAN) {
            return ChoiceResult.NOT_HUMAN;
        }
        return ChoiceResult.OK;
    }

    /** True while the player can still pick a path on the cards. */
    public static boolean canStillChoose(SorceryPath current, boolean alreadyChosen) {
        return !alreadyChosen && current == SorceryPath.HUMAN;
    }

    private BookRules() {
    }
}
