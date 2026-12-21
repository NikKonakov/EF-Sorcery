package com.sorcery.epicfightsorcery.cemoves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.feat.Feats;
import org.junit.jupiter.api.Test;

/**
 * The rules of CE Guard (roadmap step 6.1): how the Focus pays the stamina of a block, which
 * blocked hit earns the feat, and who may use either. Read these before the code: each test name
 * is one rule.
 */
class CeGuardRulesTest {

    /** Stamina one full Focus pays for in these tests. The config default is the same number. */
    private static final float PER_FULL_FOCUS = 3.0F;
    private static final float FULL_STRENGTH = 1.0F;
    /** Floats are not exact: 0.3 minus 0.1 is 0.20000001. Results may differ by this much. */
    private static final float TOLERANCE = 0.0001F;

    // ---------------------------------------------------------------
    // The split between Focus and stamina
    // ---------------------------------------------------------------

    @Test
    void aFullFocusPaysASmallBlockAlone() {
        CeGuardRules.Payment payment = CeGuardRules.pay(0.6F, 1.0F, PER_FULL_FOCUS, FULL_STRENGTH);

        assertEquals(0.0F, payment.staminaCost(), TOLERANCE, "the stamina bar is not touched");
        assertEquals(0.8F, payment.focusLeft(), TOLERANCE, "0.6 stamina is a fifth of a Focus worth 3");
    }

    @Test
    void aBlockWorthExactlyTheFocusEmptiesIt() {
        CeGuardRules.Payment payment = CeGuardRules.pay(3.0F, 1.0F, PER_FULL_FOCUS, FULL_STRENGTH);

        assertEquals(0.0F, payment.staminaCost(), TOLERANCE);
        assertEquals(0.0F, payment.focusLeft(), TOLERANCE);
    }

    @Test
    void whatTheFocusCannotPayStaysOnTheStaminaBar() {
        // Half a Focus is worth 1.5 stamina; the block costs 4.
        CeGuardRules.Payment payment = CeGuardRules.pay(4.0F, 0.5F, PER_FULL_FOCUS, FULL_STRENGTH);

        assertEquals(2.5F, payment.staminaCost(), TOLERANCE);
        assertEquals(0.0F, payment.focusLeft(), TOLERANCE);
    }

    @Test
    void anEmptyFocusPaysNothing() {
        CeGuardRules.Payment payment = CeGuardRules.pay(2.0F, 0.0F, PER_FULL_FOCUS, FULL_STRENGTH);

        assertEquals(2.0F, payment.staminaCost(), TOLERANCE);
        assertEquals(0.0F, payment.focusLeft(), TOLERANCE);
    }

    @Test
    void aBlockThatCostsNothingLeavesTheFocusAlone() {
        // Raising the guard asks for 0 stamina. It must not drain the Focus.
        CeGuardRules.Payment payment = CeGuardRules.pay(0.0F, 0.7F, PER_FULL_FOCUS, FULL_STRENGTH);

        assertEquals(0.0F, payment.staminaCost(), TOLERANCE);
        assertEquals(0.7F, payment.focusLeft(), TOLERANCE);
    }

    @Test
    void theConfigValueZeroSwitchesThePaymentOff() {
        CeGuardRules.Payment payment = CeGuardRules.pay(2.0F, 1.0F, 0.0F, FULL_STRENGTH);

        assertEquals(2.0F, payment.staminaCost(), TOLERANCE);
        assertEquals(1.0F, payment.focusLeft(), TOLERANCE);
    }

    @Test
    void heavyArmorMakesTheFocusPayForLess() {
        // The armor rule leaves 30% of cursed energy strength in a diamond set: a full Focus is
        // then worth 0.9 stamina instead of 3.
        CeGuardRules.Payment payment = CeGuardRules.pay(3.0F, 1.0F, PER_FULL_FOCUS, 0.3F);

        assertEquals(2.1F, payment.staminaCost(), TOLERANCE);
        assertEquals(0.0F, payment.focusLeft(), TOLERANCE);
    }

    @Test
    void theSameBlockCostsMoreFocusInHeavyArmor() {
        CeGuardRules.Payment light = CeGuardRules.pay(0.6F, 1.0F, PER_FULL_FOCUS, FULL_STRENGTH);
        CeGuardRules.Payment heavy = CeGuardRules.pay(0.6F, 1.0F, PER_FULL_FOCUS, 0.3F);

        assertEquals(0.0F, heavy.staminaCost(), TOLERANCE, "a full Focus still covers it");
        assertTrue(heavy.focusLeft() < light.focusLeft(), "but more of the Focus is gone");
    }

    @Test
    void brokenNumbersNeverMakeTheFocusOrTheCostNegative() {
        CeGuardRules.Payment nanCost = CeGuardRules.pay(Float.NaN, 0.5F, PER_FULL_FOCUS, FULL_STRENGTH);
        assertEquals(0.5F, nanCost.focusLeft(), TOLERANCE);
        assertEquals(0.0F, nanCost.staminaCost(), TOLERANCE);

        CeGuardRules.Payment negativeCost = CeGuardRules.pay(-2.0F, 0.5F, PER_FULL_FOCUS, FULL_STRENGTH);
        assertEquals(0.5F, negativeCost.focusLeft(), TOLERANCE);
        assertEquals(0.0F, negativeCost.staminaCost(), TOLERANCE);

        CeGuardRules.Payment negativeStrength = CeGuardRules.pay(2.0F, 0.5F, PER_FULL_FOCUS, -1.0F);
        assertEquals(0.5F, negativeStrength.focusLeft(), TOLERANCE);
        assertEquals(2.0F, negativeStrength.staminaCost(), TOLERANCE);
    }

    // ---------------------------------------------------------------
    // Who may use it
    // ---------------------------------------------------------------

    @Test
    void aSorcererWithCeGuardPaysFromTheFocus() {
        SorceryData data = sorcererWithCeGuard();
        data.setFocus(1.0F);

        float staminaLeftToPay = CeGuardRules.payFromFocus(data, 1.5F, PER_FULL_FOCUS, FULL_STRENGTH);

        assertEquals(0.0F, staminaLeftToPay, TOLERANCE);
        assertEquals(0.5F, data.getFocus(), TOLERANCE);
    }

    @Test
    void aSorcererWithoutTheFeatPaysWithStaminaOnly() {
        SorceryData data = new SorceryData();
        data.awaken();
        data.setFocus(1.0F);

        float staminaLeftToPay = CeGuardRules.payFromFocus(data, 1.5F, PER_FULL_FOCUS, FULL_STRENGTH);

        assertEquals(1.5F, staminaLeftToPay, TOLERANCE);
        assertEquals(1.0F, data.getFocus(), TOLERANCE, "the Focus is kept for the charged hit");
    }

    @Test
    void aHumanNeverPaysFromTheFocus() {
        SorceryData data = new SorceryData();
        // Only a command can give a Human these two; the rule must hold anyway.
        data.unlockCeStep(CeStep.CE_GUARD);
        data.setFocus(1.0F);

        float staminaLeftToPay = CeGuardRules.payFromFocus(data, 1.5F, PER_FULL_FOCUS, FULL_STRENGTH);

        assertEquals(1.5F, staminaLeftToPay, TOLERANCE);
        assertEquals(1.0F, data.getFocus(), TOLERANCE);
    }

    // ---------------------------------------------------------------
    // The feat
    // ---------------------------------------------------------------

    @Test
    void aHitWorthMoreThanHalfOfMaxHealthEarnsTheFeat() {
        // A Vindicator on Normal hits for 13; a player has 20 health.
        assertTrue(CeGuardRules.isFeatHit(13.0F, 20.0F, 0.5F));
    }

    @Test
    void aHitWorthExactlyHalfIsNotEnough() {
        // The design says "more than half".
        assertFalse(CeGuardRules.isFeatHit(10.0F, 20.0F, 0.5F));
    }

    @Test
    void aZombieHitIsNotEnough() {
        assertFalse(CeGuardRules.isFeatHit(3.0F, 20.0F, 0.5F));
    }

    @Test
    void moreMaxHealthNeedsABiggerHit() {
        // With extra hearts (40 health) the same 13 damage is under half.
        assertFalse(CeGuardRules.isFeatHit(13.0F, 40.0F, 0.5F));
    }

    @Test
    void earningTheFeatIsWhatMakesTheFocusPay() {
        // The feat registry of step 2.3 opens the step; from then on a block draws on the Focus.
        SorceryData data = new SorceryData();
        data.awaken();
        data.setFocus(1.0F);
        assertEquals(0.6F, CeGuardRules.payFromFocus(data, 0.6F, 3.0F, 1.0F), 1.0e-6F, "before the feat stamina pays all");

        assertTrue(Feats.award(data, Feats.CE_GUARD), "the first time reports true");
        assertTrue(data.hasCeStep(CeStep.CE_GUARD));

        assertEquals(0.0F, CeGuardRules.payFromFocus(data, 0.6F, 3.0F, 1.0F), 1.0e-6F, "after the feat the Focus pays");
        assertEquals(0.8F, data.getFocus(), 1.0e-6F);
    }

    @Test
    void theGuardWinsOverTheHeldItemForASorcererWhoCanGuard() {
        assertTrue(CeGuardRules.guardWinsOverItemUse(true, true, true, false, true));
    }

    @Test
    void theHeldItemIsUsedWheneverOneConditionIsMissing() {
        assertFalse(CeGuardRules.guardWinsOverItemUse(false, true, true, false, true), "a Human");
        assertFalse(CeGuardRules.guardWinsOverItemUse(true, false, true, false, true), "vanilla mode: eating must work");
        assertFalse(CeGuardRules.guardWinsOverItemUse(true, true, false, false, true), "no Guard skill, or a bow");
        assertFalse(CeGuardRules.guardWinsOverItemUse(true, true, true, true, true), "a shield must still go up");
        assertFalse(CeGuardRules.guardWinsOverItemUse(true, true, true, false, false), "guard on another key");
    }

    @Test
    void onlyASorcererWithAnEmptyGuardSlotIsGivenTheGuardSkill() {
        assertTrue(CeGuardRules.shouldGiveGuardSkill(true, true));
        assertFalse(CeGuardRules.shouldGiveGuardSkill(true, false), "a skill already there is left alone");
        assertFalse(CeGuardRules.shouldGiveGuardSkill(false, true), "a Human learns it the Epic Fight way");
        assertFalse(CeGuardRules.shouldGiveGuardSkill(false, false));
    }

    private static SorceryData sorcererWithCeGuard() {
        SorceryData data = new SorceryData();
        data.awaken();
        data.unlockCeStep(CeStep.CE_GUARD);
        return data;
    }
}
