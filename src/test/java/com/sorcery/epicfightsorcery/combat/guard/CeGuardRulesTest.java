package com.sorcery.epicfightsorcery.combat.guard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The rules of CE Guard (roadmap step 6.1): how cursed energy pays the stamina of a block, and which
 * blocked hit earns the feat. Read these before the code: each test name
 * is one rule.
 */
class CeGuardRulesTest {

    /** The cursed energy for a point of stamina, as the config has it. */
    private static final float PER_STAMINA = 6.5F;
    /** Floats are not exact: 0.3 minus 0.1 is 0.20000001. Results may differ by this much. */
    private static final float TOLERANCE = 0.0001F;

    // ---------------------------------------------------------------
    // The split between cursed energy and stamina
    // ---------------------------------------------------------------

    private static void assertPays(float energy, float stamina, CeGuardRules.Payment payment) {
        assertEquals(energy, payment.energyPaid(), TOLERANCE, "energy");
        assertEquals(stamina, payment.staminaCost(), TOLERANCE, "stamina");
    }

    @Test
    void enoughEnergyPaysTheBlockAlone() {
        // 6.5 for a point of stamina: a plain blow of 2 stamina takes 13.
        assertPays(13.0F, 0.0F, CeGuardRules.pay(2.0F, 100.0F, PER_STAMINA));
        assertPays(13.0F, 0.0F, CeGuardRules.pay(2.0F, 13.0F, PER_STAMINA));
    }

    @Test
    void whatTheEnergyCannotPayStaysOnTheStaminaBar() {
        // 9.75 is worth 1.5 stamina; the block costs 4.
        assertPays(9.75F, 2.5F, CeGuardRules.pay(4.0F, 9.75F, PER_STAMINA));
        assertPays(0.0F, 2.0F, CeGuardRules.pay(2.0F, 0.0F, PER_STAMINA));
    }

    @Test
    void theConfigSaysHowLongTheEnergyLasts() {
        assertPays(9.75F, 0.0F, CeGuardRules.pay(3.0F, 100.0F, PER_STAMINA / 2.0F));
        assertPays(39.0F, 0.0F, CeGuardRules.pay(3.0F, 100.0F, PER_STAMINA * 2.0F));
    }

    @Test
    void aBlockThatCostsNothingLeavesTheEnergyAlone() {
        // Raising the guard asks for 0 stamina.
        assertPays(0.0F, 0.0F, CeGuardRules.pay(0.0F, 70.0F, PER_STAMINA));
    }

    @Test
    void brokenNumbersNeverTakeOrGiveEnergy() {
        assertPays(0.0F, 0.0F, CeGuardRules.pay(Float.NaN, 50.0F, PER_STAMINA));
        assertPays(0.0F, 0.0F, CeGuardRules.pay(-2.0F, 50.0F, PER_STAMINA));
        assertPays(0.0F, 2.0F, CeGuardRules.pay(2.0F, 50.0F, 0.0F));
        assertPays(0.0F, 2.0F, CeGuardRules.pay(2.0F, Float.NaN, PER_STAMINA));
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

}
