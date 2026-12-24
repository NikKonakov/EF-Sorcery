package com.sorcery.epicfightsorcery.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.special.ChaseRules.Held;
import com.sorcery.epicfightsorcery.special.ChaseRules.Limits;
import com.sorcery.epicfightsorcery.special.ChaseRules.Opening;
import org.junit.jupiter.api.Test;

/** Mahito's chase: which leap comes, and how long it goes on. Plain Java, no Minecraft needed. */
class ChaseRulesTest {

    /** Three leaps with a charged Focus, one without, a third of the Focus each, two seconds. */
    private static final Limits LIMITS = new Limits(3, 1, 1.0F / 3.0F, 40, true);

    /** A chase whose first combo hit has landed at tick 1000 with this much left in the Focus. */
    private static ChaseState hitAt1000(float focusLeft) {
        ChaseState chase = new ChaseState();
        chase.hitLanded(Opening.COMBO, false, focusLeft, 1000L, LIMITS);
        return chase;
    }

    @Test
    void theHitThatLandedDecidesTheLeap() {
        assertEquals(SpecialMove.CHASE_FORWARD, ChaseRules.pick(Opening.COMBO, null));
        assertEquals(SpecialMove.CHASE_UP, ChaseRules.pick(Opening.SPRINT, null));
        assertEquals(SpecialMove.CHASE_DOWN, ChaseRules.pick(Opening.AIR, null));
    }

    @Test
    void neverTheSameLeapTwiceInARow() {
        assertEquals(SpecialMove.CHASE_UP, ChaseRules.pick(Opening.COMBO, SpecialMove.CHASE_FORWARD));
        assertEquals(SpecialMove.CHASE_UP, ChaseRules.pick(Opening.COMBO, SpecialMove.CHASE_START));
        assertEquals(SpecialMove.CHASE_DOWN, ChaseRules.pick(Opening.SPRINT, SpecialMove.CHASE_UP));
        assertEquals(SpecialMove.CHASE_FORWARD, ChaseRules.pick(Opening.AIR, SpecialMove.CHASE_DOWN));
        for (SpecialMove leap : SpecialMove.values()) {
            if (leap.isLeap()) {
                assertTrue(ChaseRules.after(leap).isLeap() && ChaseRules.after(leap) != leap, leap.id());
            }
        }
    }

    @Test
    void theFiveKeysTogetherMeanOneThing() {
        assertEquals(Held.NONE, Held.of(false, false, false, false, false));
        assertEquals(Held.RIGHT, Held.of(false, false, false, true, false));
        assertEquals(Held.LEFT, Held.of(false, false, true, false, false));
        assertEquals(Held.BACK, Held.of(false, true, false, false, false));
        // Whoever runs in and strafes wants the leap forward.
        assertEquals(Held.NONE, Held.of(true, false, false, true, false));
        assertEquals(Held.BACK, Held.of(false, true, true, false, false));
        // Two that cancel each other.
        assertEquals(Held.NONE, Held.of(false, false, true, true, false));
        assertEquals(Held.LEFT, Held.of(true, true, true, false, false));
        assertEquals(Held.SNEAK, Held.of(true, false, true, false, true));
        assertEquals(Held.NONE, Held.read(-1));
        assertEquals(Held.NONE, Held.read(99));
        assertEquals(Held.SNEAK, Held.read(Held.SNEAK.ordinal()));
    }

    @Test
    void aHeldKeyChoosesTheLeapAfterAComboHitOnly() {
        ChaseState chase = hitAt1000(1.0F);
        assertEquals(SpecialMove.CHASE_FORWARD, chase.choice().with(Held.NONE));
        assertEquals(SpecialMove.CHASE_ROUND, chase.choice().with(Held.LEFT));
        assertEquals(SpecialMove.CHASE_ROUND, chase.choice().with(Held.RIGHT));
        assertEquals(SpecialMove.CHASE_OFF, chase.choice().with(Held.BACK));
        assertEquals(SpecialMove.CHASE_LOW, chase.choice().with(Held.SNEAK));
        chase.leapBegins(SpecialMove.CHASE_OFF, 1.0F, 1005L, LIMITS);
        assertNull(chase.choice());
        chase.leapLanded(1010L, LIMITS);
        // After a leap the keys say nothing: from the low landing he goes straight back at the enemy.
        for (Held held : Held.values()) {
            assertEquals(SpecialMove.CHASE_FORWARD, chase.choice().with(held), held.name());
        }
        chase.hitLanded(Opening.SPRINT, false, 1.0F, 1020L, LIMITS);
        assertEquals(SpecialMove.CHASE_UP, chase.choice().with(Held.BACK));
    }

    @Test
    void theSwitchInTheConfigTakesTheKeysAway() {
        ChaseState chase = new ChaseState();
        chase.hitLanded(Opening.COMBO, false, 1.0F, 1000L, new Limits(3, 1, 0.3F, 40, false));
        assertEquals(SpecialMove.CHASE_FORWARD, chase.choice().with(Held.BACK));
    }

    @Test
    void aHeldKeyDoesNotGiveTheSameLeapTwiceInARow() {
        ChaseState chase = hitAt1000(1.0F);
        chase.leapBegins(SpecialMove.CHASE_ROUND, 1.0F, 1005L, LIMITS);
        chase.leapLanded(1015L, LIMITS);
        chase.hitLanded(Opening.COMBO, false, 1.0F, 1030L, LIMITS);
        assertEquals(SpecialMove.CHASE_FORWARD, chase.choice().with(Held.LEFT));
        assertEquals(SpecialMove.CHASE_FORWARD, chase.choice().with(Held.RIGHT));
        assertEquals(SpecialMove.CHASE_LOW, chase.choice().with(Held.SNEAK));
    }

    @Test
    void aChargedChaseHasThreeLeapsForwardUpAndDown() {
        ChaseState chase = hitAt1000(1.0F);
        assertEquals(SpecialMove.CHASE_FORWARD, chase.next());
        assertEquals(1, chase.leapBegins(chase.next(), 1.0F, 1005L, LIMITS));
        assertNull(chase.next(), "nothing follows before the leap has landed");
        chase.leapLanded(1013L, LIMITS);
        assertEquals(SpecialMove.CHASE_UP, chase.next());
        assertEquals(2, chase.leapBegins(chase.next(), 0.67F, 1018L, LIMITS));
        chase.leapLanded(1024L, LIMITS);
        assertEquals(SpecialMove.CHASE_DOWN, chase.next());
        assertEquals(3, chase.leapBegins(chase.next(), 0.33F, 1030L, LIMITS));
        chase.leapLanded(1036L, LIMITS);
        assertNull(chase.next());
        assertTrue(chase.isOver());
        // A second enemy touched by the same kick changes nothing.
        chase.leapLanded(1036L, LIMITS);
        assertNull(chase.next());
    }

    @Test
    void onlyTheLastLeapOfAFullChaseLaysTheEnemyDown() {
        assertFalse(ChaseRules.laysDown(1, LIMITS));
        assertFalse(ChaseRules.laysDown(2, LIMITS));
        assertTrue(ChaseRules.laysDown(3, LIMITS));
        // The slow leap that belongs to no chase has the number 0.
        assertFalse(ChaseRules.laysDown(0, LIMITS));
    }

    @Test
    void withTooLittleFocusOneLeapFollowsThoughItTakesTheRest() {
        ChaseState chase = hitAt1000(0.2F);
        assertFalse(chase.isCharged());
        assertEquals(1, chase.leapBegins(chase.next(), 0.2F, 1005L, LIMITS));
        chase.leapLanded(1013L, LIMITS);
        assertNull(chase.next());
        assertTrue(chase.isOver());
    }

    @Test
    void aPunchThatTookTheWholeFocusLeavesTheChaseCharged() {
        // At the step Lag the first punch empties the Focus.
        ChaseState chase = new ChaseState();
        chase.hitLanded(Opening.COMBO, true, 0.0F, 1000L, LIMITS);
        assertTrue(chase.isCharged());
        chase.leapBegins(chase.next(), 0.0F, 1005L, LIMITS);
        chase.leapLanded(1013L, LIMITS);
        assertEquals(SpecialMove.CHASE_UP, chase.next());
    }

    @Test
    void ordinaryHitsInBetweenDoNotCount() {
        ChaseState chase = hitAt1000(1.0F);
        chase.leapBegins(chase.next(), 1.0F, 1005L, LIMITS);
        chase.leapLanded(1013L, LIMITS);
        chase.tooLate();
        assertNull(chase.next());
        chase.hitLanded(Opening.COMBO, false, 0.67F, 1040L, LIMITS);
        // Not forward again.
        assertEquals(SpecialMove.CHASE_UP, chase.next());
        assertEquals(2, chase.leapBegins(chase.next(), 0.67F, 1045L, LIMITS));
    }

    @Test
    void afterTheEndANewChaseHasToWait() {
        ChaseState chase = hitAt1000(1.0F);
        chase.leapBegins(chase.next(), 1.0F, 1005L, LIMITS);
        chase.end();
        chase.hitLanded(Opening.COMBO, false, 1.0F, 1040L, LIMITS);
        assertNull(chase.next(), "35 ticks after the last leap");
        assertEquals(0, chase.leapBegins(SpecialMove.CHASE_START, 1.0F, 1044L, LIMITS), "a slow leap now belongs to no chase");
        chase.leapLanded(1046L, LIMITS);
        assertNull(chase.next());
        chase.hitLanded(Opening.COMBO, false, 1.0F, 1046L, LIMITS);
        assertEquals(SpecialMove.CHASE_FORWARD, chase.next(), "41 ticks after it");
        assertEquals(0, chase.leaps());
    }

    @Test
    void aBlowBeforeTheFirstLeapCostsNothingButTheMoment() {
        ChaseState chase = hitAt1000(1.0F);
        chase.end();
        assertNull(chase.next());
        chase.hitLanded(Opening.SPRINT, false, 1.0F, 1010L, LIMITS);
        assertEquals(SpecialMove.CHASE_UP, chase.next());
    }

    @Test
    void anOldChaseIsForgotten() {
        ChaseState chase = hitAt1000(1.0F);
        chase.leapBegins(chase.next(), 1.0F, 1005L, LIMITS);
        chase.leapLanded(1013L, LIMITS);
        chase.settle(1053L, LIMITS);
        assertEquals(1, chase.leaps());
        chase.settle(1054L, LIMITS);
        assertEquals(0, chase.leaps());
        assertFalse(chase.isCharged());
    }

    @Test
    void theSlowLeapBeginsAChaseWhenItLands() {
        ChaseState chase = new ChaseState();
        assertEquals(1, chase.leapBegins(SpecialMove.CHASE_START, 1.0F, 1000L, LIMITS));
        chase.leapLanded(1016L, LIMITS);
        assertEquals(SpecialMove.CHASE_UP, chase.next());
        // Enough for one leap when it began, less now: it was charged all the same.
        ChaseState half = new ChaseState();
        half.leapBegins(SpecialMove.CHASE_START, 0.5F, 1000L, LIMITS);
        half.leapLanded(1016L, LIMITS);
        assertEquals(SpecialMove.CHASE_UP, half.next());
    }

    @Test
    void theFocusCountsAsChargedFromTheShareOfOneLeap() {
        assertTrue(ChaseRules.isCharged(false, 1.0F / 3.0F, LIMITS));
        assertFalse(ChaseRules.isCharged(false, 0.3F, LIMITS));
        assertFalse(ChaseRules.isCharged(false, 0.0F, LIMITS));
        assertTrue(ChaseRules.isCharged(true, 0.0F, LIMITS));
    }

    @Test
    void theNumbersCanBeChanged() {
        Limits none = new Limits(1, 0, 0.5F, 40, true);
        assertTrue(ChaseRules.goesOn(0, true, none));
        assertFalse(ChaseRules.goesOn(1, true, none));
        assertFalse(ChaseRules.goesOn(0, false, none));
        assertTrue(ChaseRules.laysDown(1, none));
        // Never more leaps without Focus than with it.
        assertFalse(ChaseRules.goesOn(2, false, new Limits(2, 5, 0.5F, 40, true)));
    }
}
