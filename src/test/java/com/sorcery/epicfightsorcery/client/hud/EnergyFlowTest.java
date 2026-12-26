package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A piece of energy that comes or goes is seen from the number alone, and the slow refill is no piece. */
class EnergyFlowTest {

    private final EnergyFlow flow = new EnergyFlow();
    private long millis = 10_000L;

    private EnergyFlow.Now at(float share, long later) {
        this.millis += later;
        return this.flow.update(share, this.millis);
    }

    @Test
    void aPieceFlowsInAndCoolsDown() {
        this.at(0.5F, 0L);
        assertEquals(0.5F, this.at(0.7F, 16L).level(), 0.001F, "it starts from the old level");
        EnergyFlow.Now half = this.at(0.7F, EnergyFlow.FLOW_MILLIS / 2);
        assertTrue(half.level() > 0.5F && half.level() < 0.7F);
        assertEquals(1.0F, half.light());
        EnergyFlow.Now in = this.at(0.7F, EnergyFlow.FLOW_MILLIS);
        assertEquals(0.7F, in.level(), 0.001F);
        assertTrue(in.light() > 0.0F && in.light() < 1.0F && in.lightFrom() == 0.5F);
        assertEquals(EnergyFlow.Now.still(0.7F), this.at(0.7F, EnergyFlow.LIGHT_MILLIS - 500L));
    }

    @Test
    void aSpentPieceBurnsAway() {
        this.at(0.7F, 0L);
        EnergyFlow.Now went = this.at(0.4F, 16L);
        assertEquals(0.4F, went.level(), 0.001F, "the level is true at once");
        assertEquals(0.7F, went.burnsTo(), 0.001F);
        assertTrue(this.at(0.4F, 400L).burnt() > 0.4F);
        assertEquals(EnergyFlow.Now.still(0.4F), this.at(0.4F, EnergyFlow.BURN_MILLIS - 400L));
    }

    @Test
    void theSlowRefillIsNoPiece() {
        float share = 0.3F;
        this.at(share, 0L);
        for (int tick = 0; tick < 200; tick++) {
            share += 0.001F;
            assertEquals(EnergyFlow.Now.still(share), this.at(share, 50L));
        }
    }

    @Test
    void aFullPoolFlashesOnceWhenThePieceIsIn() {
        this.at(0.9F, 0L);
        assertTrue(this.at(1.0F, 16L).full() < 0.0F, "the piece is still on its way");
        assertEquals(0.0F, this.at(1.0F, EnergyFlow.FLOW_MILLIS).full(), 0.001F);
        assertEquals(0.5F, this.at(1.0F, 500L).full(), 0.001F);
        assertTrue(this.at(0.8F, 16L).full() < 0.0F);
    }

    @Test
    void aPoolThatWasFullBeforeDoesNotFlash() {
        assertTrue(this.at(1.0F, 0L).full() > 1.0F);
        this.flow.forget();
        assertTrue(this.at(1.0F, 16L).full() > 1.0F, "nor after a respawn");
    }

    @Test
    void afterAGapTheOldNumberSaysNothing() {
        this.at(0.9F, 0L);
        assertEquals(EnergyFlow.Now.still(0.2F), this.at(0.2F, EnergyMotion.FORGET_MILLIS + 1L));
    }
}
