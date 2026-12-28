package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import org.junit.jupiter.api.Test;

class KillsLeftViewTest {

    /** From the top of the plate to the ??? step at the lower left of the spiral, whose name is as far left as the plate. */
    private static final int ROOM = 125;

    @Test
    void thePlateOfEveryStyleEndsAboveTheLastStep() {
        for (FightingStyle style : FightingStyle.values()) {
            int specials = SpecialRules.all(style).size();
            assertTrue(KillsLeftView.heightFor(specials) <= ROOM, style + " with " + specials);
        }
    }

    @Test
    void theFiveOfThePlainStyleStandInOneColumn() {
        assertEquals(1, KillsLeftView.columnsFor(SpecialRules.all(FightingStyle.DIVERGENT).size()));
        assertEquals(2, KillsLeftView.columnsFor(6));
    }
}
