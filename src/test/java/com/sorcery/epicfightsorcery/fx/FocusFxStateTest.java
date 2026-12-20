package com.sorcery.epicfightsorcery.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tests for what a client remembers about one player's Focus effects. They run without the game. */
class FocusFxStateTest {

    @Test
    void aNewStateHasNothingToDraw() {
        FocusFxState state = new FocusFxState();

        assertTrue(state.isIdle());
        assertEquals(0.0F, state.stanceProgress(100));
    }

    @Test
    void aChargeIsRememberedUntilItsEndArrives() {
        FocusFxState state = new FocusFxState();

        state.accept(FocusFxPhase.CHARGE_START, 1, 100, 20, 0.0F);
        assertEquals(FocusFxTracker.Charge.CHARGING, state.charge());
        assertEquals(100, state.chargeTick());
        assertEquals(20, state.chargeDurationTicks());

        state.accept(FocusFxPhase.CHARGE_FULL, 2, 120, 0, 1.0F);
        assertEquals(FocusFxTracker.Charge.FULL, state.charge());
        assertEquals(1.0F, state.focus());

        state.accept(FocusFxPhase.CHARGE_END, 3, 130, 0, 1.0F);
        assertTrue(state.isIdle());
    }

    @Test
    void holdingAFullFocusCountsAsFull() {
        FocusFxState state = new FocusFxState();

        state.accept(FocusFxPhase.CHARGE_HOLD, 1, 100, 0, 1.0F);

        assertEquals(FocusFxTracker.Charge.FULL, state.charge());
    }

    @Test
    void theStanceKnowsHowFarItHasCome() {
        FocusFxState state = new FocusFxState();
        state.accept(FocusFxPhase.STANCE_START, 1, 200, 30, 0.0F);

        assertTrue(state.stanceActive());
        assertEquals(0.0F, state.stanceProgress(200));
        assertEquals(0.5F, state.stanceProgress(215));
        assertEquals(1.0F, state.stanceProgress(260), "never more than complete");
        assertEquals(0.0F, state.stanceProgress(190), "never less than not begun");
    }

    @Test
    void theStanceEndsWhetherItWasCompletedOrCancelled() {
        FocusFxState done = new FocusFxState();
        done.accept(FocusFxPhase.STANCE_START, 1, 200, 30, 0.0F);
        done.accept(FocusFxPhase.STANCE_DONE, 2, 230, 0, 0.25F);

        FocusFxState cancelled = new FocusFxState();
        cancelled.accept(FocusFxPhase.STANCE_START, 1, 200, 30, 0.0F);
        cancelled.accept(FocusFxPhase.STANCE_CANCELLED, 2, 210, 0, 0.0F);

        assertFalse(done.stanceActive());
        assertFalse(cancelled.stanceActive());
    }

    @Test
    void chargingAndTheStanceDoNotDisturbEachOther() {
        FocusFxState state = new FocusFxState();
        state.accept(FocusFxPhase.STANCE_START, 1, 200, 30, 0.0F);
        state.accept(FocusFxPhase.CHARGE_START, 2, 205, 20, 0.0F);
        state.accept(FocusFxPhase.STANCE_DONE, 3, 230, 0, 0.5F);

        assertEquals(FocusFxTracker.Charge.CHARGING, state.charge());
        assertFalse(state.stanceActive());
        assertFalse(state.isIdle());
    }

    @Test
    void anOlderOrRepeatedPacketIsIgnored() {
        FocusFxState state = new FocusFxState();
        state.accept(FocusFxPhase.CHARGE_START, 5, 100, 20, 0.0F);
        state.accept(FocusFxPhase.CHARGE_END, 6, 110, 0, 0.5F);

        assertFalse(state.accept(FocusFxPhase.CHARGE_START, 5, 100, 20, 0.0F), "a repeat of packet 5");
        assertTrue(state.isIdle());
    }

    @Test
    void aStanceWhoseEndNeverArrivedCanBeDropped() {
        FocusFxState state = new FocusFxState();
        state.accept(FocusFxPhase.STANCE_START, 1, 200, 30, 0.0F);

        assertFalse(state.stanceOverdue(240, 20));
        assertTrue(state.stanceOverdue(251, 20));
        state.dropStance();
        assertTrue(state.isIdle());
    }
}
