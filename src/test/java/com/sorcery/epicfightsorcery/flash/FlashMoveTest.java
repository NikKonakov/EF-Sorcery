package com.sorcery.epicfightsorcery.flash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.flash.FlashMove.Situation;
import com.sorcery.epicfightsorcery.special.SpecialHit;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Which blows can be a Black Flash. Each name is a sentence about the game. */
class FlashMoveTest {

    @Test
    void threeStylesHaveAMoveForEachSituation() {
        for (FightingStyle style : List.of(FightingStyle.STEP_IN, FightingStyle.BRACED, FightingStyle.FOLDING)) {
            List<FlashMove> moves = FlashMove.of(style);
            assertEquals(List.of(Situation.SERIES, Situation.DEFENCE, Situation.SIGNATURE), moves.stream().map(FlashMove::situation).toList(), style.name());
        }
    }

    @Test
    void theEvenStyleHasTwo() {
        assertEquals(List.of(FlashMove.RETURN_BLOW, FlashMove.FLYING_KICK), FlashMove.of(FightingStyle.DIVERGENT));
    }

    @Test
    void theBrawlerHasLiverBlowCounterBarrageAndFinalBlow() {
        assertEquals(List.of(FlashMove.LIVER_BLOW, FlashMove.COUNTER_BARRAGE, FlashMove.FINAL_BLOW), FlashMove.of(FightingStyle.STEP_IN));
    }

    @Test
    void ofAMoveWithSeveralBlowsOnlyTheLastOneDelivers() {
        assertTrue(FlashMove.of(SpecialHit.COUNTER_LAST).isPresent());
        assertFalse(FlashMove.of(SpecialHit.COUNTER_HOOK).isPresent());
        assertFalse(FlashMove.of(SpecialHit.COUNTER_PUNCH).isPresent());
        assertFalse(FlashMove.of(SpecialHit.RETURN_LEFT_JAB).isPresent());
    }

    @Test
    void noBlowForACrowdDelivers() {
        for (SpecialHit crowd : List.of(SpecialHit.TWO_HAND_PUSH, SpecialHit.GROUND_BLOW, SpecialHit.GROUND_SPLASH, SpecialHit.SIDE_SWEEP,
            SpecialHit.AIR_LARIAT, SpecialHit.CHASE_TOP, SpecialHit.CHASE_STOMP, SpecialHit.CHASE_STORM_HEEL)) {
            assertFalse(FlashMove.of(crowd).isPresent(), crowd.name());
        }
    }

    @Test
    void noBlowDeliversTwice() {
        Set<SpecialHit> blows = EnumSet.noneOf(SpecialHit.class);
        for (FlashMove move : FlashMove.values()) {
            assertTrue(blows.add(move.blow()), move.name());
        }
    }

    @Test
    void theQuickMoveOfAStyleThrowsNoFartherThanItsSignature() {
        // What keeps the short Zone usable: after the quick move the enemy lands nearer than after the signature blow.
        for (FightingStyle style : FightingStyle.values()) {
            List<FlashMove> moves = FlashMove.of(style);
            double quick = flight(moves.get(0));
            double signature = flight(moves.get(moves.size() - 1));
            assertTrue(quick <= signature, style.name() + ": " + quick + " against " + signature);
        }
    }

    @Test
    void theLongRushThrowsFartherThanEveryOtherBlackFlash() {
        for (FlashMove move : FlashMove.values()) {
            if (!move.isLongRush()) {
                assertTrue(flight(move) < flight(FlashMove.LONG_RUSH), move.name() + " throws " + flight(move));
            }
        }
    }

    @Test
    void aBlackFlashIsOnlyHisOwnStylesMoveWithALockedGaugeAndRoomInTheZone() {
        assertTrue(FlashStrike.delivers(true, true, FightingStyle.STEP_IN, SpecialHit.FINAL_BLOW, true));
        assertFalse(FlashStrike.delivers(false, true, FightingStyle.STEP_IN, SpecialHit.FINAL_BLOW, true), "the gauge is not locked");
        assertFalse(FlashStrike.delivers(true, false, FightingStyle.STEP_IN, SpecialHit.FINAL_BLOW, true), "the step is not open");
        assertFalse(FlashStrike.delivers(true, true, FightingStyle.BRACED, SpecialHit.FINAL_BLOW, true), "another style's move");
        assertFalse(FlashStrike.delivers(true, true, FightingStyle.STEP_IN, SpecialHit.KNEE_UP, true), "not a delivering move");
        assertFalse(FlashStrike.delivers(true, true, FightingStyle.STEP_IN, SpecialHit.FINAL_BLOW, false), "the Zone has had its four");
    }

    @Test
    void theBlowThatWouldFillTheGaugeIsNotABlackFlashItself() {
        // The order for one blow: first the question, then the feeding. With the gauge a piece short the special only fills it.
        float gauge = 11.0F / 12.0F;
        assertFalse(FlashStrike.delivers(false, true, FightingStyle.STEP_IN, SpecialHit.FINAL_BLOW, true));
        float after = FlashModel.afterGain(gauge, FlashModel.gain(FlashModel.Feed.SPECIAL, false, false, false, FlashTuning.START));
        assertTrue(FlashModel.fills(gauge, after));
    }

    @Test
    void fiveDeliveringMovesRestLongerThanTheLockLasts() {
        // Open, the author's to decide: a lock of 8 s against a rest of 12 s. Whoever fills the gauge with one of these cannot
        // deliver with it, and Base can lose its Return Blow that way. This test names the five so that a change shows.
        List<FlashMove> resting = java.util.Arrays.stream(FlashMove.values())
            .filter(move -> com.sorcery.epicfightsorcery.special.SpecialCooldown.MOVES.stream().anyMatch(waits -> waits.hits().contains(move.blow())))
            .toList();
        assertEquals(List.of(FlashMove.RETURN_BLOW, FlashMove.LIVER_BLOW, FlashMove.COUNTER_BARRAGE, FlashMove.BRACE_ANSWER, FlashMove.KICK_FROM_BEHIND), resting);
        assertTrue(com.sorcery.epicfightsorcery.special.SpecialCooldown.DEFAULT_SECONDS > FlashTuning.START.lockSeconds());
    }

    private static double flight(FlashMove move) {
        return FlashStrike.flightBlocks(move.blow().defaultPush(), false, move.isLongRush(), StrikeTuning.START);
    }
}
