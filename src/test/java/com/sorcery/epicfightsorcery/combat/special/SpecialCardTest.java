package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.special.SpecialCard.Form;
import com.sorcery.epicfightsorcery.combat.special.SpecialCard.Key;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** What has to be true of the cards together. That every special has one is asked by the compiler. */
class SpecialCardTest {

    @Test
    void aKeyAfterAHitGivesOneSpecialInEachStyle() {
        for (FightingStyle style : FightingStyle.values()) {
            Set<Key> taken = new HashSet<>();
            for (SpecialCard card : SpecialCard.all()) {
                if (card.style() == style && !PutAside.is(card.move())) {
                    for (Key key : card.keys()) {
                        assertTrue(taken.add(key), style + " has two specials for " + key + ", one is " + card.move());
                    }
                }
            }
        }
    }

    /** One number for every extender: the series goes on with its first hit. The place is counted from 0, as Epic Fight counts. */
    @Test
    void everyExtenderGoesOnWithTheSameHit() {
        for (SpecialCard card : SpecialCard.all()) {
            card.extender().ifPresent(goesOn -> assertEquals(SpecialCard.SERIES_GOES_ON_WITH, goesOn.withHit(), card.move().name()));
            assertEquals(SpecialCard.SERIES_GOES_ON_WITH - 1, card.nextInTheSeries(), card.move().name());
        }
    }

    /** The price in stamina follows from what the move is: a leap is cheaper than a blow, and the dearest is the one blow with everything in it. */
    @Test
    void theDearerTheEffortTheMoreStaminaItCosts() {
        double before = 0.0;
        for (SpecialCard.Effort effort : SpecialCard.Effort.values()) {
            assertTrue(effort.usual() > before, effort + " costs no more than the effort before it");
            before = effort.usual();
        }
        for (SpecialCard card : SpecialCard.all()) {
            assertEquals(card.move() == SpecialMove.FINAL_BLOW, card.effort() == SpecialCard.Effort.ULTIMATE, card.move().name());
        }
    }

    @Test
    void aSpecialForNeutralOnlyHasNoKeyAfterAHit() {
        for (SpecialCard card : SpecialCard.all()) {
            if (card.onlyNeutral()) {
                assertTrue(card.keys().isEmpty() && card.extender().isEmpty(), card.move().name());
            }
        }
    }

    @Test
    void aPartWhereNothingGetsAtHimBelongsToAFormThatThereIs() {
        for (SpecialCard card : SpecialCard.all()) {
            for (SpecialCard.Cover cover : card.covers()) {
                assertTrue(card.forms().contains(cover.form()), card.move() + " has no form " + cover.form());
            }
        }
    }

    @Test
    void theZoneAndTheBlackFlashAreFormsOfTheirSpecials() {
        assertEquals(Set.of(Form.ORDINARY, Form.IN_THE_ZONE, Form.BLACK_FLASH), SpecialCard.of(SpecialMove.FLYING_KICK).forms());
        for (ZoneMove move : ZoneMove.values()) {
            assertTrue(SpecialCard.of(move.inPlaceOf()).forms().contains(Form.IN_THE_ZONE), move.name());
        }
    }

    /** Each cell of the test menu is typed with a word of its own, and that word is what is kept for the next world. */
    @Test
    void everyCellHasAWordOfItsOwn() {
        List<SpecialForms.Cell> cells = SpecialForms.all();
        assertEquals(cells.size(), cells.stream().map(SpecialForms.Cell::word).distinct().count());
        for (SpecialForms.Cell cell : cells) {
            assertEquals(cell, SpecialForms.byWord(cell.word()).orElseThrow());
            assertFalse(PutAside.is(cell.move()), cell.word());
        }
    }
}
