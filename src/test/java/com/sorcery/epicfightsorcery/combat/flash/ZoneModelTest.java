package com.sorcery.epicfightsorcery.combat.flash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.flash.FlashMove.Situation;
import org.junit.jupiter.api.Test;

/** The Zone, one rule per test, with the first values. */
class ZoneModelTest {
    private static final float CLOSE = 0.0001F;
    private static final ZoneTuning T = ZoneTuning.START;

    @Test
    void theHarderTheMoveTheLongerTheZone() {
        assertEquals(140, ZoneModel.openTicks(Situation.SERIES, T));
        assertEquals(200, ZoneModel.openTicks(Situation.DEFENCE, T));
        assertEquals(280, ZoneModel.openTicks(Situation.SIGNATURE, T));
    }

    @Test
    void aRepeatedMoveAddsHalfOfTheZoneItWouldOpen() {
        assertEquals(40 + 70, ZoneModel.afterNextFlash(40, Situation.SERIES, false, T));
        assertEquals(40 + 100, ZoneModel.afterNextFlash(40, Situation.DEFENCE, false, T));
        assertEquals(40 + 140, ZoneModel.afterNextFlash(40, Situation.SIGNATURE, false, T));
    }

    @Test
    void aNewMoveAddsAWholeOne() {
        assertEquals(40 + 140, ZoneModel.afterNextFlash(40, Situation.SERIES, true, T));
        assertEquals(40 + 70, ZoneModel.afterNextFlash(40, Situation.SERIES, true, T.allAlike()));
    }

    @Test
    void inTheZoneTooTheHarderMoveGivesMore() {
        assertTrue(ZoneModel.afterNextFlash(40, Situation.SIGNATURE, false, T) > ZoneModel.afterNextFlash(40, Situation.SERIES, false, T));
    }

    @Test
    void oneZoneHoldsFourBlackFlashes() {
        assertTrue(ZoneModel.mayFlashAgain(1, T));
        assertTrue(ZoneModel.mayFlashAgain(3, T));
        assertFalse(ZoneModel.mayFlashAgain(4, T));
    }

    @Test
    void fourTimesTheSignatureBlowIsThirtyFiveSecondsBeforeAnyTimeHasRun() {
        // With no time between them, which no fight allows: each takes seconds to land.
        int ticks = ZoneModel.openTicks(Situation.SIGNATURE, T);
        for (int flashes = 1; ZoneModel.mayFlashAgain(flashes, T); flashes++) {
            ticks = ZoneModel.afterNextFlash(ticks, Situation.SIGNATURE, false, T);
        }
        assertEquals(700, ticks);
    }

    @Test
    void theLongestZoneOfAllIsThirtyEightSecondsBeforeAnyTimeHasRun() {
        // Every move of a style once: the signature blow opens it, then the ones out of his defence, out of his series, and the end of the series.
        int ticks = ZoneModel.openTicks(Situation.SIGNATURE, T);
        for (Situation next : new Situation[] {Situation.DEFENCE, Situation.SERIES, Situation.SERIES}) {
            ticks = ZoneModel.afterNextFlash(ticks, next, true, T);
        }
        assertEquals(760, ticks);
    }

    @Test
    void theShortZoneOutlastsTheQuickestSeriesAndASpecial() {
        // The Brawler's four hits at 0.31 s each and a special of about a second fit into the short Zone.
        assertTrue(ZoneModel.openTicks(Situation.SERIES, T) > Math.round((4 * 0.31F + 1.0F) * FlashModel.TICKS));
    }

    @Test
    void aBlowThatHurtsHimTakesASecond() {
        assertEquals(80, ZoneModel.afterBlowTaken(100, T));
        assertEquals(0, ZoneModel.afterBlowTaken(10, T));
    }

    @Test
    void theGaugeSleepsAsLongAsTheZoneLasted() {
        assertEquals(140, ZoneModel.sleepTicks(140, T));
    }

    @Test
    void everyBlowIsAFifthHarderInTheZoneAndOnlyThere() {
        assertEquals(1.2F, ZoneModel.damageFactor(true, T), CLOSE);
        assertEquals(1.0F, ZoneModel.damageFactor(false, T), CLOSE);
    }

    @Test
    void theRimShowsWhatIsLeft() {
        assertEquals(0.25F, ZoneModel.left(50, 200), CLOSE);
    }

    @Test
    void aLengthenedZoneFillsTheRimAgainAndBurnsDownFromThere() {
        int whole = ZoneModel.openTicks(Situation.SERIES, T);
        int left = ZoneModel.afterNextFlash(80, Situation.SIGNATURE, false, T);
        whole = ZoneModel.whole(whole, left);
        assertEquals(220, whole);
        assertEquals(1.0F, ZoneModel.left(left, whole), CLOSE);
        assertEquals(0.5F, ZoneModel.left(left - 110, whole), CLOSE);
        assertEquals(100, ZoneModel.whole(100, 60), "a Zone that only got shorter keeps its measure");
    }

    /** The share of the config: half of it is half as long, twice as much twice as long. */
    @Test
    void theSleepIsTheShareOfTheZoneThatIsSet() {
        assertEquals(100, ZoneModel.sleepTicks(200, sleeping(0.5F)));
        assertEquals(400, ZoneModel.sleepTicks(200, sleeping(2.0F)));
        assertEquals(0, ZoneModel.sleepTicks(200, sleeping(0.0F)), "0 switches the sleep off");
    }

    private static ZoneTuning sleeping(float share) {
        return new ZoneTuning(7.0F, 10.0F, 14.0F, 0.5F, 1.0F, 4, 1.2F, 1.0F, share);
    }
}
