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
            double quick = FlashStrike.flightBlocks(moves.get(0).blow().defaultPush(), false, StrikeTuning.START);
            double signature = FlashStrike.flightBlocks(moves.get(moves.size() - 1).blow().defaultPush(), false, StrikeTuning.START);
            assertTrue(quick <= signature, style.name() + ": " + quick + " against " + signature);
        }
    }
}
