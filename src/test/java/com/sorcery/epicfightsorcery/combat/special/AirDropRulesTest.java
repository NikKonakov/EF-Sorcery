package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.special.AirDropRules.Way;
import org.junit.jupiter.api.Test;

class AirDropRulesTest {

    private static final double CLOSE = 0.0001;

    @Test
    void theFallComesBeforeTheEnemyAndTheEnemyBeforeTheDrop() {
        assertEquals(Way.LONG_FALL, AirDropRules.way(4.0F, 5.5));
        assertEquals(Way.STOMP, AirDropRules.way(3.9F, 5.5));
        assertEquals(Way.STOMP, AirDropRules.way(0.0F, 1.0));
        assertEquals(Way.SHORT_FALL, AirDropRules.way(0.0F, 0.9));
        assertEquals(Way.SHORT_FALL, AirDropRules.way(0.0F, 0.0));
        assertTrue(AirDropRules.turnsOver(3.0));
        assertFalse(AirDropRules.turnsOver(2.9));
    }

    /** From the enemy's head it is worth as much as the shortest long fall, however high he has gone. */
    @Test
    void afterTheJumpTheElbowCountsAsAFallOfFourBlocks() {
        assertEquals(4.0F, AirDropRules.countsAsFallen(Way.STOMP, 1.0F), CLOSE);
        assertEquals(1.2F, AirDropRules.countsAsFallen(Way.SHORT_FALL, 1.2F), CLOSE);
        assertEquals(9.0F, AirDropRules.countsAsFallen(Way.LONG_FALL, 9.0F), CLOSE);
    }

    /** The author's rule: a fall on somebody costs him nothing, a fall on nobody all of it. */
    @Test
    void onlyAMissCostsTheFall() {
        assertEquals(0.0F, AirDropRules.paysFor(true, 10.0F, 12.0F), CLOSE);
        assertEquals(8.0F, AirDropRules.paysFor(true, 20.0F, 12.0F), CLOSE);
        assertEquals(10.0F, AirDropRules.paysFor(false, 10.0F, 12.0F), CLOSE);
    }

    @Test
    void heStopsInTheAirAndThenDropsFasterThanAnyFall() {
        assertEquals(-0.30, AirDropRules.brakes(true, 1.0), CLOSE);
        assertEquals(-0.08, AirDropRules.brakes(false, 1.0), CLOSE);
        // While he still rises he goes on up a little.
        assertTrue(AirDropRules.brakes(true, 0.0) > 0.0);
        assertEquals(0.0, AirDropRules.drops(0.0), CLOSE);
        assertEquals(0.55, AirDropRules.drops(1.0), CLOSE);
        assertEquals(1.15, AirDropRules.drops(2.0), CLOSE);
        assertEquals(1.7, AirDropRules.drops(3.0), CLOSE);
        assertEquals(1.7, AirDropRules.drops(40.0), CLOSE);
    }

    @Test
    void theWaysEndWhereTheyShould() {
        assertEquals(0.0, AirDropRules.bow(0.0), CLOSE);
        assertEquals(0.6, AirDropRules.bow(0.5), CLOSE);
        assertEquals(0.0, AirDropRules.bow(1.0), CLOSE);
        assertEquals(0.0, AirDropRules.risen(-1.0), CLOSE);
        assertEquals(1.0, AirDropRules.risen(2.0), CLOSE);
        // A burst off the head: half of the way in the first quarter of the time.
        assertTrue(AirDropRules.risen(0.28) > 0.5);
        assertEquals(0.5, AirDropRules.partOf(0.0, 0.1, 0.2), CLOSE);
        assertEquals(1.0, AirDropRules.partOf(0.1, 0.2, 0.2), CLOSE);
        assertEquals(1.0, AirDropRules.partOf(0.3, 0.4, 0.2), CLOSE);
    }

    @Test
    void whoeverIsSlowAtFirstArrivesAtTheSameTime() {
        // Before he takes off nothing of the way belongs to a tick, and the last tick takes all that is left.
        assertEquals(0.0, AirDropRules.partOf(-0.2, 0.0, 1.0, 1.4), CLOSE);
        assertEquals(1.0, AirDropRules.partOf(0.9, 1.1, 1.0, 1.4), CLOSE);
        assertTrue(AirDropRules.partOf(0.0, 0.25, 1.0, 1.4) < AirDropRules.partOf(0.0, 0.25, 1.0, 1.0));
        double left = 1.0;
        for (int tick = 0; tick < 5; tick++) {
            left -= left * AirDropRules.partOf(tick / 10.0, (tick + 1) / 10.0, 1.0, 1.4);
        }
        assertEquals(1.0 - Math.pow(0.5, 1.4), left, CLOSE);
    }
}
