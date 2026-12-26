package com.sorcery.epicfightsorcery.flash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.flash.FlashMove.Situation;
import com.sorcery.epicfightsorcery.special.SpecialCooldown;
import com.sorcery.epicfightsorcery.special.SpecialHit;
import com.sorcery.epicfightsorcery.special.SpecialMove;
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
    void theDeliveringMovesThatRestLongerThanTheLockAreReadyWhenTheGaugeLocks() {
        // A rest of 12 s against a lock of 8 s: the reason for the rule.
        assertTrue(SpecialCooldown.DEFAULT_SECONDS > FlashTuning.START.lockSeconds());
        assertEquals(List.of(SpecialMove.RETURN_BLOW), FlashMove.readyAtLock(FightingStyle.DIVERGENT, true));
        assertEquals(List.of(SpecialMove.LIVER_BLOW, SpecialMove.COUNTER_BARRAGE), FlashMove.readyAtLock(FightingStyle.STEP_IN, true));
        assertEquals(List.of(SpecialMove.BRACE_ANSWER), FlashMove.readyAtLock(FightingStyle.BRACED, true));
        assertEquals(List.of(SpecialMove.CHASE_ROUND), FlashMove.readyAtLock(FightingStyle.FOLDING, true));
    }

    @Test
    void everyDeliveringMoveThatRestsIsAmongTheOnesMadeReady() {
        for (FlashMove move : FlashMove.values()) {
            boolean rests = SpecialCooldown.MOVES.stream().anyMatch(waits -> waits.hits().contains(move.blow()));
            boolean freed = FlashMove.readyAtLock(move.style(), true).stream().anyMatch(ready -> ready.hits().contains(move.blow()));
            assertEquals(rests, freed, move.name());
        }
    }

    @Test
    void noOtherSpecialIsMadeReady() {
        // Rising Knee and Side Sweep rest too, and deliver nothing: their rest stays.
        for (FightingStyle style : FightingStyle.values()) {
            assertFalse(FlashMove.readyAtLock(style, true).contains(SpecialMove.KNEE_UP), style.name());
            assertFalse(FlashMove.readyAtLock(style, true).contains(SpecialMove.SIDE_SWEEP), style.name());
        }
    }

    @Test
    void withTheSettingOffNoRestEnds() {
        assertEquals(List.of(), FlashMove.readyAtLock(FightingStyle.STEP_IN, false));
    }

    private static double flight(FlashMove move) {
        return FlashStrike.flightBlocks(move.blow().defaultPush(), false, move.isLongRush(), StrikeTuning.START);
    }
}
