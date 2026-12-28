package com.sorcery.epicfightsorcery.progress.book;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import com.sorcery.epicfightsorcery.progress.book.BookRules.ChoiceResult;
import org.junit.jupiter.api.Test;

/**
 * The one-time path choice. This rule must never loosen by accident: the server uses it to
 * decide, and a wrong "OK" would let a player choose twice.
 */
class BookRulesTest {

    @Test
    void aNewHumanMayPickEitherPlayablePath() {
        assertEquals(ChoiceResult.OK, BookRules.checkChoice(SorceryPath.HUMAN, false, SorceryPath.SORCERER));
        assertEquals(ChoiceResult.OK, BookRules.checkChoice(SorceryPath.HUMAN, false, SorceryPath.HUMAN));
    }

    @Test
    void theLockedPathIsRefusedInEveryState() {
        for (SorceryPath current : SorceryPath.values()) {
            for (boolean chosen : new boolean[] {false, true}) {
                assertEquals(ChoiceResult.LOCKED_PATH,
                    BookRules.checkChoice(current, chosen, SorceryPath.HEAVENLY_RESTRICTION));
                assertEquals(ChoiceResult.LOCKED_PATH, BookRules.checkChoice(current, chosen, null));
            }
        }
    }

    @Test
    void theChoiceWorksOnlyOnce() {
        for (SorceryPath current : SorceryPath.values()) {
            assertEquals(ChoiceResult.ALREADY_CHOSEN, BookRules.checkChoice(current, true, SorceryPath.SORCERER));
            assertEquals(ChoiceResult.ALREADY_CHOSEN, BookRules.checkChoice(current, true, SorceryPath.HUMAN));
        }
    }

    @Test
    void aPlayerWhoAwakenedWithARelicHasNoChoiceLeft() {
        // Awakened through the relic: Sorcerer, but the cards were never used.
        assertEquals(ChoiceResult.NOT_HUMAN, BookRules.checkChoice(SorceryPath.SORCERER, false, SorceryPath.SORCERER));
        assertEquals(ChoiceResult.NOT_HUMAN, BookRules.checkChoice(SorceryPath.SORCERER, false, SorceryPath.HUMAN));
    }

    @Test
    void theClientOffersCardsExactlyWhenTheServerWouldAcceptOne() {
        // The screen asks canStillChoose, the server asks checkChoice. They must never disagree.
        for (SorceryPath current : SorceryPath.values()) {
            for (boolean chosen : new boolean[] {false, true}) {
                boolean someChoiceIsAccepted = false;
                for (SorceryPath wanted : SorceryPath.values()) {
                    if (BookRules.checkChoice(current, chosen, wanted) == ChoiceResult.OK) {
                        someChoiceIsAccepted = true;
                    }
                }
                assertEquals(someChoiceIsAccepted, BookRules.canStillChoose(current, chosen),
                    "path " + current.id() + ", already chosen " + chosen);
            }
        }
    }
}
