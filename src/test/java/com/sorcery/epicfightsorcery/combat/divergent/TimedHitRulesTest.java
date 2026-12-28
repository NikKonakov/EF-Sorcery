package com.sorcery.epicfightsorcery.combat.divergent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.divergent.TimedHitRules.Tap;
import com.sorcery.epicfightsorcery.combat.divergent.TimedHitRules.Tuning;
import com.sorcery.epicfightsorcery.combat.fist.OrdinaryHit;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.energy.focus.EnergyKey;
import org.junit.jupiter.api.Test;

class TimedHitRulesTest {

    /** The config's defaults: 0.15 s after the touch, one tick before it, up to 0.15 s for lag, half a second of pause after a miss, one and a half times the damage. */
    private static final Tuning USUAL = new Tuning(true, 0.15F, 0.05F, 0.15F, 0.5F, 1.5F);

    private static final long TOUCH = 1000L;

    private static final boolean FIST = true;
    private static final boolean WEAPON = false;
    private static final boolean ORDINARY = false;
    private static final boolean SPECIAL = true;
    private static final boolean MOB = true;
    private static final boolean PLAYER = false;
    private static final boolean LIVES = true;
    private static final boolean DEAD = false;

    private static Tap tap(long at, int pingMillis) {
        return TimedHitRules.judge(at, TOUCH, TimedHitRules.closesAt(TOUCH, pingMillis, USUAL), USUAL);
    }

    @Test
    void onlyAnOrdinaryFistBlowOfMasteryOnALivingMobCanBeTimed() {
        assertTrue(TimedHitRules.canBeTimed(USUAL, StyleStep.MASTERY, FIST, ORDINARY, MOB, 3.75F, LIVES));
        assertFalse(TimedHitRules.canBeTimed(USUAL, StyleStep.RHYTHM, FIST, ORDINARY, MOB, 3.75F, LIVES), "the step before Mastery");
        assertFalse(TimedHitRules.canBeTimed(USUAL, StyleStep.LAG, FIST, ORDINARY, MOB, 3.75F, LIVES));
        assertFalse(TimedHitRules.canBeTimed(USUAL, StyleStep.MASTERY, WEAPON, ORDINARY, MOB, 3.75F, LIVES));
        assertFalse(TimedHitRules.canBeTimed(USUAL, StyleStep.MASTERY, FIST, SPECIAL, MOB, 3.75F, LIVES));
        assertFalse(TimedHitRules.canBeTimed(USUAL, StyleStep.MASTERY, FIST, ORDINARY, PLAYER, 3.75F, LIVES));
        assertFalse(TimedHitRules.canBeTimed(USUAL, StyleStep.MASTERY, FIST, ORDINARY, MOB, 0.0F, LIVES), "a blow that took nothing");
        assertFalse(TimedHitRules.canBeTimed(USUAL, StyleStep.MASTERY, FIST, ORDINARY, MOB, 3.75F, DEAD), "the punch killed by itself");
    }

    @Test
    void everyOrdinaryAttackButTheZoneAndThePunishCanBeTimed() {
        // The author: "all but the Zone". The Punish never carried energy.
        for (OrdinaryHit blow : OrdinaryHit.values()) {
            boolean leftOut = blow == OrdinaryHit.ZONE || blow == OrdinaryHit.PUNISH;
            assertEquals(!leftOut, TimedHitRules.canBeTimed(blow), blow.name());
        }
        assertTrue(TimedHitRules.canBeTimed(OrdinaryHit.SPRINT), "the hit out of a run");
        assertTrue(TimedHitRules.canBeTimed(OrdinaryHit.AIR), "the hit in the air");
        assertTrue(TimedHitRules.canBeTimed(OrdinaryHit.COUNTER), "the counter");
    }

    @Test
    void onceASpecialHasBegunTheKeyIsTheSpecials() {
        assertTrue(TimedHitRules.goesToTheBlow(Tap.TIMED, false));
        assertFalse(TimedHitRules.goesToTheBlow(Tap.TIMED, true), "inside the window of the punch before the special");
        assertFalse(TimedHitRules.goesToTheBlow(Tap.LATE, false));
        assertFalse(TimedHitRules.goesToTheBlow(Tap.EARLY, false));
        assertFalse(TimedHitRules.goesToTheBlow(Tap.NOT_MEANT, false));
    }

    @Test
    void switchedOffNothingCanBeTimed() {
        Tuning off = new Tuning(false, 0.15F, 0.05F, 0.15F, 0.5F, 1.5F);
        assertFalse(TimedHitRules.canBeTimed(off, StyleStep.MASTERY, FIST, ORDINARY, MOB, 3.75F, LIVES));
    }

    @Test
    void theWindowOpensAtTheTouchAndLastsThreeTicks() {
        // 0.15 s are three ticks: what the author was told, and no tick more without lag.
        assertEquals(TOUCH + 3, TimedHitRules.closesAt(TOUCH, 0, USUAL));
        assertEquals(Tap.TIMED, tap(TOUCH, 0), "in the tick of the touch");
        assertEquals(Tap.TIMED, tap(TOUCH + 1, 0));
        assertEquals(Tap.TIMED, tap(TOUCH + 3, 0), "the last tick");
        assertEquals(Tap.LATE, tap(TOUCH + 4, 0), "one tick after the window");
    }

    @Test
    void oneTickBeforeTheTouchCountsAndTwoDoNot() {
        assertEquals(Tap.TIMED, tap(TOUCH - 1, 0));
        assertEquals(Tap.EARLY, tap(TOUCH - 2, 0), "the Brawler's click and the key together: his fist lands two ticks later");
        assertEquals(Tap.EARLY, tap(TOUCH - 3, 0), "a tenth of a second before the window: still told as early");
    }

    @Test
    void energyFirstAndThenTheBlowIsNoMiss() {
        // The ordinary strengthened attack: the key goes down, then the click, and the fist lands 0.2 s or more later.
        assertEquals(Tap.NOT_MEANT, tap(TOUCH - 4, 0));
        assertEquals(Tap.NOT_MEANT, tap(TOUCH - 10, 0));
    }

    @Test
    void aKeyThatWentDownLongAgoWasNotMeantForThisBlow() {
        assertEquals(Tap.NOT_MEANT, tap(TOUCH - 400, 0), "a held key");
        assertEquals(Tap.LATE, tap(TOUCH + 3 + 10, 0), "half a second after the window: still told as late");
        assertEquals(Tap.NOT_MEANT, tap(TOUCH + 3 + 11, 0), "a press for the next blow");
    }

    @Test
    void theWindowIsLongerByTheWayThereAndBack() {
        assertEquals(TOUCH + 5, TimedHitRules.closesAt(TOUCH, 100, USUAL), "a ping of 100 ms are two ticks");
        assertEquals(TOUCH + 4, TimedHitRules.closesAt(TOUCH, 20, USUAL), "part of a tick moves the tap into the next one");
        assertEquals(Tap.TIMED, tap(TOUCH + 5, 100));
        assertEquals(Tap.LATE, tap(TOUCH + 5, 0), "the same tap without lag is late");
    }

    @Test
    void theWayThereAndBackAddsNoMoreThanTheSettingAllows() {
        assertEquals(TOUCH + 6, TimedHitRules.closesAt(TOUCH, 150, USUAL));
        assertEquals(TOUCH + 6, TimedHitRules.closesAt(TOUCH, 2000, USUAL), "a ping of two seconds gets no more than one of 150 ms");
        assertEquals(TOUCH + 3, TimedHitRules.closesAt(TOUCH, -50, USUAL), "a ping the game reports below zero counts as none");
        Tuning noLag = new Tuning(true, 0.15F, 0.05F, 0.0F, 0.5F, 1.5F);
        assertEquals(TOUCH + 3, TimedHitRules.closesAt(TOUCH, 200, noLag), "with the setting at 0 the window never grows");
    }

    @Test
    void theWholeWindowWithoutLagIsFiveTicks() {
        // One before the touch, the touch, three after it. Wider than that and mashing the key would time every blow.
        int counted = 0;
        for (long at = TOUCH - 20; at <= TOUCH + 20; at++) {
            if (tap(at, 0) == Tap.TIMED) {
                counted++;
            }
        }
        assertEquals(5, counted);
    }

    @Test
    void aWindowOfNoLengthLeavesOnlyTheTickOfTheTouch() {
        Tuning none = new Tuning(true, 0.0F, 0.0F, 0.0F, 0.5F, 1.5F);
        long closes = TimedHitRules.closesAt(TOUCH, 100, none);
        assertEquals(TOUCH, closes);
        assertEquals(Tap.TIMED, TimedHitRules.judge(TOUCH, TOUCH, closes, none));
        assertEquals(Tap.EARLY, TimedHitRules.judge(TOUCH - 1, TOUCH, closes, none));
        assertEquals(Tap.LATE, TimedHitRules.judge(TOUCH + 1, TOUCH, closes, none));
    }

    @Test
    void aTesterIsToldByHowMuchATapMissed() {
        long closes = TimedHitRules.closesAt(TOUCH, 0, USUAL);
        assertEquals(0L, TimedHitRules.ticksOff(TOUCH, TOUCH, closes, USUAL));
        assertEquals(0L, TimedHitRules.ticksOff(TOUCH - 1, TOUCH, closes, USUAL), "the early tick is inside");
        assertEquals(0L, TimedHitRules.ticksOff(closes, TOUCH, closes, USUAL));
        assertEquals(1L, TimedHitRules.ticksOff(TOUCH - 2, TOUCH, closes, USUAL));
        assertEquals(3L, TimedHitRules.ticksOff(TOUCH - 4, TOUCH, closes, USUAL));
        assertEquals(2L, TimedHitRules.ticksOff(closes + 2, TOUCH, closes, USUAL));
    }

    @Test
    void theEnergyOfATimedHitIsWorthOneAndAHalfTimesAsMuch() {
        // Mastery in Balanced: a quarter of the Focus carries 3 damage a second later, 4.5 with the fist.
        assertEquals(4.5F, TimedHitRules.damage(3.0F, USUAL), 1.0E-4F);
        assertEquals(0.0F, TimedHitRules.damage(0.0F, USUAL), 1.0E-4F);
    }

    @Test
    void aFactorBelowOneNeverMakesTheTimedHitWeakerThanTheLateOne() {
        assertEquals(3.0F, TimedHitRules.damage(3.0F, new Tuning(true, 0.15F, 0.05F, 0.15F, 0.5F, 0.5F)), 1.0E-4F);
    }

    // =====================================================================
    // The pause after a miss
    // =====================================================================

    @Test
    void afterAPressThatTimedNothingNoTapCountsForHalfASecond() {
        assertTrue(TimedHitRules.isHeldOff(0L, USUAL), "two presses in one tick");
        assertTrue(TimedHitRules.isHeldOff(5L, USUAL));
        assertTrue(TimedHitRules.isHeldOff(9L, USUAL), "one tick before the half second is over");
        assertFalse(TimedHitRules.isHeldOff(10L, USUAL), "half a second after the miss");
        assertFalse(TimedHitRules.isHeldOff(-1L, USUAL), "the press before was a timed hit, or there was none");
    }

    @Test
    void withThePauseAtZeroNothingIsHeldOff() {
        Tuning noPause = new Tuning(true, 0.15F, 0.05F, 0.15F, 0.0F, 1.5F);
        assertFalse(TimedHitRules.isHeldOff(0L, noPause));
        assertFalse(TimedHitRules.isHeldOff(3L, noPause));
    }

    /** Twenty blows, one every half second: the pace of a fast series. */
    private static final int BLOWS = 20;
    private static final int BETWEEN_BLOWS = 10;

    /**
     * How many of the twenty blows are timed when the key goes down every {@code every} ticks, the first time at
     * {@code first}. The key and the rules as the game uses them ({@code combat/divergent/TimedHit}): a press that finds an
     * open window and is not held off is the timed hit; any other press is a press like any other; a press in the
     * tick of the touch or the one before is judged when the fist touches.
     */
    private static int timedOutOfTwenty(long first, int every, Tuning tuning) {
        EnergyKey key = new EnergyKey();
        boolean[] timed = new boolean[BLOWS];
        long end = TOUCH + (long) BLOWS * BETWEEN_BLOWS;
        for (long now = TOUCH - 20; now <= end; now++) {
            boolean press = now >= first && (now - first) % every == 0;
            // The newest blow that has touched before this tick, if any.
            long sinceFirst = now - 1 - TOUCH;
            int open = sinceFirst < 0 ? -1 : (int) Math.min(BLOWS - 1, sinceFirst / BETWEEN_BLOWS);
            if (press) {
                long touched = TOUCH + (long) open * BETWEEN_BLOWS;
                boolean inWindow = open >= 0 && !timed[open]
                    && TimedHitRules.judge(now, touched, TimedHitRules.closesAt(touched, 0, tuning), tuning) == Tap.TIMED;
                if (inWindow && !TimedHitRules.isHeldOff(key.ticksSinceDown(now), tuning)) {
                    timed[open] = true;
                    key.downForATimedHit(now);
                } else {
                    key.down(now, 60, true, false);
                }
                key.up();
            }
            long sinceTouch = now - TOUCH;
            if (sinceTouch >= 0 && sinceTouch % BETWEEN_BLOWS == 0 && sinceTouch / BETWEEN_BLOWS < BLOWS) {
                // A blow touches in this tick: a press that came just before it?
                long sinceDown = key.ticksSinceDown(now);
                if (sinceDown >= 0 && sinceDown <= TimedHitRules.earlyTicks(tuning)
                    && !TimedHitRules.isHeldOff(key.ticksFromThePressBefore(), tuning)) {
                    timed[(int) (sinceTouch / BETWEEN_BLOWS)] = true;
                    key.turnedOutATimedHit();
                }
            }
        }
        int count = 0;
        for (boolean each : timed) {
            count += each ? 1 : 0;
        }
        return count;
    }

    @Test
    void aTapAtEveryTouchTimesEveryBlow() {
        assertEquals(BLOWS, timedOutOfTwenty(TOUCH + 1, BETWEEN_BLOWS, USUAL), "one tick after each touch");
        assertEquals(BLOWS, timedOutOfTwenty(TOUCH, BETWEEN_BLOWS, USUAL), "in the tick of each touch");
        assertEquals(BLOWS, timedOutOfTwenty(TOUCH - 1, BETWEEN_BLOWS, USUAL), "one tick before each touch");
    }

    @Test
    void mashingTheKeyTimesNextToNothing() {
        // Faster than the pause: every press that times nothing holds the next one off.
        for (int every = 1; every < 10; every++) {
            for (long first = TOUCH - 15; first < TOUCH - 15 + every; first++) {
                int timed = timedOutOfTwenty(first, every, USUAL);
                assertTrue(timed <= 3, "a press every " + every + " ticks from " + (first - TOUCH) + " timed " + timed + " of 20 blows");
            }
        }
    }

    @Test
    void withoutThePauseMashingTimesEveryBlow() {
        // What the pause is for: four presses a second, and a miss that costs nothing.
        Tuning noPause = new Tuning(true, 0.15F, 0.05F, 0.15F, 0.0F, 1.5F);
        assertEquals(BLOWS, timedOutOfTwenty(TOUCH - 15, 5, noPause));
    }

    @Test
    void afterAMissAndHalfASecondOfQuietATapCountsAgain() {
        EnergyKey key = new EnergyKey();
        key.down(TOUCH - 4, 60, false, false);
        key.up();
        assertTrue(TimedHitRules.isHeldOff(key.ticksSinceDown(TOUCH + 1), USUAL), "five ticks after a press that timed nothing");
        assertFalse(TimedHitRules.isHeldOff(key.ticksSinceDown(TOUCH + 6), USUAL), "ten ticks after it");
    }
}
