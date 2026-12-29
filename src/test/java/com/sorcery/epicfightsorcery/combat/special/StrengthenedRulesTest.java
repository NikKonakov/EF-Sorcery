package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Until when a press of the energy key still strengthens a special that has landed, how Return Blow splits its price, and whom the burst of the Final Blow meets. */
class StrengthenedRulesTest {

    @Test
    void aPressCountsForHalfASecondAfterTheBlow() {
        assertTrue(StrengthenedRules.isInTime(100L, 100L, 0.5), "in the tick of the blow");
        assertTrue(StrengthenedRules.isInTime(110L, 100L, 0.5), "half a second later");
        assertFalse(StrengthenedRules.isInTime(111L, 100L, 0.5), "a tick more");
    }

    @Test
    void withoutABlowThereIsNothingToRepeat() {
        assertFalse(StrengthenedRules.isInTime(5L, StrengthenedRules.NEVER, 0.5));
        // A clock that was set back must not hold the time open for ever.
        assertFalse(StrengthenedRules.isInTime(90L, 100L, 0.5));
    }

    @Test
    void theSwitchAtZeroLeavesOnlyTheTickOfTheBlow() {
        assertTrue(StrengthenedRules.isInTime(100L, 100L, 0.0));
        assertFalse(StrengthenedRules.isInTime(101L, 100L, 0.0));
    }

    @Test
    void aLatePressMovesNothing() {
        assertEquals(20, StrengthenedRules.ticksLeft(20, 100L, 100L));
        // Pressed 8 ticks late, the second heel comes when it would have come anyway.
        assertEquals(12, StrengthenedRules.ticksLeft(20, 108L, 100L));
        // With a delay shorter than the time to press in, it comes in the next tick.
        assertEquals(1, StrengthenedRules.ticksLeft(5, 108L, 100L));
    }

    @Test
    void theLengthOfItsWindUpMakesASpecialSlowOrQuick() {
        assertEquals(StrengthenedRules.Kind.SLOW, StrengthenedRules.kindOf(SpecialMove.FINAL_BLOW, 2.0, 0.7));
        assertEquals(StrengthenedRules.Kind.SLOW, StrengthenedRules.kindOf(SpecialMove.TWO_HAND_PUSH, 0.7, 0.7), "just at the border");
        assertEquals(StrengthenedRules.Kind.FAST, StrengthenedRules.kindOf(SpecialMove.TWO_HAND_PUSH, 0.69, 0.7));
    }

    @Test
    void inASeriesNobodyCanPrepare() {
        assertEquals(StrengthenedRules.Kind.FAST, StrengthenedRules.kindOf(SpecialMove.HAMMER, 1.5, 0.7), "wound up long, and still in the series");
    }

    @Test
    void aFollowUpAndAStanceHaveTheirOwnRule() {
        assertEquals(StrengthenedRules.Kind.WITH_A_FOLLOW_UP, StrengthenedRules.kindOf(SpecialMove.AXE_KICK, 1.5, 0.7));
        assertEquals(StrengthenedRules.Kind.WITH_A_FOLLOW_UP, StrengthenedRules.kindOf(SpecialMove.KNEE_UP, 0.3, 0.7), "three blows follow it");
        for (SpecialMove stance : List.of(SpecialMove.ANSWER_STANCE, SpecialMove.COUNTER_BARRAGE, SpecialMove.BRACE_ANSWER)) {
            assertEquals(StrengthenedRules.Kind.WAITS, StrengthenedRules.kindOf(stance, 0.1, 0.7), stance.id());
        }
        assertEquals(StrengthenedRules.Kind.WITH_A_FOLLOW_UP, StrengthenedRules.kindOf(SpecialMove.CHASE_UP, 0.5, 0.7), "the next leap");
        assertEquals(StrengthenedRules.Kind.FAST, StrengthenedRules.kindOf(SpecialMove.CHASE_HEADBUTT, 0.5, 0.7), "nothing comes after it");
    }

    @Test
    void theStartOfASlowOneIsAThirdAndNeverTooShortToReactTo() {
        assertEquals(13L, StrengthenedRules.ticksOfTheStart(2.0, 0.33));
        assertEquals(5L, StrengthenedRules.ticksOfTheStart(0.7, 0.33), "a quarter of a second at least");
        assertEquals(5L, StrengthenedRules.ticksOfTheStart(2.0, 0.0));
    }

    @Test
    void theThreePartsAreTheWholePrice() {
        for (float jab : new float[] {0.0F, 0.1F, 0.25F, 0.5F}) {
            float whole = StrengthenedRules.echoPart(0, jab) + StrengthenedRules.echoPart(1, jab) + StrengthenedRules.echoPart(2, jab);
            assertEquals(1.0F, whole, 0.0001F, "with " + jab + " for a jab");
        }
        assertEquals(0.5F, StrengthenedRules.echoPart(2, 0.25F), 0.0001F, "the last blow");
    }

    @Test
    void theBurstMeetsWhoeverStandsBehindHim() {
        double zombie = 0.3;
        assertTrue(StrengthenedRules.isInTheBurst(1.0, 0.0, zombie, 5.0, 4.0), "right behind him");
        assertTrue(StrengthenedRules.isInTheBurst(5.0, 1.9, zombie, 5.0, 4.0), "at its end, to the side");
        assertTrue(StrengthenedRules.isInTheBurst(5.2, 0.0, zombie, 5.0, 4.0), "brushed at its end");
        assertFalse(StrengthenedRules.isInTheBurst(-0.5, 0.0, zombie, 5.0, 4.0), "between the two fighters");
        assertFalse(StrengthenedRules.isInTheBurst(0.5, 1.2, zombie, 5.0, 4.0), "beside him it is still narrow");
        assertFalse(StrengthenedRules.isInTheBurst(5.5, 0.0, zombie, 5.0, 4.0), "too far behind");
    }

    @Test
    void theBurstGrowsFromOneBlockToItsWidth() {
        assertEquals(0.5, StrengthenedRules.halfWidthOfTheBurst(0.0, 5.0, 4.0), 0.0001);
        assertEquals(1.25, StrengthenedRules.halfWidthOfTheBurst(2.5, 5.0, 4.0), 0.0001);
        assertEquals(2.0, StrengthenedRules.halfWidthOfTheBurst(5.0, 5.0, 4.0), 0.0001);
        // Past its end it grows no more, and a length of 0 divides nothing.
        assertEquals(2.0, StrengthenedRules.halfWidthOfTheBurst(9.0, 5.0, 4.0), 0.0001);
        assertEquals(2.0, StrengthenedRules.halfWidthOfTheBurst(0.0, 0.0, 4.0), 0.0001);
    }

    @Test
    void whomAKickHasSentOffIsWhereHisFlightWouldBe() {
        float folded = 0.24F;
        assertEquals(0.0F, StrengthenedRules.kickedOff(0.0F, 0.2F, folded), 0.0001F, "in the tick of the kick");
        assertEquals(0.12F, StrengthenedRules.kickedOff(0.1F, 0.2F, folded), 0.0001F, "in the middle of the impact");
        assertEquals(0.24F, StrengthenedRules.kickedOff(0.2F, 0.2F, folded), 0.0001F, "he takes off");
        assertEquals(0.54F, StrengthenedRules.kickedOff(0.5F, 0.2F, folded), 0.0001F, "in flight");
        assertEquals(0.34F, StrengthenedRules.kickedOff(0.1F, 0.0F, folded), 0.0001F, "with the impact switched off he flies at once");
    }

    @Test
    void aSettingOutsideTheRangeNeverMakesAPartNegative() {
        assertEquals(0.0F, StrengthenedRules.echoPart(2, 0.9F), 0.0001F, "too much for the jabs");
        assertEquals(1.0F, StrengthenedRules.echoPart(2, -1.0F), 0.0001F, "less than nothing for the jabs");
    }
}
