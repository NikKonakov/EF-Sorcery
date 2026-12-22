package com.sorcery.epicfightsorcery.ce;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * When did the Focus last grow? The hold of a charged Focus (the author's word of 2026-12-21:
 * "I charged it, and I have 20 seconds of grace") is counted from that moment.
 */
class FocusHoldTest {

    @Test
    void theHoldIsCountedFromTheMomentTheFocusWasCharged() {
        FocusHold hold = new FocusHold();
        hold.charged(1.0F, 1000L);
        assertEquals(0L, hold.ticksSinceCharged(1.0F, 1000L));
        assertEquals(100L, hold.ticksSinceCharged(1.0F, 1100L));
    }

    @Test
    void chargingAgainStartsTheHoldAgain() {
        FocusHold hold = new FocusHold();
        hold.charged(1.0F, 1000L);
        hold.ticksSinceCharged(1.0F, 1300L);
        hold.charged(1.0F, 1400L);
        assertEquals(20L, hold.ticksSinceCharged(1.0F, 1420L));
    }

    @Test
    void aFocusNobodyReportedCountsAsChargedWhenItIsFirstSeen() {
        // After a relog the Focus comes out of the save file, and nothing remembers when it was charged.
        FocusHold hold = new FocusHold();
        assertEquals(0L, hold.ticksSinceCharged(0.6F, 5000L));
        assertEquals(40L, hold.ticksSinceCharged(0.6F, 5040L));
    }

    @Test
    void aFocusThatGrewByAnyOtherWayStartsTheHoldToo() {
        // For example /sorcery energy focus: nobody calls charged(), the higher value is enough.
        FocusHold hold = new FocusHold();
        hold.ticksSinceCharged(0.2F, 1000L);
        assertEquals(0L, hold.ticksSinceCharged(1.0F, 1500L));
    }

    @Test
    void aFocusThatWasEmptiedAndFilledAgainStartsTheHoldAgain() {
        // Charged, spent on one hit, and much later set to full by a command.
        FocusHold hold = new FocusHold();
        hold.charged(1.0F, 1000L);
        hold.ticksSinceCharged(0.0F, 1040L);
        assertEquals(0L, hold.ticksSinceCharged(1.0F, 2000L));
    }

    @Test
    void spendingOrLeakingDoesNotStartTheHoldAgain() {
        FocusHold hold = new FocusHold();
        hold.charged(1.0F, 1000L);
        hold.ticksSinceCharged(1.0F, 1020L);
        // A technique at Control took a fifth.
        assertEquals(60L, hold.ticksSinceCharged(0.8F, 1060L));
        assertEquals(500L, hold.ticksSinceCharged(0.78F, 1500L));
    }

    @Test
    void aClockThatWentBackwardsStartsTheHoldAgain() {
        // /time set can move the game time back. The hold must not become endless.
        FocusHold hold = new FocusHold();
        hold.charged(1.0F, 9000L);
        assertEquals(0L, hold.ticksSinceCharged(1.0F, 100L));
        assertEquals(50L, hold.ticksSinceCharged(1.0F, 150L));
    }
}
