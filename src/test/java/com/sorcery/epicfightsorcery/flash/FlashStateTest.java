package com.sorcery.epicfightsorcery.flash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.flash.FlashModel.Feed;
import com.sorcery.epicfightsorcery.flash.FlashModel.Stage;
import com.sorcery.epicfightsorcery.flash.FlashState.Fed;
import com.sorcery.epicfightsorcery.flash.FlashState.Turn;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The gauge of Black Flash through a fight: what a player gets who does these things one after the other, with the first
 * values. {@link FlashModelTest} proves each rule alone; here they follow each other as in the game.
 */
class FlashStateTest {
    private static final float CLOSE = 0.0001F;
    private static final FlashTuning T = FlashTuning.START;
    private static final float PIECE = 1.0F / 12.0F;
    private static final int SECOND = FlashModel.TICKS;

    private static void letPass(FlashState state, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            state.tick(T);
        }
    }

    /** Eleven different blows with no pause that would let it drain: one piece is missing. */
    private static FlashState nearlyFull() {
        FlashState state = new FlashState();
        for (int blow = 1; blow <= 11; blow++) {
            state.feed(Feed.HIT, "blow " + blow, T);
        }
        return state;
    }

    @Test
    void twelveDifferentBlowsFillItAndTheTwelfthStartsTheLock() {
        FlashState state = new FlashState();
        for (int blow = 1; blow <= 12; blow++) {
            Fed fed = state.feed(Feed.HIT, "blow " + blow, T);
            assertEquals(PIECE, fed.gain(), CLOSE, "blow " + blow);
            assertEquals(blow == 12, fed.locks(), "blow " + blow);
            assertFalse(fed.repeated());
        }
        assertEquals(1.0F, state.gauge(), 0.0F);
        assertTrue(state.isLocked());
        assertEquals(8 * SECOND, state.lockTicksLeft());
    }

    @Test
    void oneSeriesOfFourOverAndOverGivesAThirdFromItsSecondRound() {
        FlashState state = new FlashState();
        List<String> series = List.of("one", "two", "three", "four");
        for (String blow : series) {
            assertEquals(PIECE, state.feed(Feed.HIT, blow, T).gain(), CLOSE);
        }
        for (String blow : series) {
            Fed fed = state.feed(Feed.HIT, blow, T);
            assertTrue(fed.repeated(), blow);
            assertEquals(PIECE * 0.33F, fed.gain(), CLOSE);
        }
        assertEquals(series, state.lastBlows());
    }

    @Test
    void aSpecialRightAfterAnOrdinaryAttackGivesThreePiecesAndOneOutOfNothingTwo() {
        FlashState outOfASeries = new FlashState();
        outOfASeries.feed(Feed.HIT, "jab", T);
        letPass(outOfASeries, SECOND);
        Fed chained = outOfASeries.feed(Feed.SPECIAL, "liver blow", T);
        assertTrue(chained.chained());
        assertEquals(3.0F * PIECE, chained.gain(), CLOSE);

        FlashState outOfNothing = new FlashState();
        Fed alone = outOfNothing.feed(Feed.SPECIAL, "liver blow", T);
        assertFalse(alone.chained());
        assertEquals(2.0F * PIECE, alone.gain(), CLOSE);
    }

    @Test
    void aSpecialTwoSecondsAfterTheLastAttackIsNoLongerOutOfTheSeries() {
        FlashState state = new FlashState();
        state.feed(Feed.HIT, "jab", T);
        letPass(state, 2 * SECOND);
        assertFalse(state.feed(Feed.SPECIAL, "liver blow", T).chained());
    }

    @Test
    void onlyTheFirstSpecialAfterAnOrdinaryAttackIsOutOfTheSeries() {
        FlashState state = new FlashState();
        state.feed(Feed.HIT, "jab", T);
        assertTrue(state.feed(Feed.SPECIAL, "liver blow", T).chained());
        assertFalse(state.feed(Feed.SPECIAL, "final blow", T).chained(), "a second special right behind it follows no ordinary attack");
        state.feed(Feed.HIT, "cross", T);
        assertTrue(state.feed(Feed.SPECIAL, "counter barrage", T).chained(), "the next ordinary attack opens the chain again");
    }

    @Test
    void aParryIsNeverTheSameAgain() {
        FlashState state = new FlashState();
        for (int parry = 1; parry <= 3; parry++) {
            Fed fed = state.feed(Feed.DEFENCE, "", T);
            assertFalse(fed.repeated());
            assertEquals(2.0F * PIECE, fed.gain(), CLOSE);
        }
        assertTrue(state.lastBlows().isEmpty(), "a defence is no blow of his");
    }

    @Test
    void threeIdleSecondsDoNothingAndThenItDrainsAtATwentiethASecond() {
        FlashState state = new FlashState();
        for (int blow = 1; blow <= 6; blow++) {
            state.feed(Feed.HIT, "blow " + blow, T);
        }
        letPass(state, 3 * SECOND);
        assertEquals(0.5F, state.gauge(), CLOSE);
        letPass(state, SECOND);
        assertEquals(0.5F - 1.0F / 20.0F, state.gauge(), CLOSE);
        letPass(state, 9 * SECOND);
        assertEquals(0.0F, state.gauge(), 0.0F);
    }

    @Test
    void anyGoodActionStartsTheIdleTimeAnew() {
        FlashState state = new FlashState();
        state.feed(Feed.HIT, "jab", T);
        letPass(state, 2 * SECOND);
        state.feed(Feed.DEFENCE, "", T);
        float before = state.gauge();
        letPass(state, 2 * SECOND);
        assertEquals(before, state.gauge(), 0.0F);
    }

    @Test
    void aBlowWorthAThirdOfHisHeartsTakesSixTenthsOfTheGauge() {
        FlashState state = nearlyFull();
        float lost = state.damaged(1.0F / 3.0F, T);
        assertEquals(0.6F, lost, CLOSE);
        assertEquals(11.0F * PIECE - 0.6F, state.gauge(), CLOSE);
    }

    @Test
    void aLockedGaugeIsSafeFromDamageFromTimeAndFromMoreBlows() {
        FlashState state = nearlyFull();
        state.feed(Feed.HIT, "the twelfth", T);
        assertEquals(0.0F, state.damaged(0.9F, T), 0.0F);
        letPass(state, 7 * SECOND);
        assertEquals(1.0F, state.gauge(), 0.0F);
        assertTrue(state.isLocked());
        Fed more = state.feed(Feed.HIT, "one more", T);
        assertEquals(0.0F, more.gain(), 0.0F);
        assertFalse(more.locks(), "the lock is not begun anew");
        assertEquals(SECOND, state.lockTicksLeft());
    }

    @Test
    void whatHeDoesInTheLockIsRememberedForTheNextGauge() {
        FlashState state = nearlyFull();
        state.feed(Feed.HIT, "the twelfth", T);
        state.feed(Feed.HIT, "poke", T);
        letPass(state, 8 * SECOND);
        assertTrue(state.feed(Feed.HIT, "poke", T).repeated());
    }

    @Test
    void anUnusedLockLeavesHalfAndThatHalfWaitsThreeSecondsBeforeItDrains() {
        FlashState state = nearlyFull();
        state.feed(Feed.HIT, "the twelfth", T);
        Turn last = Turn.NOTHING;
        for (int tick = 0; tick < 8 * SECOND; tick++) {
            last = state.tick(T);
            assertEquals(tick == 8 * SECOND - 1 ? Turn.LOCK_OVER : Turn.NOTHING, last, "tick " + tick);
        }
        assertFalse(state.isLocked());
        assertEquals(0.5F, state.gauge(), 0.0F);
        letPass(state, 3 * SECOND);
        assertEquals(0.5F, state.gauge(), 0.0F, "he has just lost a half: the rest does not run off at once");
        letPass(state, SECOND);
        assertTrue(state.gauge() < 0.5F);
    }

    @Test
    void aGaugeThatComesBackFullBeginsItsLockAnew() {
        FlashState state = new FlashState();
        state.gaugeIs(1.0F);
        assertFalse(state.isLocked(), "the lock is not saved");
        assertEquals(Turn.LOCKED, state.tick(T));
        assertEquals(8 * SECOND, state.lockTicksLeft());
        assertEquals(1.0F, state.gauge(), 0.0F);
    }

    @Test
    void deathEmptiesTheSavedValueAndTheLockGoesWithIt() {
        FlashState state = nearlyFull();
        state.feed(Feed.HIT, "the twelfth", T);
        state.gaugeIs(0.0F);
        assertFalse(state.isLocked());
        assertEquals(Turn.NOTHING, state.tick(T));
        assertEquals(0.0F, state.gauge(), 0.0F);
    }

    @Test
    void theSavedValueLeavesARunningLockAloneWhileItIsStillFull() {
        FlashState state = nearlyFull();
        state.feed(Feed.HIT, "the twelfth", T);
        letPass(state, SECOND);
        state.gaugeIs(state.gauge());
        assertEquals(7 * SECOND, state.lockTicksLeft());
    }

    @Test
    void whereTheSettingLetsDamageThroughALockTheBrokenGaugePromisesNothing() {
        FlashTuning open = new FlashTuning(12.0F, 1.0F, 2.0F, 2.0F, 3.0F, 4.0F, 1.0F, 0.33F, 6, 1.8F, 3.0F, 20.0F, 8.0F, 0.5F, false, 2.0F, 1.5F);
        FlashState state = new FlashState();
        state.gaugeIs(1.0F);
        state.tick(open);
        assertTrue(state.isLocked());
        assertEquals(0.18F, state.damaged(0.1F, open), CLOSE);
        assertFalse(state.isLocked());
    }

    @Test
    void aLockOfNoLengthIsNoLockAndTheFullGaugeFallsToHalfAtOnce() {
        FlashTuning none = new FlashTuning(12.0F, 1.0F, 2.0F, 2.0F, 3.0F, 4.0F, 1.0F, 0.33F, 6, 1.8F, 3.0F, 20.0F, 0.0F, 0.5F, true, 2.0F, 1.5F);
        FlashState state = new FlashState();
        for (int blow = 1; blow <= 12; blow++) {
            assertFalse(state.feed(Feed.HIT, "blow " + blow, none).locks());
        }
        assertEquals(Turn.LOCK_OVER, state.tick(none));
        assertEquals(0.5F, state.gauge(), 0.0F);
    }

    @Test
    void whoHasNotFoughtOrHasLeftTheFightIsAtRest() {
        FlashState state = new FlashState();
        assertTrue(state.isAtRest());
        state.feed(Feed.HIT, "jab", T);
        letPass(state, 60 * SECOND);
        assertEquals(0.0F, state.gauge(), 0.0F);
        assertFalse(state.isAtRest(), "his last blows are remembered for as long as he stays in battle mode");
        state.clear();
        assertTrue(state.isAtRest());
    }

    @Test
    void leavingBattleModeLeavesNothingAndRemembersNothing() {
        FlashState state = nearlyFull();
        state.feed(Feed.HIT, "the twelfth", T);
        state.clear();
        assertEquals(0.0F, state.gauge(), 0.0F);
        assertFalse(state.isLocked());
        assertFalse(state.feed(Feed.HIT, "the twelfth", T).repeated());
    }

    // =====================================================================
    // A timed hit, and the gauge that was spent
    // =====================================================================

    @Test
    void aTimedHitIsWorthItsPiecesTogetherWithItsAttack() {
        FlashState state = new FlashState();
        state.feed(Feed.HIT, "jab", T);
        state.timed(T);
        assertEquals(T.pieceTimedHit() * PIECE, state.gauge(), CLOSE);
        state.feed(Feed.HIT, "jab", T);
        state.timed(T);
        assertEquals(T.pieceTimedHit() * PIECE * (1.0F + T.repeatShare()), state.gauge(), CLOSE, "the same blow again counts less, timed or not");
    }

    @Test
    void aTimedHitCanFillTheGaugeButAddsNothingToALockedOne() {
        FlashState state = nearlyFull();
        state.gaugeIs(1.0F - PIECE);
        assertTrue(state.timed(T).locks());
        assertTrue(state.isLocked());
        assertEquals(0.0F, state.timed(T).gain(), 0.0F);
    }

    @Test
    void aSpentGaugeIsEmptyAndUnlockedAndHisLastBlowsAreStillKnown() {
        FlashState state = nearlyFull();
        state.feed(Feed.HIT, "the twelfth", T);
        assertTrue(state.isLocked());
        state.spent();
        assertEquals(0.0F, state.gauge(), 0.0F);
        assertFalse(state.isLocked());
        assertTrue(state.feed(Feed.HIT, "the twelfth", T).repeated());
    }

    // =====================================================================
    // What his own game is told
    // =====================================================================

    @Test
    void theViewNamesTheMomentTheLockEndsAndNotTheTicksThatAreLeft() {
        FlashState state = nearlyFull();
        state.feed(Feed.HIT, "the twelfth", T);
        long now = 1000L;
        FlashView first = FlashView.of(state.gauge(), state.lockTicksLeft(), FlashModel.lockTicks(T), now);
        letPass(state, SECOND);
        FlashView later = FlashView.of(state.gauge(), state.lockTicksLeft(), FlashModel.lockTicks(T), now + SECOND);
        assertEquals(first, later, "a running lock is one state, sent once");
        assertEquals(1160L, first.lockedUntil());
    }

    @Test
    void inTheZoneEveryPieceCountsTwiceAndAFullOneTakesNothing() {
        FlashState state = new FlashState();
        state.zoneIs(true, false, false);
        assertEquals(2.0F * PIECE, state.feed(Feed.HIT, "jab", T).gain(), CLOSE);
        assertEquals(4.0F * PIECE, state.timed(T).gain(), CLOSE);
        state.zoneIs(true, false, true);
        assertEquals(0.0F, state.feed(Feed.HIT, "cross", T).gain(), 0.0F);
        state.zoneIs(false, true, false);
        assertEquals(0.0F, state.feed(Feed.HIT, "hook", T).gain(), 0.0F, "it sleeps");
        state.zoneIs(false, false, false);
        assertEquals(PIECE, state.feed(Feed.HIT, "uppercut", T).gain(), CLOSE);
    }

    @Test
    void theRimBurnsDownWithTheTimeOfTheZone() {
        FlashView view = FlashView.of(0.5F, 0, 160, 1000L).inZone(1100L, 200);
        assertTrue(view.isInZone(1000L));
        assertEquals(0.5F, view.zoneLeft(1000L), CLOSE);
        assertEquals(0.25F, view.zoneLeft(1050L), CLOSE);
        assertEquals(5.0F, view.zoneSecondsLeft(1000L), CLOSE);
        assertEquals(0.0F, view.zoneLeft(1100L), 0.0F);
        assertEquals(Stage.ASLEEP, FlashView.of(0.0F, 0, 160, 1000L).fallsAsleep().stage(1000L));
    }

    @Test
    void theBoltsOfALockDrawBackAsItRunsOut() {
        FlashView view = FlashView.of(1.0F, 160, 160, 1000L);
        assertEquals(Stage.LOCKED, view.stage(1000L));
        assertEquals(1.0F, view.lockLeft(1000L), CLOSE);
        assertEquals(0.5F, view.lockLeft(1080L), CLOSE);
        assertEquals(0.0F, view.lockLeft(1160L), 0.0F);
        assertEquals(Stage.ALL_CORNERS, view.stage(1160L), "until the server says what is left, a lock that is over shows a plain full gauge");
    }

    @Test
    void theCornersFollowTheThirdsOfTheGauge() {
        assertEquals(Stage.NOTHING, FlashView.of(3.0F * PIECE, 0, 160, 5L).stage(5L));
        assertEquals(Stage.LOWER_CORNERS, FlashView.of(4.0F * PIECE, 0, 160, 5L).stage(5L));
        assertEquals(Stage.ALL_CORNERS, FlashView.of(8.0F * PIECE, 0, 160, 5L).stage(5L));
        assertEquals(0L, FlashView.of(8.0F * PIECE, 0, 160, 5L).lockedUntil());
        assertEquals(Stage.NOTHING, FlashView.NONE.stage(0L));
    }
}
