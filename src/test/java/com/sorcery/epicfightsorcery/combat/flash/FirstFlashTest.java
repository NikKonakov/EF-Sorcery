package com.sorcery.epicfightsorcery.combat.flash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import org.junit.jupiter.api.Test;

/**
 * The first Black Flash, the one that opens the step. The tests about time work the whole distribution out, with no random
 * number: for every try they know which share of all players has had theirs by then.
 */
class FirstFlashTest {
    private static final float CLOSE = 0.0001F;
    private static final FirstFlashTuning T = FirstFlashTuning.START;

    /** The try by which this share of all players has had the first Black Flash. */
    private static int tryBy(double share, boolean alwaysTheSameMove) {
        double waiting = 1.0;
        float tries = 0.0F;
        for (int number = 1; number <= 1000; number++) {
            tries += FirstFlash.weight(alwaysTheSameMove && number > 1, T);
            waiting *= 1.0 - FirstFlash.chance(tries, number, T);
            if (1.0 - waiting >= share) {
                return number;
            }
        }
        return Integer.MAX_VALUE;
    }

    /** Minutes of real fighting for that many tries, when every try comes as soon as it may. */
    private static float minutes(int tries) {
        return tries * T.gapSeconds() / 60.0F;
    }

    @Test
    void halfOfAllPlayersHaveItAfterSixMinutesOfFighting() {
        assertEquals(12, tryBy(0.5, false));
        assertEquals(6.0F, minutes(tryBy(0.5, false)), CLOSE);
    }

    @Test
    void nineOfTenHaveItAfterTenAndAHalfMinutes() {
        assertEquals(21, tryBy(0.9, false));
    }

    @Test
    void theUnluckyOneOfAHundredHasItAfterFourteenAndAHalfMinutes() {
        assertEquals(29, tryBy(0.99, false));
    }

    @Test
    void nobodyWaitsLongerThanTwentyMinutesOfFighting() {
        assertEquals(1.0F, FirstFlash.chance(40.0F, 40, T), 0.0F);
        assertTrue(tryBy(1.0, false) <= 40);
        assertEquals(20.0F, minutes(40), CLOSE);
    }

    @Test
    void theFirstTryIsOneInAHundred() {
        assertEquals(0.01F, FirstFlash.chance(FirstFlash.weight(false, T), 1, T), CLOSE);
    }

    @Test
    void oneMoveOverAndOverTakesHalfAsLongAgain() {
        assertEquals(18, tryBy(0.5, true), "half of the players who use one move only have it after nine minutes");
        assertEquals(35, tryBy(0.9, true));
    }

    @Test
    void theCeilingHoldsForOneMoveOverAndOverToo() {
        assertEquals(40, tryBy(1.0, true));
        assertEquals(1.0F, FirstFlash.chance(1.0F + 39 * FirstFlash.weight(true, T), 40, T), 0.0F);
        assertTrue(FirstFlash.chance(1.0F + 38 * FirstFlash.weight(true, T), 39, T) < 0.2F);
    }

    @Test
    void aTryCountsOnlyAgainstARealEnemy() {
        assertTrue(FirstFlash.counts(true, 100_000, T));
        assertFalse(FirstFlash.counts(false, 100_000, T), "a dummy, or a mob that never fought back");
    }

    @Test
    void afterATryTheNextCountsOnlyThirtySecondsOfFightingLater() {
        assertFalse(FirstFlash.counts(true, 599, T));
        assertTrue(FirstFlash.counts(true, 600, T));
    }

    @Test
    void theSameKindOfBlowAsLastTimeIsAThirdOfATry() {
        assertEquals(1.0F, FirstFlash.weight(false, T), CLOSE);
        assertEquals(0.33F, FirstFlash.weight(true, T), CLOSE);
    }

    @Test
    void aTimedHitAndADeliveringMoveAreBothTriesAtMasteryWhileTheStepIsClosed() {
        assertTrue(FirstFlash.isATry(false, true, true, false, T));
        assertTrue(FirstFlash.isATry(false, true, false, true, T));
        assertFalse(FirstFlash.isATry(false, true, false, false, T), "an ordinary blow without a timed hit");
        assertFalse(FirstFlash.isATry(true, true, true, true, T), "the step is open: the gauge decides");
        assertFalse(FirstFlash.isATry(false, false, true, true, T), "not at Mastery yet");
    }

    @Test
    void theCarrierIsASetting() {
        FirstFlashTuning timed = new FirstFlashTuning(FirstFlash.Carrier.TIMED_HIT, 0.01F, 40, 30.0F, 0.33F, true);
        FirstFlashTuning moves = new FirstFlashTuning(FirstFlash.Carrier.DELIVERING_MOVE, 0.01F, 40, 30.0F, 0.33F, true);
        assertTrue(FirstFlash.isATry(false, true, true, false, timed));
        assertFalse(FirstFlash.isATry(false, true, false, true, timed));
        assertTrue(FirstFlash.isATry(false, true, false, true, moves));
        assertFalse(FirstFlash.isATry(false, true, true, false, moves));
    }

    @Test
    void onlyAMoveOfHisOwnStyleIsADeliveringMove() {
        assertTrue(FirstFlash.isDelivering(FightingStyle.STEP_IN, SpecialHit.FINAL_BLOW));
        assertFalse(FirstFlash.isDelivering(FightingStyle.STEP_IN, SpecialHit.KNEE_UP), "not a delivering move");
        assertFalse(FirstFlash.isDelivering(FightingStyle.BRACED, SpecialHit.FINAL_BLOW), "another style's move");
    }

    @Test
    void theTriesRememberTheLastBlowAndWhenItWas() {
        FlashTries tries = FlashTries.NONE;
        assertEquals(Integer.MAX_VALUE, tries.since(5000), "before the first one there is nothing to wait for");
        tries = tries.with("timed hit", 1000, T);
        assertEquals(0.01F, tries.chance(T), CLOSE);
        assertEquals(400, tries.since(1400));
        assertEquals(0, tries.since(1000), "two blows of one tick");
        assertEquals(Integer.MAX_VALUE, tries.since(200), "a test command has set the clock back");
        tries = tries.with("timed hit", 1600, T);
        assertEquals(0.0133F, tries.chance(T), CLOSE);
        tries = tries.with("special HAMMER", 2200, T);
        assertEquals(0.0233F, tries.chance(T), CLOSE);
        assertEquals(3, tries.counted());
    }

    @Test
    void aSaveEditedByHandGivesNothingAway() {
        FlashTries strange = new FlashTries(-5, Float.NaN, "", -1);
        assertEquals(FlashTries.NONE, strange);
        assertEquals(2.0F, new FlashTries(2, 900.0F, "", 0).weighed(), 0.0F);
    }

    @Test
    void theRollDecides() {
        assertTrue(FirstFlash.happens(0.10F, 0.0999F));
        assertFalse(FirstFlash.happens(0.10F, 0.10F));
        assertTrue(FirstFlash.happens(1.0F, 0.9999F));
        assertFalse(FirstFlash.happens(0.0F, 0.0F));
    }

    @Test
    void withAClosedStepAFullGaugeDeliversNothing() {
        assertFalse(FlashStrike.delivers(true, false, FightingStyle.STEP_IN, SpecialHit.FINAL_BLOW, true));
    }
}
