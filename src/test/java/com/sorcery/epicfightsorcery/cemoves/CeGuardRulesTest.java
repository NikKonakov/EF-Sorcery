package com.sorcery.epicfightsorcery.cemoves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.book.BookFeats;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import org.junit.jupiter.api.Test;

/**
 * The rules of CE Guard (roadmap step 6.1): how the Buffer pays the stamina of a block, which
 * blocked hit earns the feat, and who may use either. Read these before the code: each test name
 * is one rule.
 */
class CeGuardRulesTest {

    /** Stamina one full Buffer pays for in these tests. The config default is the same number. */
    private static final float PER_FULL_BUFFER = 3.0F;
    private static final float FULL_STRENGTH = 1.0F;
    /** Floats are not exact: 0.3 minus 0.1 is 0.20000001. Results may differ by this much. */
    private static final float TOLERANCE = 0.0001F;

    // ---------------------------------------------------------------
    // The split between Buffer and stamina
    // ---------------------------------------------------------------

    @Test
    void aFullBufferPaysASmallBlockAlone() {
        CeGuardRules.Payment payment = CeGuardRules.pay(0.6F, 1.0F, PER_FULL_BUFFER, FULL_STRENGTH);

        assertEquals(0.0F, payment.staminaCost(), TOLERANCE, "the stamina bar is not touched");
        assertEquals(0.8F, payment.bufferLeft(), TOLERANCE, "0.6 stamina is a fifth of a Buffer worth 3");
    }

    @Test
    void aBlockWorthExactlyTheBufferEmptiesIt() {
        CeGuardRules.Payment payment = CeGuardRules.pay(3.0F, 1.0F, PER_FULL_BUFFER, FULL_STRENGTH);

        assertEquals(0.0F, payment.staminaCost(), TOLERANCE);
        assertEquals(0.0F, payment.bufferLeft(), TOLERANCE);
    }

    @Test
    void whatTheBufferCannotPayStaysOnTheStaminaBar() {
        // Half a Buffer is worth 1.5 stamina; the block costs 4.
        CeGuardRules.Payment payment = CeGuardRules.pay(4.0F, 0.5F, PER_FULL_BUFFER, FULL_STRENGTH);

        assertEquals(2.5F, payment.staminaCost(), TOLERANCE);
        assertEquals(0.0F, payment.bufferLeft(), TOLERANCE);
    }

    @Test
    void anEmptyBufferPaysNothing() {
        CeGuardRules.Payment payment = CeGuardRules.pay(2.0F, 0.0F, PER_FULL_BUFFER, FULL_STRENGTH);

        assertEquals(2.0F, payment.staminaCost(), TOLERANCE);
        assertEquals(0.0F, payment.bufferLeft(), TOLERANCE);
    }

    @Test
    void aBlockThatCostsNothingLeavesTheBufferAlone() {
        // Raising the guard asks for 0 stamina. It must not drain the Buffer.
        CeGuardRules.Payment payment = CeGuardRules.pay(0.0F, 0.7F, PER_FULL_BUFFER, FULL_STRENGTH);

        assertEquals(0.0F, payment.staminaCost(), TOLERANCE);
        assertEquals(0.7F, payment.bufferLeft(), TOLERANCE);
    }

    @Test
    void theConfigValueZeroSwitchesThePaymentOff() {
        CeGuardRules.Payment payment = CeGuardRules.pay(2.0F, 1.0F, 0.0F, FULL_STRENGTH);

        assertEquals(2.0F, payment.staminaCost(), TOLERANCE);
        assertEquals(1.0F, payment.bufferLeft(), TOLERANCE);
    }

    @Test
    void heavyArmorMakesTheBufferPayForLess() {
        // The armor rule leaves 30% of cursed energy strength in a diamond set: a full Buffer is
        // then worth 0.9 stamina instead of 3.
        CeGuardRules.Payment payment = CeGuardRules.pay(3.0F, 1.0F, PER_FULL_BUFFER, 0.3F);

        assertEquals(2.1F, payment.staminaCost(), TOLERANCE);
        assertEquals(0.0F, payment.bufferLeft(), TOLERANCE);
    }

    @Test
    void theSameBlockCostsMoreBufferInHeavyArmor() {
        CeGuardRules.Payment light = CeGuardRules.pay(0.6F, 1.0F, PER_FULL_BUFFER, FULL_STRENGTH);
        CeGuardRules.Payment heavy = CeGuardRules.pay(0.6F, 1.0F, PER_FULL_BUFFER, 0.3F);

        assertEquals(0.0F, heavy.staminaCost(), TOLERANCE, "a full Buffer still covers it");
        assertTrue(heavy.bufferLeft() < light.bufferLeft(), "but more of the Buffer is gone");
    }

    @Test
    void brokenNumbersNeverMakeTheBufferOrTheCostNegative() {
        CeGuardRules.Payment nanCost = CeGuardRules.pay(Float.NaN, 0.5F, PER_FULL_BUFFER, FULL_STRENGTH);
        assertEquals(0.5F, nanCost.bufferLeft(), TOLERANCE);
        assertEquals(0.0F, nanCost.staminaCost(), TOLERANCE);

        CeGuardRules.Payment negativeCost = CeGuardRules.pay(-2.0F, 0.5F, PER_FULL_BUFFER, FULL_STRENGTH);
        assertEquals(0.5F, negativeCost.bufferLeft(), TOLERANCE);
        assertEquals(0.0F, negativeCost.staminaCost(), TOLERANCE);

        CeGuardRules.Payment negativeStrength = CeGuardRules.pay(2.0F, 0.5F, PER_FULL_BUFFER, -1.0F);
        assertEquals(0.5F, negativeStrength.bufferLeft(), TOLERANCE);
        assertEquals(2.0F, negativeStrength.staminaCost(), TOLERANCE);
    }

    // ---------------------------------------------------------------
    // Who may use it
    // ---------------------------------------------------------------

    @Test
    void aSorcererWithCeGuardPaysFromTheBuffer() {
        SorceryData data = sorcererWithCeGuard();
        data.setBuffer(1.0F);

        float staminaLeftToPay = CeGuardRules.payFromBuffer(data, 1.5F, PER_FULL_BUFFER, FULL_STRENGTH);

        assertEquals(0.0F, staminaLeftToPay, TOLERANCE);
        assertEquals(0.5F, data.getBuffer(), TOLERANCE);
    }

    @Test
    void aSorcererWithoutTheFeatPaysWithStaminaOnly() {
        SorceryData data = new SorceryData();
        data.awaken();
        data.setBuffer(1.0F);

        float staminaLeftToPay = CeGuardRules.payFromBuffer(data, 1.5F, PER_FULL_BUFFER, FULL_STRENGTH);

        assertEquals(1.5F, staminaLeftToPay, TOLERANCE);
        assertEquals(1.0F, data.getBuffer(), TOLERANCE, "the Buffer is kept for the charged hit");
    }

    @Test
    void aHumanNeverPaysFromTheBuffer() {
        SorceryData data = new SorceryData();
        // Only a command can give a Human these two; the rule must hold anyway.
        data.unlockCeStep(CeStep.CE_GUARD);
        data.setBuffer(1.0F);

        float staminaLeftToPay = CeGuardRules.payFromBuffer(data, 1.5F, PER_FULL_BUFFER, FULL_STRENGTH);

        assertEquals(1.5F, staminaLeftToPay, TOLERANCE);
        assertEquals(1.0F, data.getBuffer(), TOLERANCE);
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
    void theFeatOpensTheCeGuardStepOnce() {
        SorceryData data = new SorceryData();
        data.awaken();

        assertTrue(CeGuardRules.grantFeat(data), "the first time reports true");
        assertTrue(data.hasFeat(CeGuardRules.FEAT));
        assertTrue(data.hasCeStep(CeStep.CE_GUARD));
        assertFalse(CeGuardRules.grantFeat(data), "the second time changes nothing");
        assertEquals(1, data.getFeats().size());
    }

    @Test
    void aHumanCannotEarnTheFeat() {
        SorceryData data = new SorceryData();

        assertFalse(CeGuardRules.grantFeat(data));
        assertTrue(data.getFeats().isEmpty());
        assertFalse(data.hasCeStep(CeStep.CE_GUARD));
    }

    @Test
    void theBookListsTheSameFeatId() {
        // The Feats tab shows "???" until this exact id is in the player's data.
        assertTrue(BookFeats.ALL.contains(CeGuardRules.FEAT));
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
