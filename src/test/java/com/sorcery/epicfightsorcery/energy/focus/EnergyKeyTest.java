package com.sorcery.epicfightsorcery.energy.focus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EnergyKeyTest {

    /** {@code energyKey.pressLastsSeconds} of the config's defaults, in ticks. */
    private static final int LASTS = 60;

    private static final boolean IDLE = false;
    private static final boolean BUSY = true;
    private static final boolean HOLD = false;
    private static final boolean SWITCH = true;

    @Test
    void aKeyNobodyTouchedGivesNothing() {
        EnergyKey key = new EnergyKey();
        assertFalse(key.isOn(0L, LASTS, HOLD));
        assertFalse(key.isOn(1000L, LASTS, HOLD));
        assertFalse(key.isWaiting(1000L, LASTS));
        assertFalse(key.isHeld());
    }

    @Test
    void aShortPressWaitsThreeSecondsAndThenGoesOut() {
        EnergyKey key = new EnergyKey();
        assertEquals(EnergyKey.Press.ON, key.down(100L, LASTS, IDLE, HOLD));
        key.up();
        assertTrue(key.isOn(101L, LASTS, HOLD));
        assertTrue(key.isOn(159L, LASTS, HOLD), "one tick before the three seconds are over");
        assertFalse(key.isOn(160L, LASTS, HOLD), "three seconds after the press");
        assertFalse(key.isWaiting(160L, LASTS));
    }

    @Test
    void aPressIsUsedUpByTheFirstThingItGoesInto() {
        EnergyKey key = new EnergyKey();
        key.down(100L, LASTS, IDLE, HOLD);
        key.up();
        key.used();
        assertFalse(key.isOn(110L, LASTS, HOLD), "the second blow after one press");
    }

    /** For a special the Focus takes a moment to come. Every press begins anew, a timed hit too, and whoever holds the key has it. */
    @Test
    void theFocusOfAPressIsThereAMomentLater() {
        int windUp = 5;
        EnergyKey key = new EnergyKey();
        assertEquals(0, key.ticksUntilItIsThere(100L, windUp), "a key nobody touched has nothing on its way");
        key.down(100L, LASTS, IDLE, HOLD);
        assertEquals(5, key.ticksUntilItIsThere(100L, windUp));
        assertEquals(1, key.ticksUntilItIsThere(104L, windUp));
        assertEquals(0, key.ticksUntilItIsThere(105L, windUp));
        assertEquals(0, key.ticksUntilItIsThere(100L, 0), "without a wind-up it is there at once");
        assertTrue(key.isOn(100L, LASTS, HOLD), "a blow does not wait for it");
        key.itIsThere();
        assertEquals(0, key.ticksUntilItIsThere(101L, windUp), "a special has counted the ticks itself");
        key.up();
        key.down(120L, LASTS, BUSY, HOLD);
        assertEquals(0, key.ticksUntilItIsThere(120L, windUp), "a second press while the first one still waits takes nothing back");
        key.up();
        key.down(200L, LASTS, BUSY, HOLD);
        assertEquals(5, key.ticksUntilItIsThere(200L, windUp), "the next press begins anew");
        key.downForATimedHit(300L);
        assertEquals(3, key.ticksUntilItIsThere(302L, windUp), "held on after a timed hit");
        assertEquals(0, key.ticksUntilItIsThere(50L, windUp), "a clock that was set back holds nothing up");
    }

    /** With the switch the energy stays on through a press in the middle of a blow and through a timed hit, so nothing begins anew. */
    @Test
    void theSwitchThatIsOnCallsNothingAnew() {
        int windUp = 5;
        EnergyKey key = new EnergyKey();
        key.down(100L, LASTS, IDLE, SWITCH);
        key.up();
        assertEquals(2, key.ticksUntilItIsThere(103L, windUp));
        key.downForATimedHit(140L);
        assertEquals(0, key.ticksUntilItIsThere(140L, windUp), "a timed hit with the switch on");
        key.up();
        key.down(160L, LASTS, BUSY, SWITCH);
        key.turnedOutATimedHit();
        assertEquals(0, key.ticksUntilItIsThere(160L, windUp), "a press that turned out a timed hit");
        key.up();
        key.down(200L, LASTS, IDLE, SWITCH);
        key.up();
        key.down(220L, LASTS, IDLE, SWITCH);
        assertEquals(5, key.ticksUntilItIsThere(220L, windUp), "off and on again");
    }

    /** A miss never calls "used": the press is still there for the hit that follows. */
    @Test
    void aMissLeavesThePressWaiting() {
        EnergyKey key = new EnergyKey();
        key.down(100L, LASTS, IDLE, HOLD);
        key.up();
        assertTrue(key.isOn(130L, LASTS, HOLD), "the hit one and a half seconds after the press, after a miss");
    }

    @Test
    void aSecondPressTakesTheFirstBack() {
        EnergyKey key = new EnergyKey();
        key.down(100L, LASTS, IDLE, HOLD);
        key.up();
        assertEquals(EnergyKey.Press.TAKEN_BACK, key.down(120L, LASTS, IDLE, HOLD));
        assertFalse(key.isOn(120L, LASTS, HOLD), "the key is still down for the press that took it back, and gives nothing");
        key.up();
        assertFalse(key.isOn(121L, LASTS, HOLD));
        // And the third press is a first one again.
        assertEquals(EnergyKey.Press.ON, key.down(140L, LASTS, IDLE, HOLD));
        key.up();
        assertTrue(key.isOn(141L, LASTS, HOLD));
    }

    /** Whoever has armed a blow and presses again while it flies loses nothing: that is the timed hit to come. */
    @Test
    void nothingIsTakenBackWhileABlowIsUnderWay() {
        EnergyKey key = new EnergyKey();
        key.down(100L, LASTS, IDLE, HOLD);
        key.up();
        assertEquals(EnergyKey.Press.ON, key.down(110L, LASTS, BUSY, HOLD));
        key.up();
        assertTrue(key.isOn(111L, LASTS, HOLD));
        // The press counts from the second one now.
        assertTrue(key.isOn(165L, LASTS, HOLD));
        assertFalse(key.isOn(170L, LASTS, HOLD));
    }

    @Test
    void aHeldKeyGivesEnergyToEverythingForAsLongAsItIsHeld() {
        EnergyKey key = new EnergyKey();
        key.down(100L, LASTS, IDLE, HOLD);
        assertTrue(key.isHeld());
        key.used();
        assertTrue(key.isOn(110L, LASTS, HOLD), "the second blow while the key is held");
        assertTrue(key.isOn(100L + 10 * LASTS, LASTS, HOLD), "long after the press, still held");
        key.used();
        key.up();
        assertFalse(key.isOn(100L + 10 * LASTS + 1, LASTS, HOLD), "let go after it was used");
    }

    /** Held for a second and let go with nothing used: the rest of the three seconds is still there. */
    @Test
    void lettingGoEarlyLeavesTheRestOfThePress() {
        EnergyKey key = new EnergyKey();
        key.down(100L, LASTS, IDLE, HOLD);
        key.up();
        assertTrue(key.isOn(140L, LASTS, HOLD));
        assertFalse(key.isOn(161L, LASTS, HOLD));
    }

    @Test
    void aPressThatHasGoneOutIsNotTakenBackByTheNextOne() {
        EnergyKey key = new EnergyKey();
        key.down(100L, LASTS, IDLE, HOLD);
        key.up();
        assertEquals(EnergyKey.Press.ON, key.down(200L, LASTS, IDLE, HOLD), "the old press went out at 160");
        key.up();
        assertTrue(key.isOn(201L, LASTS, HOLD));
    }

    @Test
    void aClockSetBackHoldsNoPressForEver() {
        EnergyKey key = new EnergyKey();
        key.down(1000L, LASTS, IDLE, HOLD);
        key.up();
        assertFalse(key.isOn(10L, LASTS, HOLD));
    }

    @Test
    void withTheSwitchAPressTurnsItOnAndThenNextOneOff() {
        EnergyKey key = new EnergyKey();
        assertEquals(EnergyKey.Press.ON, key.down(100L, LASTS, IDLE, SWITCH));
        key.up();
        assertTrue(key.isLatched());
        key.used();
        assertTrue(key.isOn(100L + 10 * LASTS, LASTS, SWITCH), "no time limit, and a blow does not turn it off");
        assertEquals(EnergyKey.Press.TAKEN_BACK, key.down(900L, LASTS, IDLE, SWITCH));
        assertFalse(key.isOn(900L, LASTS, SWITCH), "the key is still down, but the switch is off");
        key.up();
        assertFalse(key.isOn(901L, LASTS, SWITCH));
    }

    @Test
    void theSwitchStaysOnWhileABlowIsUnderWay() {
        EnergyKey key = new EnergyKey();
        key.down(100L, LASTS, IDLE, SWITCH);
        key.up();
        assertEquals(EnergyKey.Press.ON, key.down(110L, LASTS, BUSY, SWITCH));
        assertTrue(key.isOn(111L, LASTS, SWITCH));
    }

    /** The setting is changed in the middle of a game: nothing of the other way is left over. */
    @Test
    void changingTheSettingLeavesNothingOn() {
        EnergyKey key = new EnergyKey();
        key.down(100L, LASTS, IDLE, SWITCH);
        key.up();
        assertFalse(key.isOn(101L, LASTS, HOLD), "the switch was on, and now the key has to be held");
        key.down(110L, LASTS, IDLE, HOLD);
        key.up();
        assertFalse(key.isOn(111L, LASTS, SWITCH), "a press waits, and now the switch counts");
        assertFalse(key.isLatched());
    }

    @Test
    void thePlayersGameIsToldOnceForEachChange() {
        EnergyKey key = new EnergyKey();
        assertFalse(key.wasToldOn(), "nothing was told yet");
        assertTrue(key.tell(false), "a new key, as after a respawn, has told nothing yet");
        assertFalse(key.tell(false));
        assertFalse(key.wasToldOn());
        assertTrue(key.tell(true));
        assertFalse(key.tell(true));
        assertTrue(key.wasToldOn());
        assertTrue(key.tell(false));
        assertFalse(key.wasToldOn());
    }

    @Test
    void aKeyThatStaysDownAfterTakingBackIsHeld() {
        EnergyKey key = new EnergyKey();
        key.down(100L, LASTS, IDLE, HOLD);
        key.up();
        // He does not hit, presses again within the three seconds, and keeps the key down.
        assertEquals(EnergyKey.Press.TAKEN_BACK, key.down(120L, LASTS, IDLE, HOLD));
        assertFalse(key.isOn(120L, LASTS, HOLD));
        assertFalse(key.isOn(120L + EnergyKey.TAP_TICKS - 1, LASTS, HOLD), "still a tap: a blow that lands now stays plain");
        assertTrue(key.isOn(120L + EnergyKey.TAP_TICKS, LASTS, HOLD), "longer than a tap: he is holding the key");
        assertTrue(key.isOn(400L, LASTS, HOLD), "and for as long as he holds it");
        key.used();
        assertTrue(key.isOn(401L, LASTS, HOLD), "a held key gives energy to every blow");
        key.up();
        assertFalse(key.isOn(402L, LASTS, HOLD), "nothing waits after it: the press that took back was no new press");
    }

    @Test
    void aTapThatTakesBackGivesNothingAfterItEither() {
        EnergyKey key = new EnergyKey();
        key.down(100L, LASTS, IDLE, HOLD);
        key.up();
        key.down(120L, LASTS, IDLE, HOLD);
        key.up();
        assertFalse(key.isOn(120L + EnergyKey.TAP_TICKS, LASTS, HOLD), "the key is up: the time of a hold means nothing");
    }

    @Test
    void aKeyKnowsHowLongAgoItWentDown() {
        EnergyKey key = new EnergyKey();
        assertEquals(-1L, key.ticksSinceDown(500L), "nobody has pressed it yet");
        key.down(100L, LASTS, IDLE, HOLD);
        assertEquals(0L, key.ticksSinceDown(100L));
        key.up();
        assertEquals(3L, key.ticksSinceDown(103L), "also after it came up");
        assertEquals(-1L, key.ticksSinceDown(50L), "a clock that was set back");
    }

    @Test
    void aShortTapThatTimedABlowGivesNothingToWhatFollows() {
        EnergyKey key = new EnergyKey();
        key.downForATimedHit(100L);
        assertTrue(key.isHeld());
        assertFalse(key.isWaiting(100L, LASTS), "it waits for no further blow");
        key.up();
        assertFalse(key.isOn(102L, LASTS, HOLD), "the key is up again: the leap or blow that follows is plain");
        assertEquals(EnergyKey.Press.ON, key.down(110L, LASTS, IDLE, HOLD), "the next press is a new one and takes nothing back");
    }

    @Test
    void aFingerThatStaysOnTheKeyAfterATimedHitIsHoldingItAtOnce() {
        // The author: a tap times the punch, and a key that stays down gives energy to what follows.
        EnergyKey key = new EnergyKey();
        key.downForATimedHit(100L);
        assertTrue(key.isOn(100L, LASTS, HOLD), "a leap that begins in the same tick gets energy");
        assertTrue(key.isOn(101L, LASTS, HOLD));
        assertTrue(key.isOn(140L, LASTS, HOLD), "and for as long as it stays down");
        key.up();
        assertFalse(key.isOn(141L, LASTS, HOLD), "let go, it gives nothing more");
    }

    @Test
    void aTimedHitTakesAWaitingPressWithIt() {
        EnergyKey key = new EnergyKey();
        key.down(100L, LASTS, IDLE, HOLD);
        key.up();
        assertTrue(key.isWaiting(103L, LASTS));
        key.downForATimedHit(104L);
        key.up();
        assertFalse(key.isWaiting(105L, LASTS), "one tap, one blow: nothing is left for the next one");
    }

    @Test
    void aTimedHitLeavesTheSwitchAsItIs() {
        EnergyKey key = new EnergyKey();
        key.down(100L, LASTS, IDLE, SWITCH);
        key.up();
        key.downForATimedHit(140L);
        key.up();
        assertTrue(key.isOn(141L, LASTS, SWITCH), "the switch was on and stays on");

        EnergyKey off = new EnergyKey();
        off.downForATimedHit(140L);
        off.up();
        assertFalse(off.isOn(141L, LASTS, SWITCH), "the switch was off and stays off");
    }

    @Test
    void oneTapTimesOneBlow() {
        EnergyKey key = new EnergyKey();
        key.downForATimedHit(100L);
        // A next blow that touches a tick later asks whether a tap came just before it: not this one.
        assertEquals(-1L, key.ticksSinceDown(100L));
        assertEquals(-1L, key.ticksSinceDown(101L));
        key.up();
        key.down(110L, LASTS, IDLE, HOLD);
        assertEquals(1L, key.ticksSinceDown(111L), "a new press counts again");
    }

    @Test
    void aPressJustBeforeTheTouchThatTurnsOutATimedHitIsUsedUpToo() {
        EnergyKey key = new EnergyKey();
        key.down(100L, LASTS, IDLE, HOLD);
        key.used();
        key.turnedOutATimedHit();
        assertEquals(-1L, key.ticksSinceDown(101L), "it times no second blow");
        assertFalse(key.isWaiting(101L, LASTS), "as a press it is used up");
        assertTrue(key.isOn(101L, LASTS, HOLD), "a finger that stays is holding the key, at once");
        key.up();
        assertFalse(key.isOn(102L, LASTS, HOLD), "let go, the next blow is plain");
    }

    @Test
    void aTimedHitJustBeforeTheTouchPutsTheSwitchBack() {
        EnergyKey off = new EnergyKey();
        off.down(100L, LASTS, IDLE, SWITCH);
        assertTrue(off.isOn(100L, LASTS, SWITCH), "the press turned the switch on, as any press does");
        off.turnedOutATimedHit();
        assertFalse(off.isOn(101L, LASTS, SWITCH), "it was off before the tap and is off after it");

        EnergyKey on = new EnergyKey();
        on.down(100L, LASTS, IDLE, SWITCH);
        on.up();
        on.down(140L, LASTS, BUSY, SWITCH);
        on.turnedOutATimedHit();
        assertTrue(on.isOn(141L, LASTS, SWITCH), "it was on before the tap and stays on");
    }

    @Test
    void theKeyKnowsWhetherThePressBeforeTimedNothing() {
        EnergyKey key = new EnergyKey();
        assertEquals(-1L, key.ticksFromThePressBefore(), "nobody has pressed it yet");
        key.down(100L, LASTS, IDLE, HOLD);
        assertEquals(-1L, key.ticksFromThePressBefore(), "the first press has none before it");
        key.up();
        key.down(104L, LASTS, BUSY, HOLD);
        assertEquals(4L, key.ticksFromThePressBefore(), "the press before timed nothing");
        key.up();
        key.downForATimedHit(120L);
        assertEquals(16L, key.ticksFromThePressBefore());
        key.up();
        key.down(124L, LASTS, BUSY, HOLD);
        assertEquals(-1L, key.ticksFromThePressBefore(), "the press before was a timed hit: it holds nothing off");
    }

    /** The switch was off: the press that turns it on in the middle of a blow is a new call, like any other. */
    @Test
    void theSwitchTurnedOnInTheMiddleOfABlowCallsAnew() {
        EnergyKey key = new EnergyKey();
        key.down(100L, LASTS, BUSY, SWITCH);
        assertEquals(5, key.ticksUntilItIsThere(100L, 5));
    }

    /** With the switch on a press that times a hit changes nothing. Without it the finger holds the key from that press on. */
    @Test
    void aPressThatTurnsOutATimedHitKeepsItsOwnMomentWithoutTheSwitch() {
        EnergyKey key = new EnergyKey();
        key.down(100L, LASTS, IDLE, HOLD);
        key.itIsThere();
        key.up();
        key.used();
        key.down(200L, LASTS, BUSY, HOLD);
        key.turnedOutATimedHit();
        assertEquals(3, key.ticksUntilItIsThere(202L, 5), "and not at once, as if it had been on since the first press");
    }
}
