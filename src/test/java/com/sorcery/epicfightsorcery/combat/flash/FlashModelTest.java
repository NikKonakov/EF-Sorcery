package com.sorcery.epicfightsorcery.combat.flash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.flash.FlashModel.Feed;
import com.sorcery.epicfightsorcery.combat.flash.FlashModel.Stage;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The gauge of Black Flash, one rule per test. Each name is a sentence about the game, and the numbers are the ones a
 * player meets with the first values. The tests need no Minecraft: {@link FlashModel} is plain arithmetic.
 */
class FlashModelTest {
    private static final float CLOSE = 0.0001F;
    private static final FlashTuning T = FlashTuning.START;

    // =====================================================================
    // Filling
    // =====================================================================

    @Test
    void theTwelfthDifferentBlowFillsTheGaugeAndStartsTheLock() {
        float gauge = 0.0F;
        for (int blow = 1; blow <= 12; blow++) {
            float after = FlashModel.afterGain(gauge, FlashModel.gain(Feed.HIT, false, false, false, T));
            assertEquals(blow == 12, FlashModel.fills(gauge, after), "blow " + blow);
            gauge = after;
        }
        assertEquals(1.0F, gauge, 0.0F);
    }

    @Test
    void theSameSeriesOfFourOverAndOverIsNotFresh() {
        // The first time each blow is new. After that every blow of the series is among his last six.
        List<String> series = List.of("one", "two", "three", "four");
        List<String> last = List.of();
        float gauge = 0.0F;
        int blows = 0;
        while (gauge < 1.0F && blows < 200) {
            String blow = series.get(blows % 4);
            gauge = FlashModel.afterGain(gauge, FlashModel.gain(Feed.HIT, FlashModel.isRepeated(last, blow), false, false, T));
            last = FlashModel.remember(last, blow, T);
            blows++;
        }
        assertTrue(blows > 24, "mashing one series filled the gauge after " + blows + " blows");
    }

    @Test
    void sevenDifferentBlowsInTurnAreAlwaysFresh() {
        // A style has seven ordinary blows: whoever uses them all never repeats one of his last six.
        List<String> last = List.of();
        for (int blow = 0; blow < 21; blow++) {
            String name = "blow " + blow % 7;
            assertFalse(FlashModel.isRepeated(last, name), name);
            last = FlashModel.remember(last, name, T);
        }
    }

    @Test
    void theAnswerToAShotGivesAThirdOfTheGauge() {
        assertEquals(1.0F / 3.0F, FlashModel.gain(Feed.SHOT_ANSWER, true, false, false, T), CLOSE);
    }

    @Test
    void aSettingBelowNothingTakesNothingAway() {
        FlashTuning odd = new FlashTuning(12.0F, 1.0F, 2.0F, 2.0F, 3.0F, 4.0F, -5.0F, 0.33F, 6, 1.8F, 3.0F, 20.0F, 8.0F, 0.5F, true, 2.0F, 2.5F, 1.5F);
        assertEquals(FlashModel.gain(Feed.SPECIAL, false, false, false, T), FlashModel.gain(Feed.SPECIAL, false, true, false, odd), CLOSE);
        FlashTuning noNumber = new FlashTuning(Float.NaN, 1.0F, 2.0F, 2.0F, 3.0F, 4.0F, 1.0F, 0.33F, 6, 1.8F, 3.0F, 20.0F, 8.0F, 0.5F, true, 2.0F, 2.5F, 1.5F);
        assertEquals(0.0F, FlashModel.gain(Feed.HIT, false, false, false, noNumber), 0.0F);
    }

    @Test
    void theSameBlowAgainGivesAThird() {
        float fresh = FlashModel.gain(Feed.HIT, false, false, false, T);
        float again = FlashModel.gain(Feed.HIT, true, false, false, T);
        assertEquals(fresh * 0.33F, again, CLOSE);
    }

    @Test
    void onePokeRepeatedNeedsThreeTimesAsLong() {
        float gauge = FlashModel.gain(Feed.HIT, false, false, false, T);
        int pokes = 1;
        while (gauge < 1.0F) {
            gauge = FlashModel.afterGain(gauge, FlashModel.gain(Feed.HIT, true, false, false, T));
            pokes++;
        }
        assertTrue(pokes > 30, "one blow repeated filled the gauge after " + pokes);
    }

    @Test
    void aSpecialIsWorthTwoHitsAndATimedHitThree() {
        float hit = FlashModel.gain(Feed.HIT, false, false, false, T);
        assertEquals(1.0F / 12.0F, hit, CLOSE, "twelve different hits fill it");
        assertEquals(2 * hit, FlashModel.gain(Feed.SPECIAL, false, false, false, T), CLOSE);
        assertEquals(3 * hit, FlashModel.gain(Feed.TIMED_HIT, false, false, false, T), CLOSE);
        assertEquals(2 * hit, FlashModel.gain(Feed.DEFENCE, false, false, false, T), CLOSE);
    }

    @Test
    void aSeriesTakenIntoASpecialGivesOnePieceMore() {
        float hit = FlashModel.gain(Feed.HIT, false, false, false, T);
        assertEquals(3 * hit, FlashModel.gain(Feed.SPECIAL, false, true, false, T), CLOSE);
    }

    @Test
    void aParryIsNeverTheSameAgain() {
        assertEquals(2.0F / 12.0F, FlashModel.gain(Feed.DEFENCE, true, false, false, T), CLOSE, "whole, and no third of it as for the same blow again");
    }

    @Test
    void inTheZoneTheGaugeFillsTwiceAsFast() {
        assertEquals(2 * FlashModel.gain(Feed.HIT, false, false, false, T), FlashModel.gain(Feed.HIT, false, false, true, T), CLOSE);
    }

    @Test
    void heRemembersHisLastSixBlows() {
        List<String> blows = List.of();
        for (String blow : List.of("jab", "hook", "knee", "kick", "elbow", "sweep", "stomp")) {
            blows = FlashModel.remember(blows, blow, T);
        }
        assertEquals(List.of("hook", "knee", "kick", "elbow", "sweep", "stomp"), blows);
        assertFalse(FlashModel.isRepeated(blows, "jab"), "the seventh blow back is fresh again");
        assertTrue(FlashModel.isRepeated(blows, "hook"));
    }

    @Test
    void aBlowUsedAgainMovesToTheEndOfHisMemory() {
        List<String> blows = FlashModel.remember(List.of("jab", "hook", "knee"), "jab", T);
        assertEquals(List.of("hook", "knee", "jab"), blows);
    }

    @Test
    void aLockThatEndsInTheTickOfABlowLeavesHalfAndTheBlowCountsAgain() {
        // The lock ran out, so the gauge is at half and takes pieces again: the blow of that tick is not lost.
        float gauge = FlashModel.afterLock(T);
        assertTrue(FlashModel.takes(false, false, false));
        assertEquals(0.5F + 1.0F / 12.0F, FlashModel.afterGain(gauge, FlashModel.gain(Feed.HIT, false, false, false, T)), CLOSE);
    }

    @Test
    void aLockedOrSleepingGaugeTakesNothing() {
        assertTrue(FlashModel.takes(false, false, false));
        assertFalse(FlashModel.takes(true, false, false));
        assertFalse(FlashModel.takes(false, true, false));
    }

    @Test
    void inAZoneThatHasHadItsFourTheGaugeTakesNothing() {
        assertFalse(FlashModel.takes(false, false, true));
    }

    @Test
    void theEndOfTheZoneEmptiesTheGauge() {
        assertEquals(0.0F, FlashModel.whenTheZoneEnds(), 0.0F);
    }

    @Test
    void theGainThatReachesFullStartsTheLock() {
        assertTrue(FlashModel.fills(0.95F, 1.0F));
        assertFalse(FlashModel.fills(0.5F, 0.6F));
        assertFalse(FlashModel.fills(1.0F, 1.0F));
    }

    // =====================================================================
    // Lowering
    // =====================================================================

    @Test
    void aBlowWorthAThirdOfHisHeartsCostsSixtyPercent() {
        assertEquals(0.4F, FlashModel.afterDamage(1.0F, 1.0F / 3.0F, false, T), 0.001F);
        assertEquals(0.0F, FlashModel.afterDamage(0.5F, 1.0F / 3.0F, false, T), CLOSE);
    }

    @Test
    void aBlockedBlowCostsNothing() {
        assertEquals(0.7F, FlashModel.afterDamage(0.7F, 0.0F, false, T), CLOSE);
    }

    @Test
    void aLockedGaugeIsSafeFromDamage() {
        assertEquals(1.0F, FlashModel.afterDamage(1.0F, 0.5F, true, T), CLOSE);
    }

    @Test
    void theOtherReadingLetsDamageLowerALockedGauge() {
        FlashTuning open = new FlashTuning(12.0F, 1.0F, 2.0F, 2.0F, 3.0F, 4.0F, 1.0F, 0.33F, 6, 1.8F, 3.0F, 20.0F, 8.0F, 0.5F, false, 2.0F, 2.5F, 1.5F);
        assertEquals(0.1F, FlashModel.afterDamage(1.0F, 0.5F, true, open), CLOSE);
    }

    @Test
    void threeIdleSecondsThenItDrainsInTwenty() {
        float gauge = 1.0F;
        int idle = 0;
        while (gauge > 0.0F && idle < 1000) {
            idle++;
            gauge = FlashModel.drainTick(gauge, idle, false, T);
            assertTrue(idle >= 80 || gauge == 1.0F, "it drained after " + idle + " ticks");
        }
        assertEquals(60 + 400, idle);
    }

    @Test
    void aDrainingGaugeChangesOnceASecond() {
        float gauge = 1.0F;
        int changes = 0;
        for (int idle = 61; idle <= 160; idle++) {
            float after = FlashModel.drainTick(gauge, idle, false, T);
            changes += after == gauge ? 0 : 1;
            gauge = after;
        }
        assertEquals(5, changes, "five seconds are five packets to his game");
        assertEquals(0.75F, gauge, CLOSE);
    }

    @Test
    void timeDoesNotLowerALockedGauge() {
        assertEquals(1.0F, FlashModel.drainTick(1.0F, 80, true, T), CLOSE);
    }

    // =====================================================================
    // Full
    // =====================================================================

    @Test
    void aFullGaugeIsLockedForEightSeconds() {
        assertEquals(160, FlashModel.lockTicks(T));
        assertEquals(0.5F, FlashModel.lockLeft(80, T), CLOSE);
    }

    @Test
    void anUnusedLockLeavesHalfOfTheGauge() {
        assertEquals(0.5F, FlashModel.afterLock(T), CLOSE);
    }

    // =====================================================================
    // What he sees
    // =====================================================================

    @Test
    void theCornersShowNothingUnderAThird() {
        assertEquals(Stage.NOTHING, FlashModel.stage(0.30F, false, false));
        assertEquals(Stage.LOWER_CORNERS, FlashModel.stage(0.34F, false, false));
        assertEquals(Stage.ALL_CORNERS, FlashModel.stage(0.70F, false, false));
        assertEquals(Stage.LOCKED, FlashModel.stage(1.0F, true, false));
        assertEquals(Stage.ASLEEP, FlashModel.stage(0.0F, false, true));
    }

    @Test
    void theBoltsGrowWithinTheirStage() {
        assertEquals(0.5F, FlashModel.withinStage(0.5F), 0.001F);
        assertEquals(0.0F, FlashModel.withinStage(1.0F / 3.0F), 0.001F);
        assertEquals(1.0F, FlashModel.withinStage(1.0F), CLOSE);
    }

    @Test
    void inThePictureTheClipGoesOnUntilTheArmIsThere() {
        assertEquals(0.45F, FlashModel.clipStands(0.40F, 0.45F, 0.48F));
        assertEquals(0.48F, FlashModel.clipStands(0.45F, 0.50F, 0.48F));
        assertEquals(0.48F, FlashModel.clipStands(0.48F, 0.53F, 0.48F));
        assertEquals(0.60F, FlashModel.clipStands(0.60F, 0.65F, 0.48F), "a tap that came late");
    }

    /** The last bolts are whole when the gauge is, and small again only at the thirds below it. */
    @Test
    void nothingIsMoreThanFull() {
        assertEquals(1.0F, FlashModel.withinStage(1.4F), 0.0F);
        assertEquals(0.0F, FlashModel.withinStage(Float.NaN), 0.0F, "a broken value shows nothing");
    }
}
