package com.sorcery.epicfightsorcery.flash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.flash.FlashModel.Feed;
import com.sorcery.epicfightsorcery.flash.FlashModel.Stage;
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
    void twelveDifferentBlowsFillTheGauge() {
        float gauge = 0.0F;
        for (int blow = 0; blow < 12; blow++) {
            gauge = FlashModel.afterGain(gauge, FlashModel.gain(Feed.HIT, false, false, false, T));
        }
        assertEquals(1.0F, gauge, CLOSE);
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
        assertEquals(FlashModel.gain(Feed.DEFENCE, false, false, false, T), FlashModel.gain(Feed.DEFENCE, true, false, false, T), CLOSE);
    }

    @Test
    void inTheZoneTheGaugeFillsTwiceAsFast() {
        assertEquals(2 * FlashModel.gain(Feed.HIT, false, false, false, T), FlashModel.gain(Feed.HIT, false, false, true, T), CLOSE);
    }

    @Test
    void heRemembersHisLastThreeBlows() {
        List<String> blows = List.of();
        for (String blow : List.of("jab", "hook", "knee", "kick")) {
            blows = FlashModel.remember(blows, blow, T);
        }
        assertEquals(List.of("hook", "knee", "kick"), blows);
        assertFalse(FlashModel.isRepeated(blows, "jab"), "the fourth blow back is fresh again");
        assertTrue(FlashModel.isRepeated(blows, "hook"));
    }

    @Test
    void aBlowUsedAgainMovesToTheEndOfHisMemory() {
        List<String> blows = FlashModel.remember(List.of("jab", "hook", "knee"), "jab", T);
        assertEquals(List.of("hook", "knee", "jab"), blows);
    }

    @Test
    void aLockedOrSleepingGaugeTakesNothing() {
        assertTrue(FlashModel.takes(false, false));
        assertFalse(FlashModel.takes(true, false));
        assertFalse(FlashModel.takes(false, true));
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
        FlashTuning open = new FlashTuning(12.0F, 1.0F, 2.0F, 2.0F, 3.0F, 1.0F, 0.33F, 3, 1.8F, 3.0F, 20.0F, 8.0F, 0.5F, false, 2.0F);
        assertEquals(0.1F, FlashModel.afterDamage(1.0F, 0.5F, true, open), CLOSE);
    }

    @Test
    void threeIdleSecondsThenItDrainsInTwenty() {
        assertEquals(0.5F, FlashModel.drainTick(0.5F, 59, false, T), CLOSE);
        float gauge = 1.0F;
        int ticks = 0;
        while (gauge > 0.0F && ticks < 1000) {
            gauge = FlashModel.drainTick(gauge, 60 + ticks, false, T);
            ticks++;
        }
        assertEquals(400, ticks, 1);
    }

    @Test
    void timeDoesNotLowerALockedGauge() {
        assertEquals(1.0F, FlashModel.drainTick(1.0F, 500, true, T), CLOSE);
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
    void theEdgeShowsNothingUnderAThird() {
        assertEquals(Stage.NOTHING, FlashModel.stage(0.30F, false, false));
        assertEquals(Stage.EMBERS, FlashModel.stage(0.34F, false, false));
        assertEquals(Stage.FIRE, FlashModel.stage(0.70F, false, false));
        assertEquals(Stage.LOCKED, FlashModel.stage(1.0F, true, false));
        assertEquals(Stage.ASLEEP, FlashModel.stage(0.0F, false, true));
    }

    @Test
    void theFireGrowsWithinItsStage() {
        assertEquals(0.5F, FlashModel.withinStage(0.5F), 0.001F);
        assertEquals(0.0F, FlashModel.withinStage(1.0F / 3.0F), 0.001F);
        assertEquals(1.0F, FlashModel.withinStage(1.0F), CLOSE);
    }
}
