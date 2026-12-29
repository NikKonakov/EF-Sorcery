package com.sorcery.epicfightsorcery.world.item;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** "A relic works once per player, and only for a Human": the whole rule of roadmap step 5.1. */
class RelicOutcomeTest {

    @Test
    void aHumanEatsTheFirstRelic() {
        assertEquals(RelicOutcome.ACCEPTED, RelicOutcome.decide(false, false));
    }

    @Test
    void aHumanKeepsTheSecondRelic() {
        assertEquals(RelicOutcome.REFUSED_ALREADY_EATEN, RelicOutcome.decide(false, true));
    }

    @Test
    void aSorcererKeepsTheRelicWhetherOrNotTheyAteOneBefore() {
        // A Sorcerer from the book never ate one; a Sorcerer from the relic route did.
        assertEquals(RelicOutcome.REFUSED_SORCERER, RelicOutcome.decide(true, false));
        assertEquals(RelicOutcome.REFUSED_SORCERER, RelicOutcome.decide(true, true));
    }
}
