package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.special.CounterRules.Incoming;
import org.junit.jupiter.api.Test;

/** What the Brawler's stance answers, and which stance it is. */
class CounterRulesTest {

    @Test
    void onlyABlowFromCloseAndFromTheFrontIsSlipped() {
        assertTrue(CounterRules.slips(Incoming.CLOSE_BLOW, 1.2, true));
        assertTrue(CounterRules.slips(Incoming.CLOSE_BLOW, CounterRules.REACH, true));
        assertFalse(CounterRules.slips(Incoming.CLOSE_BLOW, CounterRules.REACH + 0.1, true));
        assertFalse(CounterRules.slips(Incoming.CLOSE_BLOW, 1.2, false));
        assertFalse(CounterRules.slips(Incoming.SHOT, 1.2, true));
        assertFalse(CounterRules.slips(Incoming.ANYTHING_ELSE, 1.2, true));
    }

    @Test
    void theRareStancesShareTheirChanceEvenly() {
        int[] taken = new int[4];
        for (int roll = 0; roll < 1000; roll++) {
            taken[CounterRules.stance((roll + 0.5F) / 1000.0F, 0.3F, 3)]++;
        }
        assertEquals(700, taken[0]);
        for (int rare = 1; rare < taken.length; rare++) {
            assertEquals(100, taken[rare], 1, "rare stance " + rare);
        }
    }

    @Test
    void withoutAChanceOrWithoutARareOneItIsAlwaysTheUsualStance() {
        assertEquals(0, CounterRules.stance(0.0F, 0.0F, 3));
        assertEquals(0, CounterRules.stance(0.0F, 1.0F, 0));
        assertEquals(3, CounterRules.stance(0.9999F, 1.0F, 3));
    }
}
