package com.sorcery.epicfightsorcery.combat.flash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.flash.ZoneState.Turn;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** A whole Zone, tick by tick. */
class ZoneStateTest {

    private static final ZoneTuning T = RoundNumbers.ZONE;
    private static final int FREEZE = 16;

    private static ZoneState begun(Optional<FlashMove> move) {
        ZoneState zone = new ZoneState();
        zone.flashLanded(move, FREEZE, T);
        for (int tick = 1; tick < FREEZE; tick++) {
            assertEquals(Turn.NOTHING, zone.tick(T));
        }
        assertEquals(Turn.BEGINS, zone.tick(T));
        return zone;
    }

    private static int ticksUntil(ZoneState zone, Turn turn) {
        for (int tick = 1; tick < 10_000; tick++) {
            if (zone.tick(T) == turn) {
                return tick;
            }
        }
        throw new AssertionError(turn + " never came");
    }

    @Test
    void itBeginsWhenThePictureMovesAgainAndIsAsLongAsItsMoveSays() {
        ZoneState zone = new ZoneState();
        zone.flashLanded(Optional.empty(), FREEZE, T);
        assertTrue(zone.isComing() && !zone.isIn());

        assertEquals(140, ticksUntil(begun(Optional.empty()), Turn.ENDS));
        assertEquals(200, ticksUntil(begun(Optional.of(FlashMove.COUNTER_BARRAGE)), Turn.ENDS));
        assertEquals(280, ticksUntil(begun(Optional.of(FlashMove.FINAL_BLOW)), Turn.ENDS));
    }

    @Test
    void withNoFreezeItBeginsInTheNextTick() {
        ZoneState zone = new ZoneState();
        zone.flashLanded(Optional.empty(), 0, T);
        assertEquals(Turn.BEGINS, zone.tick(T));
    }

    /** For a tester: nothing ends it, and once he switches that off it runs out from its whole time. */
    @Test
    void oneWithoutEndLosesNothingAndThenRunsOutAsAnyOther() {
        ZoneState zone = begun(Optional.empty());
        ticksPass(zone, 100);
        zone.neverEnds(true);
        assertEquals(140, zone.ticksLeft());
        ZoneView told = ZoneView.of(zone, 1000L);
        for (int flash = 0; flash < 2 * T.maxFlashes(); flash++) {
            zone.waits(FREEZE);
            assertFalse(zone.standsForAPicture(), "the next one gets ready in a wind-up");
            zone.flashLanded(Optional.of(FlashMove.FINAL_BLOW), FREEZE, T);
            assertEquals(FREEZE, zone.standsTicks());
            assertTrue(zone.standsForAPicture());
            assertFalse(zone.blowTaken(T));
            zone.goesOn(60);
            ticksPass(zone, 200);
            assertFalse(zone.isFull(T));
        }
        assertEquals(told, ZoneView.of(zone, 9000L), "nothing new to send");
        assertTrue(told.isEndless());
        assertEquals(7.0F, told.secondsLeft(9000.5), 0.0F);
        zone.neverEnds(false);
        assertEquals(140, ticksUntil(zone, Turn.ENDS));
    }

    private static void ticksPass(ZoneState zone, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            assertEquals(Turn.NOTHING, zone.tick(T));
        }
    }

    /** The stance before the Brawler's glide: its time counts only when the burst comes. */
    @Test
    void itWaitsForAStanceAndTakesTheTimeBackFromOneThatWasBrokenOff() {
        ZoneState burst = begun(Optional.empty());
        ZoneState brokenOff = begun(Optional.empty());
        for (ZoneState zone : new ZoneState[] {burst, brokenOff}) {
            zone.waits(60);
            for (int tick = 0; tick < 30; tick++) {
                assertEquals(Turn.NOTHING, zone.tick(T));
            }
            assertEquals(140, zone.ticksLeft());
        }
        burst.goesOn(0);
        brokenOff.goesOn(30);
        assertEquals(140, ticksUntil(burst, Turn.ENDS));
        assertEquals(110, ticksUntil(brokenOff, Turn.ENDS));
    }

    @Test
    void aStanceThatWasBrokenOffAtItsEndLetsItEndAndOpensNone() {
        ZoneState zone = begun(Optional.empty());
        zone.waits(60);
        zone.goesOn(500);
        assertTrue(zone.isIn());
        assertEquals(Turn.ENDS, zone.tick(T));

        ZoneState none = new ZoneState();
        none.waits(60);
        none.goesOn(0);
        assertTrue(none.isAtRest() && none.standsTicks() == 0);
    }

    @Test
    void theGaugeSleepsAsLongAsTheZoneHasLasted() {
        ZoneState zone = begun(Optional.empty());
        zone.blowTaken(T);
        assertEquals(120, ticksUntil(zone, Turn.ENDS));
        assertTrue(zone.isAsleep());
        assertFalse(zone.isIn());
        assertEquals(120, ticksUntil(zone, Turn.WAKES));
        assertTrue(zone.isAtRest());
    }

    @Test
    void aFurtherOneLengthensItAndTheFourthIsTheLast() {
        ZoneState zone = begun(Optional.empty());
        assertEquals(1, zone.flashes());
        zone.tick(T);
        zone.flashLanded(Optional.of(FlashMove.FINAL_BLOW), FREEZE, T);
        assertEquals(139 + 280, zone.ticksLeft());
        assertEquals(419, zone.whole(), "the share is 1 again");
        zone.flashLanded(Optional.empty(), FREEZE, T);
        assertFalse(zone.isFull(T));
        zone.flashLanded(Optional.empty(), FREEZE, T);
        assertEquals(4, zone.flashes());
        assertTrue(zone.isFull(T));
        ticksUntil(zone, Turn.ENDS);
        assertFalse(zone.isFull(T), "the next Zone counts from nothing");
    }

    @Test
    void onlyAMoveThatIsNewInThisZoneAddsAWholeOne() {
        Optional<FlashMove> liver = Optional.of(FlashMove.LIVER_BLOW);
        ZoneState zone = begun(liver);
        assertEquals(140, zone.ticksLeft());
        assertFalse(zone.isNew(liver), "the one that opened it counts");
        zone.flashLanded(liver, 0, T);
        assertEquals(140 + 70, zone.ticksLeft());
        assertTrue(zone.isNew(Optional.empty()));
        zone.flashLanded(Optional.empty(), 0, T);
        assertEquals(210 + 140, zone.ticksLeft());
        zone.flashLanded(liver, 0, T);
        assertEquals(350 + 70, zone.ticksLeft(), "one between them makes it no new move");

        ticksUntil(zone, Turn.ENDS);
        zone.flashLanded(Optional.empty(), 0, T);
        zone.tick(T);
        assertTrue(zone.isNew(liver), "the next Zone knows nothing of the last");
    }

    @Test
    void aMoveThatHasFlashedTwiceIsToldAsUsedUpUntilTheZoneEnds() {
        ZoneState zone = begun(Optional.of(FlashMove.LIVER_BLOW));
        assertEquals(Set.of(), zone.usedUp(), "the one that opened it was the first");
        zone.flashLanded(Optional.of(FlashMove.FINAL_BLOW), 0, T);
        zone.flashLanded(Optional.empty(), 0, T);
        zone.flashLanded(Optional.of(FlashMove.LIVER_BLOW), 0, T);
        assertEquals(Set.of(FlashMove.LIVER_BLOW), zone.usedUp());
        zone.flashLanded(Optional.empty(), 0, T);
        assertEquals(Set.of(FlashMove.LIVER_BLOW), zone.usedUp(), "the end of a series has no key of its own to cross out");
        ticksUntil(zone, Turn.ENDS);
        assertEquals(Set.of(), zone.usedUp());
    }

    @Test
    void itsClockStandsInThePictureOfAFurtherOne() {
        ZoneState zone = begun(Optional.empty());
        zone.flashLanded(Optional.empty(), 10, T);
        int left = zone.ticksLeft();
        for (int tick = 0; tick < 10; tick++) {
            assertEquals(10 - tick, zone.standsTicks());
            assertEquals(10 - tick + left, zone.ticksUntilItEnds());
            assertEquals(Turn.NOTHING, zone.tick(T));
            assertEquals(left, zone.ticksLeft());
        }
        zone.tick(T);
        assertEquals(left - 1, zone.ticksLeft());
        ticksUntil(zone, Turn.ENDS);
        assertEquals(left, zone.sleepTicksLeft(), "the picture is not slept for either");
    }

    @Test
    void inAWindUpItsClockStandsAndTheNextOneGoesOnGettingReady() {
        ZoneState zone = begun(Optional.empty());
        zone.waits(20);
        assertTrue(zone.standsTicks() > 0);
        assertFalse(zone.standsForAPicture(), "no picture stands, he winds up");
        zone.goesOn(0);
        zone.flashLanded(Optional.empty(), 10, T);
        assertTrue(zone.standsForAPicture());
    }

    @Test
    void blowsEndItAndTheEndIsNoticedOnce() {
        ZoneState zone = begun(Optional.empty());
        for (int blow = 0; blow < 9; blow++) {
            zone.blowTaken(T);
        }
        assertTrue(zone.isIn());
        assertEquals(Turn.ENDS, zone.tick(T));
        assertFalse(zone.blowTaken(T), "there is nothing left to take from");
        assertEquals(Turn.WAKES, zone.tick(T), "it lasted one tick, and so does the sleep");
    }

    @Test
    void aZoneOfNoLengthIsNone() {
        ZoneTuning none = new ZoneTuning(0.0F, 7.0F, 10.0F, 0.5F, 1.0F, 4, 1.2F, 1.0F, 1.0F);
        ZoneState zone = new ZoneState();
        zone.flashLanded(Optional.empty(), FREEZE, none);
        assertTrue(zone.isAtRest());
        assertEquals(0, zone.flashes());
    }

    @Test
    void whoDiesHasNeitherZoneNorSleep() {
        ZoneState zone = begun(Optional.of(FlashMove.FINAL_BLOW));
        zone.clear();
        assertTrue(zone.isAtRest());
        assertEquals(Turn.NOTHING, zone.tick(T));
    }

    @Test
    void whoLeavesBattleModeEndsItAndTheGaugeSleepsAllTheSame() {
        ZoneState zone = begun(Optional.of(FlashMove.FINAL_BLOW));
        for (int tick = 0; tick < 30; tick++) {
            zone.tick(T);
        }
        zone.breaksOff(T);
        assertFalse(zone.isIn());
        assertEquals(30, zone.sleepTicksLeft());
        // A Zone that has not begun has nothing to sleep for.
        ZoneState coming = new ZoneState();
        coming.flashLanded(Optional.empty(), 16, T);
        coming.breaksOff(T);
        assertTrue(coming.isAtRest());
    }

    /** The fight log and the screen say "a second lost" only when one was. */
    @Test
    void aBlowThatTakesNothingFromItIsNotNamedAsOne() {
        ZoneState zone = begun(Optional.empty());
        assertTrue(zone.blowTaken(T));
        int left = zone.ticksLeft();
        ZoneTuning free = new ZoneTuning(7.0F, 10.0F, 14.0F, 0.5F, 1.0F, 4, 1.2F, 0.0F, 1.0F);
        assertFalse(zone.blowTaken(free), "the setting 0: blows cost it nothing");
        assertEquals(left, zone.ticksLeft());
        for (int blow = 0; blow < 9; blow++) {
            zone.blowTaken(T);
        }
        assertFalse(zone.blowTaken(T), "it has only its last tick, and keeps that");
    }

    /** Only with nothing to count down does the server stop asking it every tick. */
    @Test
    void whileSomethingRunsItIsNotAtRest() {
        ZoneState zone = new ZoneState();
        assertTrue(zone.isAtRest());
        zone.flashLanded(Optional.empty(), FREEZE, T);
        assertFalse(zone.isAtRest(), "it is coming");
        for (int tick = 0; tick < FREEZE; tick++) {
            zone.tick(T);
        }
        assertTrue(zone.isIn() && !zone.isAtRest());
        zone.breaksOff(T);
        zone = begun(Optional.empty());
        zone.tick(T);
        zone.breaksOff(T);
        assertFalse(zone.isAtRest(), "the gauge sleeps");
        zone.tick(T);
        assertTrue(zone.isAtRest());
    }
}
