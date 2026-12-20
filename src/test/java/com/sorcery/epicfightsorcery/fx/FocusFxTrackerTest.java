package com.sorcery.epicfightsorcery.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.ce.CeModel.ChargeLook;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests for what the server tells clients about Focus effects, and when. They run without the game. */
class FocusFxTrackerTest {

    // ---------------------------------------------------------------
    // Charging with the key
    // ---------------------------------------------------------------

    @Test
    void nothingIsSentWhileNothingHappens() {
        FocusFxTracker tracker = new FocusFxTracker();

        assertNull(tracker.charge(ChargeLook.NONE, 100, 0));
        assertNull(tracker.charge(ChargeLook.NONE, 101, 0));
    }

    @Test
    void aChargeIsToldOnceWhenItStartsNotEveryTick() {
        FocusFxTracker tracker = new FocusFxTracker();

        FocusFxTracker.Event start = tracker.charge(ChargeLook.CHARGING, 100, 20);

        assertNotNull(start);
        assertEquals(FocusFxPhase.CHARGE_START, start.phase());
        assertEquals(100, start.tick());
        assertEquals(20, start.durationTicks());
        assertNull(tracker.charge(ChargeLook.CHARGING, 101, 19));
        assertNull(tracker.charge(ChargeLook.CHARGING, 102, 18));
    }

    @Test
    void chargingThroughAWholeFocusTellsStartThenFullThenEnd() {
        FocusFxTracker tracker = new FocusFxTracker();

        assertEquals(FocusFxPhase.CHARGE_START, tracker.charge(ChargeLook.CHARGING, 100, 20).phase());
        assertEquals(FocusFxPhase.CHARGE_FULL, tracker.charge(ChargeLook.JUST_FULL, 120, 0).phase());
        assertNull(tracker.charge(ChargeLook.FULL, 121, 0), "holding a full Focus is not news");
        assertEquals(FocusFxPhase.CHARGE_END, tracker.charge(ChargeLook.NONE, 130, 0).phase());
    }

    @Test
    void holdingTheKeyWithAFocusThatWasFullAlreadyIsAHoldNotABurst() {
        FocusFxTracker tracker = new FocusFxTracker();

        assertEquals(FocusFxPhase.CHARGE_HOLD, tracker.charge(ChargeLook.FULL, 100, 0).phase());
    }

    @Test
    void aFocusThatFillsOnTheFirstTickOfHoldingStillGetsItsBurst() {
        FocusFxTracker tracker = new FocusFxTracker();

        assertEquals(FocusFxPhase.CHARGE_FULL, tracker.charge(ChargeLook.JUST_FULL, 100, 0).phase());
    }

    @Test
    void aHitThatSpendsTheFocusWhileTheKeyIsHeldStartsANewCharge() {
        FocusFxTracker tracker = new FocusFxTracker();
        tracker.charge(ChargeLook.FULL, 100, 0);

        assertEquals(FocusFxPhase.CHARGE_START, tracker.charge(ChargeLook.CHARGING, 105, 20).phase());
    }

    @Test
    void releasingTheKeyInTheMiddleEndsTheCharge() {
        FocusFxTracker tracker = new FocusFxTracker();
        tracker.charge(ChargeLook.CHARGING, 100, 20);

        assertEquals(FocusFxPhase.CHARGE_END, tracker.charge(ChargeLook.NONE, 105, 0).phase());
        assertEquals(FocusFxTracker.Charge.IDLE, tracker.charge());
    }

    // ---------------------------------------------------------------
    // The stance
    // ---------------------------------------------------------------

    @Test
    void aStanceTellsItsStartTickItsLengthAndHowItEnded() {
        FocusFxTracker tracker = new FocusFxTracker();

        FocusFxTracker.Event start = tracker.stanceStarted(200, 30);
        FocusFxTracker.Event end = tracker.stanceEnded(true, 230);

        assertEquals(FocusFxPhase.STANCE_START, start.phase());
        assertEquals(200, start.tick());
        assertEquals(30, start.durationTicks());
        assertEquals(FocusFxPhase.STANCE_DONE, end.phase());
        assertEquals(230, end.tick());
        assertFalse(tracker.stanceActive());
    }

    @Test
    void aStanceThatIsBrokenEndsAsCancelled() {
        FocusFxTracker tracker = new FocusFxTracker();
        tracker.stanceStarted(200, 30);

        assertEquals(FocusFxPhase.STANCE_CANCELLED, tracker.stanceEnded(false, 210).phase());
    }

    @Test
    void anEndWithoutAStartIsNotSent() {
        FocusFxTracker tracker = new FocusFxTracker();

        assertNull(tracker.stanceEnded(false, 210));
        tracker.stanceStarted(200, 30);
        tracker.stanceEnded(true, 230);
        assertNull(tracker.stanceEnded(false, 231), "a stance ends only once");
    }

    // ---------------------------------------------------------------
    // Packet numbers
    // ---------------------------------------------------------------

    @Test
    void everyPacketOfAPlayerGetsTheNextNumberWhateverItIsAbout() {
        FocusFxTracker tracker = new FocusFxTracker();

        assertEquals(1, tracker.charge(ChargeLook.CHARGING, 100, 20).sequence());
        assertEquals(2, tracker.stanceStarted(101, 30).sequence());
        assertEquals(3, tracker.charge(ChargeLook.NONE, 102, 0).sequence());
        assertEquals(4, tracker.stanceEnded(true, 131).sequence());
    }

    // ---------------------------------------------------------------
    // A client that starts watching in the middle
    // ---------------------------------------------------------------

    @Test
    void aNewWatcherOfAnIdlePlayerGetsNothing() {
        FocusFxTracker tracker = new FocusFxTracker();
        tracker.charge(ChargeLook.CHARGING, 100, 20);
        tracker.charge(ChargeLook.NONE, 105, 0);
        tracker.stanceStarted(110, 30);
        tracker.stanceEnded(true, 140);

        assertTrue(tracker.current().isEmpty());
    }

    @Test
    void aNewWatcherGetsWhatIsGoingOnWithItsOriginalStartAndNumber() {
        FocusFxTracker tracker = new FocusFxTracker();
        tracker.stanceStarted(100, 30);
        tracker.charge(ChargeLook.CHARGING, 105, 20);

        List<FocusFxTracker.Event> current = tracker.current();

        assertEquals(2, current.size());
        assertEquals(new FocusFxTracker.Event(FocusFxPhase.STANCE_START, 1, 100, 30), current.get(0));
        assertEquals(new FocusFxTracker.Event(FocusFxPhase.CHARGE_START, 2, 105, 20), current.get(1));
    }

    // ---------------------------------------------------------------
    // Hits of one attack
    // ---------------------------------------------------------------

    @Test
    void hitsOfTheSameActionCloseTogetherCountUp() {
        FocusFxTracker tracker = new FocusFxTracker();

        assertEquals(1, tracker.hitOrdinal("mod:combo_3", 100));
        assertEquals(2, tracker.hitOrdinal("mod:combo_3", 104));
        assertEquals(3, tracker.hitOrdinal("mod:combo_3", 104));
    }

    @Test
    void anotherActionOrALongPauseStartsTheCountAgain() {
        FocusFxTracker tracker = new FocusFxTracker();
        tracker.hitOrdinal("mod:combo_1", 100);

        assertEquals(1, tracker.hitOrdinal("mod:combo_2", 103), "another action");
        assertEquals(1, tracker.hitOrdinal("mod:combo_2", 103 + FocusFxTracker.SAME_ATTACK_TICKS + 1), "a long pause");
    }
}
