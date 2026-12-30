package com.sorcery.epicfightsorcery.energy.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Rest;
import org.junit.jupiter.api.Test;

/** The rules of the skills of cursed energy, one rule per test. They need no Minecraft: {@link EnergyRules} is plain Java. */
class EnergyRulesTest {

    @Test
    void aSkillComesOnlyForWhoeverHasItAsksForItAndCanPay() {
        assertTrue(EnergyRules.comes(true, true, true));
        assertFalse(EnergyRules.comes(false, true, true), "a Human, or the skill is switched off");
        assertFalse(EnergyRules.comes(true, false, true), "the energy key is up: the plain move");
        assertFalse(EnergyRules.comes(true, true, false), "too little energy: the plain move, and nothing is taken");
    }

    @Test
    void secondsBecomeTicksAndNeverLessThanNone() {
        assertEquals(200, EnergyRules.ticks(10.0));
        assertEquals(7, EnergyRules.ticks(0.33));
        assertEquals(0, EnergyRules.ticks(-3.0));
    }

    private static final float CLOSE = 0.0001F;

    @Test
    void aPiercingBlowGivesTheEnemiesBesideAFifthAndNeverMoreThanItsMost() {
        assertEquals(2.0F, EnergyRules.pierced(10.0F, 0.2F, 4.0F), CLOSE);
        assertEquals(4.0F, EnergyRules.pierced(40.0F, 0.2F, 4.0F), CLOSE);
        assertEquals(0.0F, EnergyRules.pierced(0.0F, 0.2F, 4.0F), 0.0F);
        assertEquals(0.0F, EnergyRules.pierced(Float.NaN, 0.2F, 4.0F), 0.0F);
        assertEquals(0.0F, EnergyRules.pierced(10.0F, -1.0F, 4.0F), 0.0F);
    }

    @Test
    void thornsGiveBackAShareOfTheStoppedBlowAndMoreForAParry() {
        assertEquals(1.0F, EnergyRules.thorns(4.0F, 0.25F, false, 2.0F, 6.0F, true, 20.0F), CLOSE);
        assertEquals(2.0F, EnergyRules.thorns(4.0F, 0.25F, true, 2.0F, 6.0F, true, 20.0F), CLOSE);
    }

    @Test
    void thornsNeverGiveBackMoreThanTheirMost() {
        assertEquals(6.0F, EnergyRules.thorns(100.0F, 0.25F, false, 2.0F, 6.0F, true, 200.0F), CLOSE);
    }

    @Test
    void thornsNeverTakeTheLastHealth() {
        assertEquals(2.0F, EnergyRules.thorns(40.0F, 0.25F, false, 2.0F, 6.0F, true, 3.0F), CLOSE);
        assertEquals(0.0F, EnergyRules.thorns(40.0F, 0.25F, false, 2.0F, 6.0F, true, 1.0F), 0.0F);
        assertEquals(0.0F, EnergyRules.thorns(40.0F, 0.25F, false, 2.0F, 6.0F, true, 0.5F), 0.0F);
    }

    @Test
    void aParryMayTakeTheLastHealthIfItIsAllowedTo() {
        assertEquals(6.0F, EnergyRules.thorns(40.0F, 0.25F, true, 2.0F, 6.0F, true, 3.0F), CLOSE);
        assertEquals(2.0F, EnergyRules.thorns(40.0F, 0.25F, true, 2.0F, 6.0F, false, 3.0F), CLOSE);
    }

    @Test
    void brokenNumbersGiveNothingBack() {
        assertEquals(0.0F, EnergyRules.thorns(Float.NaN, 0.25F, false, 2.0F, 6.0F, true, 20.0F), 0.0F);
        assertEquals(0.0F, EnergyRules.thorns(4.0F, -1.0F, false, 2.0F, 6.0F, true, 20.0F), 0.0F);
        assertEquals(0.0F, EnergyRules.thorns(4.0F, 0.25F, true, Float.NaN, 6.0F, true, 20.0F), 0.0F);
    }

    @Test
    void aSkillThatWasNeverUsedHasRested() {
        assertTrue(EnergyRules.rested(100L, EnergyRules.NEVER_USED, 600));
        assertEquals(0, EnergyRules.restLeft(Long.MIN_VALUE + 5, EnergyRules.NEVER_USED, 600));
    }

    @Test
    void afterAUseItRestsForItsTimeAndNoLonger() {
        assertFalse(EnergyRules.rested(1000L, 1000L, 600));
        assertEquals(600, EnergyRules.restLeft(1000L, 1000L, 600));
        assertEquals(1, EnergyRules.restLeft(1599L, 1000L, 600));
        assertFalse(EnergyRules.rested(1599L, 1000L, 600));
        assertTrue(EnergyRules.rested(1600L, 1000L, 600));
        assertTrue(EnergyRules.rested(999_999L, 1000L, 600));
    }

    @Test
    void withNoRestOrInAnotherWorldItIsReadyAtOnce() {
        assertTrue(EnergyRules.rested(1000L, 1000L, 0));
        assertTrue(EnergyRules.rested(1000L, 1000L, -5));
        // The clock of another world is behind the one in which he used it.
        assertTrue(EnergyRules.rested(40L, 1000L, 600));
    }

    @Test
    void aGuardKeepsAShareOfEveryBlowUpToItsMost() {
        assertEquals(2.0F, EnergyRules.stored(0.0F, 4.0F, 0.5F, false, 2.0F, 8.0F), CLOSE);
        assertEquals(5.0F, EnergyRules.stored(3.0F, 4.0F, 0.5F, false, 2.0F, 8.0F), CLOSE);
        assertEquals(7.0F, EnergyRules.stored(3.0F, 4.0F, 0.5F, true, 2.0F, 8.0F), CLOSE);
        assertEquals(8.0F, EnergyRules.stored(7.0F, 4.0F, 0.5F, false, 2.0F, 8.0F), CLOSE);
        assertEquals(7.0F, EnergyRules.stored(7.0F, 4.0F, 0.5F, false, 2.0F, 5.0F), CLOSE, "a most made smaller takes nothing away");
        assertEquals(3.0F, EnergyRules.stored(3.0F, Float.NaN, 0.5F, false, 2.0F, 8.0F), CLOSE);
    }

    @Test
    void aLaneIsStraightAheadAndAsWideAsTheBodyItMeets() {
        assertTrue(EnergyRules.isInLane(0.0, 3.0, 0.0, 1.0, 0.4, 0.6));
        assertTrue(EnergyRules.isInLane(0.7, 3.0, 0.0, 1.0, 0.4, 0.6));
        assertFalse(EnergyRules.isInLane(0.71, 3.0, 0.0, 1.0, 0.4, 0.6));
        assertTrue(EnergyRules.isInLane(1.2, 3.0, 0.0, 1.0, 0.4, 1.9), "a wide body is met from further aside");
        assertFalse(EnergyRules.isInLane(0.0, -3.0, 0.0, 1.0, 0.4, 0.6), "nobody behind him");
    }

    @Test
    void whoStandsBesideTheAttackerIsCountedBodyToBody() {
        // Two zombies, 0.6 wide: two blocks between the bodies are 2.6 from middle to middle.
        assertTrue(EnergyRules.isBeside(2.6, 2.0, 0.6, 0.6));
        assertFalse(EnergyRules.isBeside(2.61, 2.0, 0.6, 0.6));
        // A wide one is beside him from further away.
        assertTrue(EnergyRules.isBeside(3.2, 2.0, 0.6, 1.9));
        assertTrue(EnergyRules.isBeside(0.0, 0.0, 0.6, 0.6));
        assertFalse(EnergyRules.isBeside(Double.NaN, 2.0, 0.6, 0.6));
    }

    @Test
    void onlyWhoFliesBouncesNotWhoWalksAgainstTheWall() {
        // 5 blocks a second are a quarter of a block in one tick.
        assertTrue(EnergyRules.fliesFastEnough(0.25, 5.0));
        assertTrue(EnergyRules.fliesFastEnough(0.6, 5.0));
        // A zombie walks at about a tenth of a block a tick.
        assertFalse(EnergyRules.fliesFastEnough(0.1, 5.0));
        assertFalse(EnergyRules.fliesFastEnough(0.0, 0.0));
        assertFalse(EnergyRules.fliesFastEnough(Double.NaN, 5.0));
    }

    @Test
    void theEdgeOfTheRingIsFartherAcrossTheMiddle() {
        assertEquals(3.0, EnergyRules.toTheEdge(0.0, 0.0, 1.0, 0.0, 3.0), 1.0E-9);
        assertEquals(1.0, EnergyRules.toTheEdge(2.0, 0.0, 1.0, 0.0, 3.0), 1.0E-9);
        assertEquals(5.0, EnergyRules.toTheEdge(2.0, 0.0, -1.0, 0.0, 3.0), 1.0E-9);
        // He stands on it, or a little outside: there is no way left.
        assertEquals(0.0, EnergyRules.toTheEdge(3.0, 0.0, 1.0, 0.0, 3.0), 1.0E-9);
        assertEquals(0.0, EnergyRules.toTheEdge(3.5, 0.0, 0.0, 1.0, 3.0), 1.0E-9);
    }

    @Test
    void theRestAsASpanEndsWhenItMayBeUsedAgain() {
        assertEquals(new Rest(1000L, 1600L), EnergyRules.rest(1599L, 1000L, 600));
        assertEquals(Rest.OVER, EnergyRules.rest(1600L, 1000L, 600));
        assertEquals(Rest.OVER, EnergyRules.rest(1000L, EnergyRules.NEVER_USED, 600));
    }

    @Test
    void aTapIsShortAndAUsedUpPressIsNone() {
        assertTrue(EnergyRules.isQuickTap(0));
        assertTrue(EnergyRules.isQuickTap(5));
        assertFalse(EnergyRules.isQuickTap(6));
        assertFalse(EnergyRules.isQuickTap(-1));
    }

    @Test
    void twoTapsBelongTogetherWhenTheyAreClose() {
        assertTrue(EnergyRules.isSecondTap(1008L, 1000L));
        assertFalse(EnergyRules.isSecondTap(1009L, 1000L));
        assertFalse(EnergyRules.isSecondTap(1000L, EnergyRules.NEVER_USED));
        // The clock of another world may be behind.
        assertFalse(EnergyRules.isSecondTap(900L, 1000L));
    }

    @Test
    void theShroudTurnsDamageIntoCells() {
        assertEquals(1.5F, EnergyRules.cellsOf(7.5F, 5.0F), 1.0E-6F);
        assertEquals(0.0F, EnergyRules.cellsOf(7.5F, 0.0F));
        assertEquals(0.0F, EnergyRules.cellsOf(-3.0F, 5.0F));
    }
}
