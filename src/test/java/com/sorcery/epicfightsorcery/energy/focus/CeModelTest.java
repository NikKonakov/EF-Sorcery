package com.sorcery.epicfightsorcery.energy.focus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The cursed energy rules of roadmap step 2.1, one rule per test. Read this file before
 * {@link CeModel}: each test name is a sentence about the game, and the numbers in it are the
 * ones a player would see with the default config.
 * <p>
 * The tests need no Minecraft: {@link CeModel} is plain arithmetic.
 */
class CeModelTest {

    /** How far two decimal numbers may differ and still count as equal. */
    private static final float CLOSE = 0.0001F;

    /** The default config: the design doc's armor numbers and the first guesses for the rest. */
    private static final CeTuning DEFAULTS = tuning(7, 20, 0.70F);

    private static CeTuning tuning(int armorFreePoints, int armorFullPenaltyPoints, float armorMaxPenalty) {
        return new CeTuning(
            armorFreePoints, armorFullPenaltyPoints, armorMaxPenalty,
            1.0F,   // CE per point of damage dealt
            0.5F,   // CE per point of damage taken
            0.1F,   // CE per second out of combat, above the reserve: the slow part
            0.015F, // share of the capacity per second out of combat, below the reserve: the fast part
            100.0F, // capacity
            0.3F,   // reserve, as a share of the capacity
            0.02F,  // cells of the Focus that leak per second
            6.0F,   // damage a weapon hit with a full Focus adds, before the weapon's share
            1.0F);  // what every price is multiplied by
    }

    /** The defaults with another size of the bar, as a balance profile sets it. */
    private static CeTuning withCapacity(float capacity, float skillPriceFactor) {
        return new CeTuning(7, 20, 0.70F, 1.0F, 0.5F, 0.1F, 0.015F, capacity, 0.3F, 0.02F, 6.0F, skillPriceFactor);
    }

    // =====================================================================
    // Armor: the price of being a Sorcerer (design doc section 3)
    // =====================================================================

    @Test
    void cursedEnergyKeepsFullStrengthWithNoArmorAndInLeather() {
        assertEquals(1.0F, CeModel.armorStrength(0, DEFAULTS), CLOSE);
        assertEquals(1.0F, CeModel.armorStrength(3, DEFAULTS), CLOSE);
        // A full leather set has 7 armor points.
        assertEquals(1.0F, CeModel.armorStrength(7, DEFAULTS), CLOSE);
    }

    @Test
    void aFullGoldenSetLeavesAbout78Percent() {
        assertEquals(0.7846F, CeModel.armorStrength(11, DEFAULTS), CLOSE);
    }

    @Test
    void aFullChainmailSetLeavesAbout73Percent() {
        assertEquals(0.7308F, CeModel.armorStrength(12, DEFAULTS), CLOSE);
    }

    @Test
    void aFullIronSetLeavesAbout57Percent() {
        assertEquals(0.5692F, CeModel.armorStrength(15, DEFAULTS), CLOSE);
    }

    @Test
    void aFullDiamondSetLeaves30Percent() {
        assertEquals(0.30F, CeModel.armorStrength(20, DEFAULTS), CLOSE);
    }

    @Test
    void armorBeyondDiamondDoesNotWeakenCursedEnergyFurther() {
        // Armor from other mods can go past 20 points. The penalty stops at its maximum.
        assertEquals(0.30F, CeModel.armorStrength(30, DEFAULTS), CLOSE);
    }

    @Test
    void theStrengthFallsInAStraightLineBetweenLeatherAndDiamond() {
        float step = CeModel.armorStrength(8, DEFAULTS) - CeModel.armorStrength(9, DEFAULTS);
        for (int armor = 7; armor < 20; armor++) {
            float drop = CeModel.armorStrength(armor, DEFAULTS) - CeModel.armorStrength(armor + 1, DEFAULTS);
            assertEquals(step, drop, CLOSE, "the drop from " + armor + " to " + (armor + 1) + " armor points");
        }
    }

    @Test
    void negativeArmorCountsAsNoArmor() {
        // A curse or another mod can push the armor value below zero.
        assertEquals(1.0F, CeModel.armorStrength(-4, DEFAULTS), CLOSE);
    }

    @Test
    void aConfigWithNoRoomBetweenTheTwoArmorPointsBecomesAStep() {
        // A pack author can set freePoints to fullPenaltyPoints or above. Then there is no line
        // to walk down: armor up to freePoints is free, anything heavier pays the full penalty.
        CeTuning noSlope = tuning(10, 10, 0.70F);
        assertEquals(1.0F, CeModel.armorStrength(10, noSlope), CLOSE);
        assertEquals(0.30F, CeModel.armorStrength(11, noSlope), CLOSE);

        CeTuning upsideDown = tuning(15, 5, 0.70F);
        assertEquals(1.0F, CeModel.armorStrength(15, upsideDown), CLOSE);
        assertEquals(0.30F, CeModel.armorStrength(16, upsideDown), CLOSE);
    }

    @Test
    void aMaxPenaltyOfZeroSwitchesTheArmorRuleOff() {
        assertEquals(1.0F, CeModel.armorStrength(20, tuning(7, 20, 0.0F)), CLOSE);
    }

    // =====================================================================
    // Where cursed energy comes from (design doc section 4)
    // =====================================================================

    @Test
    void aHitGivesCursedEnergyForTheDamageItDeals() {
        // 6 damage on a zombie with 20 health, no armor on the Sorcerer.
        assertEquals(6.0F, CeModel.gainOnHitDealt(6.0F, 20.0F, 1.0F, DEFAULTS), CLOSE);
    }

    @Test
    void aKillingBlowGivesOnlyForTheHealthTheTargetStillHad() {
        // 50 damage on a target with 3 health left counts as 3. Overkill farms nothing.
        assertEquals(3.0F, CeModel.gainOnHitDealt(50.0F, 3.0F, 1.0F, DEFAULTS), CLOSE);
    }

    @Test
    void takingAHitGivesLessThanDealingOne() {
        float dealt = CeModel.gainOnHitDealt(6.0F, 20.0F, 1.0F, DEFAULTS);
        float taken = CeModel.gainOnHitTaken(6.0F, 20.0F, 1.0F, DEFAULTS);
        assertEquals(3.0F, taken, CLOSE);
        assertTrue(taken < dealt);
    }

    @Test
    void aHitThatKillsYouCountsOnlyForTheHealthYouHad() {
        assertEquals(1.0F, CeModel.gainOnHitTaken(40.0F, 2.0F, 1.0F, DEFAULTS), CLOSE);
    }

    @Test
    void aFullDiamondSetCutsTheGainToAbout30Percent() {
        // The in-game check of step 2.4: the same punch, bare and in diamond.
        float diamond = CeModel.armorStrength(20, DEFAULTS);
        assertEquals(1.8F, CeModel.gainOnHitDealt(6.0F, 20.0F, diamond, DEFAULTS), CLOSE);
        assertEquals(0.9F, CeModel.gainOnHitTaken(6.0F, 20.0F, diamond, DEFAULTS), CLOSE);
    }

    @Test
    void aHitThatDealsNoDamageGivesNothing() {
        assertEquals(0.0F, CeModel.gainOnHitDealt(0.0F, 20.0F, 1.0F, DEFAULTS), CLOSE);
        assertEquals(0.0F, CeModel.gainOnHitDealt(-5.0F, 20.0F, 1.0F, DEFAULTS), CLOSE);
        assertEquals(0.0F, CeModel.gainOnHitDealt(6.0F, 0.0F, 1.0F, DEFAULTS), CLOSE);
        assertEquals(0.0F, CeModel.gainOnHitTaken(0.0F, 20.0F, 1.0F, DEFAULTS), CLOSE);
    }

    @Test
    void brokenNumbersGiveNothingInsteadOfPoisoningThePool() {
        // NaN ("not a number") comes out of a division of 0 by 0. Once it is in a sum it never leaves.
        assertEquals(0.0F, CeModel.gainOnHitDealt(Float.NaN, 20.0F, 1.0F, DEFAULTS), CLOSE);
        assertEquals(0.0F, CeModel.gainOnHitDealt(6.0F, Float.NaN, 1.0F, DEFAULTS), CLOSE);
        assertEquals(0.0F, CeModel.gainOnHitTaken(Float.NaN, 20.0F, 1.0F, DEFAULTS), CLOSE);
        assertEquals(40.0F, CeModel.add(40.0F, Float.NaN, DEFAULTS), CLOSE);
    }

    @Test
    void gainsAddUpToTheCapacityAndNoFurther() {
        assertEquals(46.0F, CeModel.add(40.0F, 6.0F, DEFAULTS), CLOSE);
        assertEquals(100.0F, CeModel.add(97.0F, 6.0F, DEFAULTS), CLOSE);
        assertEquals(100.0F, CeModel.add(100.0F, 6.0F, DEFAULTS), CLOSE);
    }

    @Test
    void aGainNeverLowersCursedEnergyThatIsAlreadyAboveTheCapacity() {
        // An admin can set any amount with /sorcery energy. A hit must not take it away.
        assertEquals(500.0F, CeModel.add(500.0F, 6.0F, DEFAULTS), CLOSE);
    }

    @Test
    void aGainIsNeverNegative() {
        assertEquals(40.0F, CeModel.add(40.0F, -6.0F, DEFAULTS), CLOSE);
    }

    // =====================================================================
    // The reserve: what a Cursed Relic gives for good (roadmap question 12)
    // =====================================================================

    @Test
    void everySorcererHasTheReserve() {
        // Also a Sorcerer who chose the path in the book and never ate a relic.
        assertEquals(30.0F, CeModel.reserveOf(true, false, DEFAULTS), CLOSE);
        assertEquals(30.0F, CeModel.reserveOf(true, true, DEFAULTS), CLOSE);
    }

    @Test
    void aHumanWhoAteARelicHasTheReserveToo() {
        assertEquals(30.0F, CeModel.reserveOf(false, true, DEFAULTS), CLOSE);
    }

    @Test
    void aPlainHumanHasNoReserve() {
        assertEquals(0.0F, CeModel.reserveOf(false, false, DEFAULTS), CLOSE);
    }

    @Test
    void eatingARelicOrAwakeningFillsCursedEnergyUpToTheReserve() {
        assertEquals(30.0F, CeModel.fillToReserve(0.0F, 30.0F), CLOSE);
        assertEquals(30.0F, CeModel.fillToReserve(12.5F, 30.0F), CLOSE);
    }

    @Test
    void fillingToTheReserveNeverTakesCursedEnergyAway() {
        assertEquals(64.0F, CeModel.fillToReserve(64.0F, 30.0F), CLOSE);
    }

    // =====================================================================
    // Regeneration, out of combat only: fast up to the reserve, much slower
    // from there to the capacity
    // =====================================================================

    @Test
    void belowTheReserveCursedEnergyComesBackFast() {
        // 1.5 per second is 0.075 per tick.
        assertEquals(5.075F, CeModel.regenTick(5.0F, 30.0F, false, DEFAULTS), CLOSE);
        assertEquals(6.5F, CeModel.regen(5.0F, 30.0F, false, 20, DEFAULTS), CLOSE);
    }

    @Test
    void anEmptyPoolNeedsAbout20SecondsToReachTheReserve() {
        float cursedEnergy = 0.0F;
        int ticks = 0;
        // The second condition ends the loop if regeneration ever stops working, so the test fails instead of hanging.
        while (cursedEnergy < 30.0F && ticks < 100_000) {
            cursedEnergy = CeModel.regenTick(cursedEnergy, 30.0F, false, DEFAULTS);
            ticks++;
        }
        int seconds = ticks / CeTuning.TICKS_PER_SECOND;
        assertTrue(seconds >= 19 && seconds <= 21, "took " + seconds + " seconds");
    }

    @Test
    void aboveTheReserveCursedEnergyComesBackMuchSlower() {
        // 0.1 per second: fifteen times slower than below the reserve.
        assertEquals(30.1F, CeModel.regen(30.0F, 30.0F, false, 20, DEFAULTS), CLOSE);
        assertEquals(64.1F, CeModel.regen(64.0F, 30.0F, false, 20, DEFAULTS), CLOSE);
    }

    @Test
    void fromTheReserveToTheCapacityTakesMoreThanTenMinutes() {
        // Waiting around, or running from a fight to refill, is not worth it.
        float cursedEnergy = 30.0F;
        int seconds = 0;
        while (cursedEnergy < 100.0F && seconds < 100_000) {
            cursedEnergy = CeModel.regen(cursedEnergy, 30.0F, false, 20, DEFAULTS);
            seconds++;
        }
        assertTrue(seconds >= 690 && seconds <= 710, "took " + seconds + " seconds");
    }

    @Test
    void aStepThatCrossesTheReserveUsesEachSpeedForItsPart() {
        // From 29.25 the fast part needs half a second; the other half second is slow: 30.05.
        assertEquals(30.05F, CeModel.regen(29.25F, 30.0F, false, 20, DEFAULTS), CLOSE);
    }

    @Test
    void regenerationStopsExactlyAtTheCapacity() {
        assertEquals(100.0F, CeModel.regen(99.99F, 30.0F, false, 20, DEFAULTS), 0.0F);
        assertEquals(100.0F, CeModel.regen(100.0F, 30.0F, false, 20, DEFAULTS), 0.0F);
        // More than the capacity, set by a command: regeneration never takes it away.
        assertEquals(150.0F, CeModel.regen(150.0F, 30.0F, false, 20, DEFAULTS), 0.0F);
    }

    @Test
    void nothingRegeneratesInCombat() {
        // In a fight cursed energy comes from the fight alone.
        assertEquals(5.0F, CeModel.regenTick(5.0F, 30.0F, true, DEFAULTS), 0.0F);
        assertEquals(5.0F, CeModel.regen(5.0F, 30.0F, true, 20, DEFAULTS), 0.0F);
        assertEquals(64.0F, CeModel.regen(64.0F, 30.0F, true, 20, DEFAULTS), 0.0F);
    }

    @Test
    void aPlayerWithNoReserveRegeneratesNothing() {
        assertEquals(0.0F, CeModel.regenTick(0.0F, 0.0F, false, DEFAULTS), 0.0F);
        assertEquals(40.0F, CeModel.regen(40.0F, 0.0F, false, 20, DEFAULTS), 0.0F);
    }

    @Test
    void oneSecondOfRegenerationInOneStepGivesTheSameAsTwentyTicks() {
        // The game regenerates once a second and not every tick, to send fewer updates (step 2.4).
        float tickByTick = 29.0F;
        for (int tick = 0; tick < 20; tick++) {
            tickByTick = CeModel.regenTick(tickByTick, 30.0F, false, DEFAULTS);
        }
        assertEquals(tickByTick, CeModel.regen(29.0F, 30.0F, false, 20, DEFAULTS), 0.001F);
    }

    @Test
    void aStepOfNoTicksChangesNothing() {
        assertEquals(5.0F, CeModel.regen(5.0F, 30.0F, false, 0, DEFAULTS), 0.0F);
    }

    @Test
    void theFastPartIsNeverSlowerThanTheSlowPart() {
        // A config with the two speeds swapped must not make the pool crawl below the reserve.
        CeTuning swapped = new CeTuning(7, 20, 0.70F, 1.0F, 0.5F, 2.0F, 0.0F, 100.0F, 0.3F, 0.02F, 6.0F, 1.0F);
        assertEquals(7.0F, CeModel.regen(5.0F, 30.0F, false, 20, swapped), CLOSE);
    }

    // =====================================================================
    // The charge of the battle-mode stance
    // (added after the author's play-test of milestone M2)
    // =====================================================================

    @Test
    void theStanceRaisesAnEmptyFocusToItsLevel() {
        assertEquals(0.25F, CeModel.raiseTo(0.0F, 0.25F), CLOSE);
        assertEquals(0.25F, CeModel.raiseTo(0.1F, 0.25F), CLOSE);
    }

    @Test
    void theStanceNeverLowersAFocusThatHoldsMore() {
        assertEquals(0.6F, CeModel.raiseTo(0.6F, 0.25F), 0.0F);
        // Taking the stance again right away gives nothing more.
        assertEquals(0.25F, CeModel.raiseTo(CeModel.raiseTo(0.0F, 0.25F), 0.25F), CLOSE);
    }

    @Test
    void aBrokenStanceLevelNeverLowersTheFocusOrOverfillsIt() {
        assertEquals(0.4F, CeModel.raiseTo(0.4F, -1.0F), 0.0F);
        assertEquals(0.4F, CeModel.raiseTo(0.4F, Float.NaN), 0.0F);
        assertEquals(1.0F, CeModel.raiseTo(0.4F, 9.0F), 0.0F);
    }

    // =====================================================================
    // The Focus leaks slowly
    // =====================================================================

    @Test
    void oneTickLeaksATinyShareOfTheFocus() {
        // 0.02 per second is 0.001 per tick.
        assertEquals(0.499F, CeModel.leakTick(0.5F, 1, DEFAULTS), CLOSE);
    }

    @Test
    void aFullFocusNeedsAbout50SecondsToLeakAway() {
        float focus = 1.0F;
        int ticks = 0;
        while (focus > 0.0F && ticks < 100000) {
            focus = CeModel.leakTick(focus, 1, DEFAULTS);
            ticks++;
        }
        int seconds = ticks / CeTuning.TICKS_PER_SECOND;
        assertTrue(seconds >= 49 && seconds <= 51, "took " + seconds + " seconds");
    }

    @Test
    void theFocusNeverLeaksBelowEmpty() {
        assertEquals(0.0F, CeModel.leakTick(0.0005F, 1, DEFAULTS), 0.0F);
        assertEquals(0.0F, CeModel.leakTick(0.0F, 1, DEFAULTS), 0.0F);
    }

    @Test
    void aLeakOfZeroKeepsTheFocusForGood() {
        CeTuning noLeak = new CeTuning(7, 20, 0.70F, 1.0F, 0.5F, 0.1F, 0.015F, 100.0F, 0.3F, 0.0F, 6.0F, 1.0F);
        assertEquals(0.5F, CeModel.leakTick(0.5F, 1, noLeak), 0.0F);
    }

    @Test
    void oneSecondOfLeakInOneStepGivesTheSameAsTwentyTicks() {
        // The game leaks once a second and not every tick, to send fewer updates (step 2.6).
        float tickByTick = 0.5F;
        for (int tick = 0; tick < 20; tick++) {
            tickByTick = CeModel.leakTick(tickByTick, 1, DEFAULTS);
        }
        assertEquals(0.48F, CeModel.leak(0.5F, 20, 1, DEFAULTS), CLOSE);
        assertEquals(tickByTick, CeModel.leak(0.5F, 20, 1, DEFAULTS), CLOSE);
        assertEquals(0.0F, CeModel.leak(0.01F, 20, 1, DEFAULTS), 0.0F);
        assertEquals(0.5F, CeModel.leak(0.5F, 0, 1, DEFAULTS), 0.0F);
    }

    @Test
    void aCellLeaksAsFastAtEveryStep() {
        // The leak is given in cells. Four cells share the bar, so the bar shrinks a quarter as fast.
        assertEquals(0.5F - 0.02F / 4, CeModel.leak(0.5F, 20, 4, DEFAULTS), CLOSE);
        assertEquals(0.5F - 0.02F / 6, CeModel.leak(0.5F, 20, 6, DEFAULTS), CLOSE);
    }

    // =====================================================================
    // A charged Focus holds its level first
    // =====================================================================

    /** The default hold: 20 seconds. */
    private static final int HOLD = 20 * CeTuning.TICKS_PER_SECOND;

    @Test
    void forTwentySecondsAfterChargingTheFocusKeepsItsLevel() {
        // Charged 1 second ago, then 10 and 20 seconds ago: nothing is lost yet.
        assertEquals(1.0F, CeModel.leakAfterHold(1.0F, 20, 20, HOLD, 1, DEFAULTS), 0.0F);
        assertEquals(1.0F, CeModel.leakAfterHold(1.0F, 200, 20, HOLD, 1, DEFAULTS), 0.0F);
        assertEquals(1.0F, CeModel.leakAfterHold(1.0F, HOLD, 20, HOLD, 1, DEFAULTS), 0.0F);
    }

    @Test
    void afterTheHoldTheFocusLeaksAsBefore() {
        // 21 seconds after charging: the first second of leak, 2% of a full Focus.
        assertEquals(0.98F, CeModel.leakAfterHold(1.0F, HOLD + 20, 20, HOLD, 1, DEFAULTS), CLOSE);
        // Much later the hold changes nothing any more.
        assertEquals(CeModel.leak(0.5F, 20, 1, DEFAULTS), CeModel.leakAfterHold(0.5F, 5000, 20, HOLD, 1, DEFAULTS), 0.0F);
    }

    @Test
    void aStepThatCrossesTheEndOfTheHoldLeaksOnlyForItsLaterPart() {
        // The step covers one second, and the hold ended half a second ago: 10 ticks of leak.
        assertEquals(CeModel.leak(1.0F, 10, 1, DEFAULTS), CeModel.leakAfterHold(1.0F, HOLD + 10, 20, HOLD, 1, DEFAULTS), 0.0F);
    }

    @Test
    void aHoldOfZeroIsTheOldRuleTheLeakStartsAtOnce() {
        assertEquals(CeModel.leak(1.0F, 20, 1, DEFAULTS), CeModel.leakAfterHold(1.0F, 20, 20, 0, 1, DEFAULTS), 0.0F);
        // A negative hold from a broken config counts as none.
        assertEquals(CeModel.leak(1.0F, 20, 1, DEFAULTS), CeModel.leakAfterHold(1.0F, 20, 20, -5, 1, DEFAULTS), 0.0F);
    }

    // =====================================================================
    // The charged hit: the whole Focus on one hit (step 2.6)
    // =====================================================================

    @Test
    void aHitWithAFullFocusAddsTheFullChargedDamage() {
        // The base number of a charged hit, before the weapon's share: +6. A fist adds
        // none of it to the punch (CeModel.chargedHit); a weapon still does.
        assertEquals(6.0F, CeModel.chargedHitDamage(1.0F, 1.0F, DEFAULTS), CLOSE);
    }

    @Test
    void aHitWithHalfAFocusAddsHalf() {
        assertEquals(3.0F, CeModel.chargedHitDamage(0.5F, 1.0F, DEFAULTS), CLOSE);
    }

    @Test
    void aHitWithAnEmptyFocusIsAnOrdinaryHit() {
        assertEquals(0.0F, CeModel.chargedHitDamage(0.0F, 1.0F, DEFAULTS), 0.0F);
    }

    @Test
    void heavyArmorWeakensTheChargedHitButNeverBelowAnOrdinaryHit() {
        float diamond = CeModel.armorStrength(20, DEFAULTS);
        // 30% of the charge is left: +1.8 instead of +6.
        assertEquals(1.8F, CeModel.chargedHitDamage(1.0F, diamond, DEFAULTS), CLOSE);
        assertEquals(0.0F, CeModel.chargedHitDamage(1.0F, 0.0F, DEFAULTS), 0.0F);
    }

    @Test
    void aBrokenFocusValueNeverLowersOrExplodesTheDamage() {
        assertEquals(0.0F, CeModel.chargedHitDamage(Float.NaN, 1.0F, DEFAULTS), 0.0F);
        assertEquals(0.0F, CeModel.chargedHitDamage(-1.0F, 1.0F, DEFAULTS), 0.0F);
        assertEquals(6.0F, CeModel.chargedHitDamage(7.0F, 1.0F, DEFAULTS), CLOSE);
    }

    // =====================================================================
    // Fists and weapons: fists stay the best carrier (step 2.7)
    // =====================================================================

    /** The default config: 60% of the effect and 2 extra durability. */
    private static final WeaponTuning WEAPON_DEFAULTS = new WeaponTuning(0.6F, 2);

    private static CeModel.ChargedHit hit(float focus, CeModel.Carrier carrier) {
        return CeModel.chargedHit(focus, 1.0F, carrier, DEFAULTS, WEAPON_DEFAULTS);
    }

    @Test
    void aFistHitWithTheFocusAddsNothingToThePunch() {
        // The energy of a fist arrives as the second impact of Divergent Fist
        // (DivergentFistRulesTest); the punch itself stays a plain punch.
        CeModel.ChargedHit fist = hit(1.0F, CeModel.Carrier.FIST);
        assertEquals(0.0F, fist.extraDamage(), 0.0F);
        assertEquals(0, fist.extraDurabilityLoss());
    }

    @Test
    void aWeaponHitWithTheFocusIsWeakerThanTheFistsEnergyAndWearsTheWeapon() {
        CeModel.ChargedHit sword = hit(1.0F, CeModel.Carrier.WEAPON);
        // 60% of focus.chargedHitDamage, 6.
        assertEquals(3.6F, sword.extraDamage(), CLOSE);
        assertEquals(2, sword.extraDurabilityLoss());
    }

    /** The Focus has no price, so nothing is owed. */
    @Test
    void anUnbreakableWeaponDoesNotWear() {
        CeModel.ChargedHit unbreakable = hit(1.0F, CeModel.Carrier.UNBREAKABLE_WEAPON);
        assertEquals(3.6F, unbreakable.extraDamage(), CLOSE);
        assertEquals(0, unbreakable.extraDurabilityLoss());
    }

    @Test
    void aFistNeverGetsDamageFromTheFocusWhateverItHolds() {
        for (float focus = 0.0F; focus <= 1.0F; focus += 0.125F) {
            assertEquals(0.0F, hit(focus, CeModel.Carrier.FIST).extraDamage(), 0.0F, "a fist got damage from the Focus at " + focus);
        }
    }

    /** The game lets a weapon spend only an almost full Focus (DivergentFistRulesTest); the amount itself is a straight line. */
    @Test
    void halfAFocusOnAWeaponGivesHalf() {
        CeModel.ChargedHit sword = hit(0.5F, CeModel.Carrier.WEAPON);
        assertEquals(1.8F, sword.extraDamage(), CLOSE);
        assertEquals(2, sword.extraDurabilityLoss());
    }

    @Test
    void anEmptyFocusOnAWeaponIsAnOrdinaryHit() {
        CeModel.ChargedHit sword = hit(0.0F, CeModel.Carrier.WEAPON);
        assertEquals(0.0F, sword.extraDamage(), 0.0F);
        assertEquals(0, sword.extraDurabilityLoss());
    }

    @Test
    void armorWeakensAWeaponHitTheSameWayAsTheFistsEnergy() {
        float diamond = CeModel.armorStrength(20, DEFAULTS);
        CeModel.ChargedHit sword = CeModel.chargedHit(1.0F, diamond, CeModel.Carrier.WEAPON, DEFAULTS, WEAPON_DEFAULTS);
        // 30% of the charge is left by the armor, and 60% of that by the weapon.
        assertEquals(1.08F, sword.extraDamage(), CLOSE);
    }

    @Test
    void brokenWeaponNumbersNeverMakeAHitWeakerThanOrdinary() {
        WeaponTuning broken = new WeaponTuning(-3.0F, -5);
        CeModel.ChargedHit sword = CeModel.chargedHit(1.0F, 1.0F, CeModel.Carrier.WEAPON, DEFAULTS, broken);
        assertEquals(0.0F, sword.extraDamage(), 0.0F);
        assertEquals(0, sword.extraDurabilityLoss());

        CeModel.ChargedHit nanFocus = hit(Float.NaN, CeModel.Carrier.WEAPON);
        assertEquals(0.0F, nanFocus.extraDamage(), 0.0F);
    }

    // ---- what cursed energy is spent on ----

    @Test
    void aPriceIsPointsAndAShareOfTheFullBar() {
        assertEquals(10.0F, CeModel.priceOf(CeCost.flat(10.0F), DEFAULTS), CLOSE);
        assertEquals(45.0F, CeModel.priceOf(new CeCost(25.0F, 0.2F), DEFAULTS), CLOSE);
        assertEquals(0.0F, CeModel.priceOf(new CeCost(-1.0F, -1.0F), DEFAULTS), 0.0F);
        assertEquals(0.0F, CeModel.priceOf(new CeCost(Float.NaN, Float.NaN), DEFAULTS), 0.0F);
    }

    @Test
    void aPlainPriceIsTheSameForEveryBarAndABigOneGrowsWithIt() {
        CeTuning wide = withCapacity(140.0F, 1.0F);
        assertEquals(10.0F, CeModel.priceOf(CeCost.flat(10.0F), wide), CLOSE, "a longer bar pays for more of them");
        assertEquals(53.0F, CeModel.priceOf(new CeCost(25.0F, 0.2F), wide), CLOSE, "a burst keeps its weight");
        CeTuning narrow = withCapacity(50.0F, 1.0F);
        assertEquals(35.0F, CeModel.priceOf(new CeCost(25.0F, 0.2F), narrow), CLOSE);
        assertTrue(CeModel.priceOf(new CeCost(25.0F, 0.2F), narrow) <= narrow.capacity(), "a small bar can still pay for a burst");
    }

    @Test
    void aVowMultipliesWhatItIsAskedAbout() {
        assertEquals(12.5F, CeModel.underAVow(25.0F, 0.5F), CLOSE);
        assertEquals(25.0F, CeModel.underAVow(25.0F, 1.0F), 0.0F, "without a vow nothing changes");
        assertEquals(0.0F, CeModel.underAVow(-5.0F, 2.0F), 0.0F);
        assertEquals(0.0F, CeModel.underAVow(5.0F, Float.NaN), 0.0F);
    }

    @Test
    void theProfileMultipliesTheWholePrice() {
        CeTuning cheap = withCapacity(140.0F, 0.55F);
        assertEquals(5.5F, CeModel.priceOf(CeCost.flat(10.0F), cheap), CLOSE);
        assertEquals(29.15F, CeModel.priceOf(new CeCost(25.0F, 0.2F), cheap), CLOSE);
        assertEquals(0.0F, CeModel.priceOf(CeCost.flat(10.0F), withCapacity(100.0F, -1.0F)), 0.0F, "no price ever pays you");
    }

    @Test
    void theReserveAndItsReturnGrowWithTheBar() {
        CeTuning wide = withCapacity(140.0F, 1.0F);
        float reserve = CeModel.reserveOf(true, false, wide);
        assertEquals(42.0F, reserve, CLOSE);
        assertEquals(2.1F, CeModel.regen(0.0F, reserve, false, 20, wide), CLOSE);
        assertEquals(35.0F, CeModel.shareOf(0.25F, wide), CLOSE);
        assertEquals(0.0F, CeModel.shareOf(-0.25F, wide), 0.0F);
        assertEquals(CeModel.reserveOf(true, false, DEFAULTS) / DEFAULTS.capacity(), reserve / wide.capacity(), CLOSE, "the same part of either bar");
    }

    @Test
    void nothingIsSoldOnCredit() {
        assertTrue(CeModel.canPay(45.0F, 45.0F));
        assertTrue(!CeModel.canPay(44.9F, 45.0F));
        assertTrue(CeModel.canPay(0.0F, 0.0F));
    }

    @Test
    void afterAPaymentTheBarWaitsBeforeItRefillsByItself() {
        assertTrue(!CeModel.refillPaused(1_000L, CeModel.NEVER_PAID, 100), "nothing was paid yet");
        assertTrue(CeModel.refillPaused(1_000L, 1_000L, 100));
        assertTrue(CeModel.refillPaused(1_099L, 1_000L, 100));
        assertTrue(!CeModel.refillPaused(1_100L, 1_000L, 100), "the pause is over");
        assertTrue(!CeModel.refillPaused(900L, 1_000L, 100), "a clock that was set back holds nothing");
        assertTrue(!CeModel.refillPaused(1_000L, 1_000L, 0), "no pause set");
    }

    @Test
    void payingTakesThePriceAndNeverGoesBelowNothing() {
        assertEquals(55.0F, CeModel.afterPaying(100.0F, 45.0F), 0.0001F);
        assertEquals(0.0F, CeModel.afterPaying(10.0F, 45.0F), 0.0F);
        assertEquals(10.0F, CeModel.afterPaying(10.0F, -5.0F), 0.0F);
        assertEquals(10.0F, CeModel.afterPaying(10.0F, Float.NaN), 0.0F);
    }

    @Test
    void aPoolThatRunsDownLosesTheSameForEverybodyAndLastsAsLongAsItHolds() {
        CeTuning tuning = DEFAULTS;
        float aSecond = CeModel.priceOf(CeCost.flat(10.0F), tuning);
        float full = tuning.capacity();
        assertEquals(full - aSecond, CeModel.afterRunningDown(full, aSecond, 20), 0.001F, "a second takes a tenth of the full pool");
        assertEquals(full * 0.1F - aSecond / 20.0F, CeModel.afterRunningDown(full * 0.1F, aSecond, 1), 0.001F,
            "a tenth of a pool loses in a tick what a full one loses");
        assertEquals(0.0F, CeModel.afterRunningDown(aSecond / 40.0F, aSecond, 1), 0.0F, "never below nothing");
        assertEquals(full, CeModel.afterRunningDown(full, aSecond, -3), 0.0F);
        assertEquals(200, CeModel.ticksUntilEmpty(full, aSecond), "a full pool is ten seconds");
        assertEquals(20, CeModel.ticksUntilEmpty(full * 0.1F, aSecond), "a tenth of it is one second: several times shorter");
        assertEquals(0, CeModel.ticksUntilEmpty(0.0F, aSecond));
        assertEquals(Integer.MAX_VALUE, CeModel.ticksUntilEmpty(full, 0.0F), "a pool that does not run down never ends");
    }

    @Test
    void theGainFollowsTheNumbersOfTheSettings() {
        CeTuning generous = new CeTuning(7, 20, 0.70F, 2.0F, 0.25F, 0.1F, 0.015F, 100.0F, 0.3F, 0.02F, 6.0F, 1.0F);
        assertEquals(12.0F, CeModel.gainOnHitDealt(6.0F, 20.0F, 1.0F, generous), CLOSE, "two for each point he deals");
        assertEquals(1.5F, CeModel.gainOnHitTaken(6.0F, 20.0F, 1.0F, generous), CLOSE, "a quarter for each point he takes");
    }

    @Test
    void bloodPaysOnlyWhatTheBarDoesNotHold() {
        assertEquals(10.0F + 4.0F * 7.5F, CeModel.withBlood(10.0F, 4.0F, 7.5F), CLOSE);
        assertEquals(10.0F, CeModel.withBlood(10.0F, -1.0F, 7.5F), CLOSE, "the last health is not for sale");
        assertEquals(2.0F, CeModel.bloodFor(25.0F, 10.0F, 7.5F), CLOSE);
        assertEquals(0.0F, CeModel.bloodFor(25.0F, 30.0F, 7.5F), 0.0F, "a full bar takes no blood");
        assertEquals(0.0F, CeModel.bloodFor(25.0F, 10.0F, 0.0F), 0.0F);
    }

    @Test
    void anotherShareGivesAnotherReserve() {
        assertEquals(CeModel.shareOf(0.7F, DEFAULTS), CeModel.reserveOf(true, false, 0.7F, DEFAULTS), CLOSE);
        assertEquals(0.0F, CeModel.reserveOf(false, false, 0.7F, DEFAULTS), 0.0F, "a Human without a relic has none");
    }
}
