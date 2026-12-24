package com.sorcery.epicfightsorcery.ce;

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
            1.5F,   // CE per second out of combat, below the reserve: the fast part
            100.0F, // capacity
            30.0F,  // reserve
            0.02F,  // Focus leak per second
            1.0F,   // Focus charge per second in combat
            0.5F,   // Focus charge per second out of combat
            20.0F,  // CE cost of a full Focus
            6.0F);  // damage a fist hit with a full Focus adds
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
    void theReserveIsEnoughForOneFullCharge() {
        // The design doc: "a small permanent CE reserve: enough for one charged hit".
        assertTrue(CeModel.reserveOf(true, true, DEFAULTS) >= DEFAULTS.ceCostOfFullFocus());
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
    // from there to the capacity (the author's decision of Dec 20)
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
        CeTuning swapped = new CeTuning(7, 20, 0.70F, 1.0F, 0.5F, 2.0F, 0.0F, 100.0F, 30.0F, 0.02F, 0.5F, 0.25F, 20.0F, 6.0F);
        assertEquals(7.0F, CeModel.regen(5.0F, 30.0F, false, 20, swapped), CLOSE);
    }

    // =====================================================================
    // Charging the Focus (design doc section 4)
    // =====================================================================

    @Test
    void oneTickOfChargingInCombatMovesCursedEnergyIntoTheFocus() {
        // A whole Focus per second is 0.05 per tick; a full Focus costs 20 CE, so 1 CE.
        CeModel.Charge charge = CeModel.chargeTick(0.0F, 50.0F, true, DEFAULTS);
        assertEquals(0.05F, charge.focus(), CLOSE);
        assertEquals(49.0F, charge.cursedEnergy(), CLOSE);
    }

    @Test
    void chargingIsFasterInCombatThanOutOfCombat() {
        float inCombat = CeModel.chargeTick(0.0F, 50.0F, true, DEFAULTS).focus();
        float outOfCombat = CeModel.chargeTick(0.0F, 50.0F, false, DEFAULTS).focus();
        assertEquals(0.025F, outOfCombat, CLOSE);
        assertTrue(inCombat > outOfCombat);
    }

    @Test
    void aFullChargeTakesOneSecondInCombatAndCostsTheFullPrice() {
        float focus = 0.0F;
        float cursedEnergy = 50.0F;
        int ticks = 0;
        while (focus < 1.0F && ticks < 1000) {
            CeModel.Charge charge = CeModel.chargeTick(focus, cursedEnergy, true, DEFAULTS);
            focus = charge.focus();
            cursedEnergy = charge.cursedEnergy();
            ticks++;
        }
        assertEquals(1.0F, focus, 0.0F);
        // It was two seconds until the author found the charge slow in play.
        assertTrue(ticks >= 20 && ticks <= 21, "took " + ticks + " ticks");
        assertEquals(30.0F, cursedEnergy, 0.001F);
    }

    @Test
    void aFullFocusTakesNoMoreCursedEnergy() {
        CeModel.Charge charge = CeModel.chargeTick(1.0F, 50.0F, true, DEFAULTS);
        assertEquals(1.0F, charge.focus(), 0.0F);
        assertEquals(50.0F, charge.cursedEnergy(), 0.0F);
    }

    @Test
    void theLastTickOfAChargeTakesOnlyWhatStillFits() {
        // 0.99 full: only 0.01 of the Focus is missing, which costs 0.2 CE and not 1.
        CeModel.Charge charge = CeModel.chargeTick(0.99F, 50.0F, true, DEFAULTS);
        assertEquals(1.0F, charge.focus(), 0.0F);
        assertEquals(49.8F, charge.cursedEnergy(), CLOSE);
    }

    @Test
    void chargingStopsWhenTheCursedEnergyRunsOut() {
        // 0.2 CE pays for 0.01 of the Focus. The pool ends at exactly zero, never below.
        CeModel.Charge last = CeModel.chargeTick(0.3F, 0.2F, true, DEFAULTS);
        assertEquals(0.31F, last.focus(), CLOSE);
        assertEquals(0.0F, last.cursedEnergy(), 0.0F);

        CeModel.Charge empty = CeModel.chargeTick(0.31F, 0.0F, true, DEFAULTS);
        assertEquals(0.31F, empty.focus(), 0.0F);
        assertEquals(0.0F, empty.cursedEnergy(), 0.0F);
    }

    @Test
    void theReservePaysForOneFullFocusAndHalfOfTheNext() {
        float focus = 0.0F;
        float cursedEnergy = CeModel.reserveOf(true, false, DEFAULTS);
        for (int tick = 0; tick < 200; tick++) {
            CeModel.Charge charge = CeModel.chargeTick(focus, cursedEnergy, false, DEFAULTS);
            focus = charge.focus();
            cursedEnergy = charge.cursedEnergy();
        }
        // 30 in the pool, 20 for a full Focus: 10 are left, half of the next charge.
        assertEquals(1.0F, focus, 0.001F);
        assertEquals(10.0F, cursedEnergy, 0.001F);
    }

    @Test
    void fillingAtOnceCostsWhatTheKeyWouldTake() {
        CeModel.Charge full = CeModel.fillTo(0.0F, 50.0F, 1.0F, DEFAULTS);
        assertEquals(1.0F, full.focus(), 0.0F);
        assertEquals(30.0F, full.cursedEnergy(), CLOSE);

        CeModel.Charge half = CeModel.fillTo(0.2F, 50.0F, 0.5F, DEFAULTS);
        assertEquals(0.5F, half.focus(), 0.0F);
        assertEquals(44.0F, half.cursedEnergy(), CLOSE);
    }

    @Test
    void fillingWithTooLittleInThePoolPaysForWhatItCan() {
        // 5 of the 20 a whole Focus costs: a quarter, and an empty pool.
        CeModel.Charge quarter = CeModel.fillTo(0.0F, 5.0F, 1.0F, DEFAULTS);
        assertEquals(0.25F, quarter.focus(), CLOSE);
        assertEquals(0.0F, quarter.cursedEnergy(), 0.0F);
    }

    @Test
    void aFocusThatIsHigherAlreadyStaysAndPaysNothing() {
        for (float focus : new float[] {0.5F, 0.8F, 1.0F}) {
            CeModel.Charge same = CeModel.fillTo(focus, 50.0F, 0.5F, DEFAULTS);
            assertEquals(focus, same.focus(), 0.0F);
            assertEquals(50.0F, same.cursedEnergy(), 0.0F);
        }
        // Never above full, whatever is asked for.
        assertEquals(1.0F, CeModel.fillTo(0.9F, 50.0F, 7.0F, DEFAULTS).focus(), 0.0F);
    }

    /** What is in the Focus was paid for, so the two together never grow: a parry is no source of cursed energy. */
    @Test
    void fillingNeverMakesCursedEnergy() {
        for (int focus = 0; focus <= 10; focus++) {
            for (int pool = 0; pool <= 30; pool += 3) {
                for (float level : new float[] {0.5F, 1.0F}) {
                    CeModel.Charge after = CeModel.fillTo(focus / 10.0F, pool, level, DEFAULTS);
                    float price = DEFAULTS.ceCostOfFullFocus();
                    assertEquals(pool + focus / 10.0F * price, after.cursedEnergy() + after.focus() * price, 0.001F,
                        "Focus " + focus + "0%, pool " + pool + ", filled to " + level);
                }
            }
        }
    }

    @Test
    void aCostOfZeroMakesChargingFree() {
        CeTuning free = new CeTuning(7, 20, 0.70F, 1.0F, 0.5F, 0.1F, 1.5F, 100.0F, 30.0F, 0.02F, 0.5F, 0.25F, 0.0F, 6.0F);
        CeModel.Charge charge = CeModel.chargeTick(0.0F, 0.0F, true, free);
        assertEquals(0.025F, charge.focus(), CLOSE);
        assertEquals(0.0F, charge.cursedEnergy(), 0.0F);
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
    // What charging looks like: the rule behind the charging aura
    // (added after the author's play-test of milestone M2)
    // =====================================================================

    @Test
    void aFocusThatGrowsLooksLikeCharging() {
        assertEquals(CeModel.ChargeLook.CHARGING, CeModel.chargeLook(0.2F, 0.25F));
    }

    @Test
    void theTickThatFillsTheFocusLooksDifferentFromHoldingAFullOne() {
        assertEquals(CeModel.ChargeLook.JUST_FULL, CeModel.chargeLook(0.95F, 1.0F));
        assertEquals(CeModel.ChargeLook.FULL, CeModel.chargeLook(1.0F, 1.0F));
    }

    @Test
    void aFocusThatCannotGrowShowsNothing() {
        // The key is held but the pool is empty: nothing is charging, so nothing is shown.
        assertEquals(CeModel.ChargeLook.NONE, CeModel.chargeLook(0.3F, 0.3F));
        assertEquals(CeModel.ChargeLook.NONE, CeModel.chargeLook(0.0F, 0.0F));
        assertEquals(CeModel.ChargeLook.NONE, CeModel.chargeLook(Float.NaN, Float.NaN));
    }

    @Test
    void chargingThroughAWholeFocusShowsEachLookInOrder() {
        float focus = 0.0F;
        float cursedEnergy = 50.0F;
        boolean sawCharging = false;
        int justFull = 0;
        for (int tick = 0; tick < 40; tick++) {
            CeModel.Charge charge = CeModel.chargeTick(focus, cursedEnergy, true, DEFAULTS);
            CeModel.ChargeLook look = CeModel.chargeLook(focus, charge.focus());
            if (look == CeModel.ChargeLook.CHARGING) {
                assertEquals(0, justFull, "the Focus charged again after it was full");
                sawCharging = true;
            } else if (look == CeModel.ChargeLook.JUST_FULL) {
                justFull++;
            } else {
                assertEquals(CeModel.ChargeLook.FULL, look);
                assertEquals(1, justFull, "a full Focus was held before the tick that filled it");
            }
            focus = charge.focus();
            cursedEnergy = charge.cursedEnergy();
        }
        assertTrue(sawCharging);
        assertEquals(1, justFull, "the Focus must become full exactly once");
    }

    // =====================================================================
    // The Focus leaks slowly
    // =====================================================================

    @Test
    void oneTickLeaksATinyShareOfTheFocus() {
        // 0.02 per second is 0.001 per tick.
        assertEquals(0.499F, CeModel.leakTick(0.5F, DEFAULTS), CLOSE);
    }

    @Test
    void aFullFocusNeedsAbout50SecondsToLeakAway() {
        float focus = 1.0F;
        int ticks = 0;
        while (focus > 0.0F && ticks < 100000) {
            focus = CeModel.leakTick(focus, DEFAULTS);
            ticks++;
        }
        int seconds = ticks / CeTuning.TICKS_PER_SECOND;
        assertTrue(seconds >= 49 && seconds <= 51, "took " + seconds + " seconds");
    }

    @Test
    void theFocusNeverLeaksBelowEmpty() {
        assertEquals(0.0F, CeModel.leakTick(0.0005F, DEFAULTS), 0.0F);
        assertEquals(0.0F, CeModel.leakTick(0.0F, DEFAULTS), 0.0F);
    }

    @Test
    void aLeakOfZeroKeepsTheFocusForGood() {
        CeTuning noLeak = new CeTuning(7, 20, 0.70F, 1.0F, 0.5F, 0.1F, 1.5F, 100.0F, 30.0F, 0.0F, 0.5F, 0.25F, 20.0F, 6.0F);
        assertEquals(0.5F, CeModel.leakTick(0.5F, noLeak), 0.0F);
    }

    @Test
    void oneSecondOfLeakInOneStepGivesTheSameAsTwentyTicks() {
        // The game leaks once a second and not every tick, to send fewer updates (step 2.6).
        float tickByTick = 0.5F;
        for (int tick = 0; tick < 20; tick++) {
            tickByTick = CeModel.leakTick(tickByTick, DEFAULTS);
        }
        assertEquals(0.48F, CeModel.leak(0.5F, 20, DEFAULTS), CLOSE);
        assertEquals(tickByTick, CeModel.leak(0.5F, 20, DEFAULTS), CLOSE);
        assertEquals(0.0F, CeModel.leak(0.01F, 20, DEFAULTS), 0.0F);
        assertEquals(0.5F, CeModel.leak(0.5F, 0, DEFAULTS), 0.0F);
    }

    // =====================================================================
    // A charged Focus holds its level first (the author's word of 2026-12-21)
    // =====================================================================

    /** The default hold: 20 seconds. */
    private static final int HOLD = 20 * CeTuning.TICKS_PER_SECOND;

    @Test
    void forTwentySecondsAfterChargingTheFocusKeepsItsLevel() {
        // Charged 1 second ago, then 10 and 20 seconds ago: nothing is lost yet.
        assertEquals(1.0F, CeModel.leakAfterHold(1.0F, 20, 20, HOLD, DEFAULTS), 0.0F);
        assertEquals(1.0F, CeModel.leakAfterHold(1.0F, 200, 20, HOLD, DEFAULTS), 0.0F);
        assertEquals(1.0F, CeModel.leakAfterHold(1.0F, HOLD, 20, HOLD, DEFAULTS), 0.0F);
    }

    @Test
    void afterTheHoldTheFocusLeaksAsBefore() {
        // 21 seconds after charging: the first second of leak, 2% of a full Focus.
        assertEquals(0.98F, CeModel.leakAfterHold(1.0F, HOLD + 20, 20, HOLD, DEFAULTS), CLOSE);
        // Much later the hold changes nothing any more.
        assertEquals(CeModel.leak(0.5F, 20, DEFAULTS), CeModel.leakAfterHold(0.5F, 5000, 20, HOLD, DEFAULTS), 0.0F);
    }

    @Test
    void aStepThatCrossesTheEndOfTheHoldLeaksOnlyForItsLaterPart() {
        // The step covers one second, and the hold ended half a second ago: 10 ticks of leak.
        assertEquals(CeModel.leak(1.0F, 10, DEFAULTS), CeModel.leakAfterHold(1.0F, HOLD + 10, 20, HOLD, DEFAULTS), 0.0F);
    }

    @Test
    void aHoldOfZeroIsTheOldRuleTheLeakStartsAtOnce() {
        assertEquals(CeModel.leak(1.0F, 20, DEFAULTS), CeModel.leakAfterHold(1.0F, 20, 20, 0, DEFAULTS), 0.0F);
        // A negative hold from a broken config counts as none.
        assertEquals(CeModel.leak(1.0F, 20, DEFAULTS), CeModel.leakAfterHold(1.0F, 20, 20, -5, DEFAULTS), 0.0F);
    }

    // =====================================================================
    // The charged hit: the whole Focus on one hit (step 2.6)
    // =====================================================================

    @Test
    void aHitWithAFullFocusAddsTheFullChargedDamage() {
        // The base number of a charged hit, before the weapon's share: +6. Since Dec 22 a fist
        // adds none of it to the punch (CeModel.chargedHit); a weapon still does.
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

    /** The default config: 60% of the effect, 2 extra durability, half the price again, and half more if unbreakable. */
    private static final WeaponTuning WEAPON_DEFAULTS = new WeaponTuning(0.6F, 2, 0.5F, 0.5F);

    private static CeModel.ChargedHit hit(float focus, float cursedEnergy, CeModel.Carrier carrier) {
        return CeModel.chargedHit(focus, cursedEnergy, 1.0F, carrier, DEFAULTS, WEAPON_DEFAULTS);
    }

    @Test
    void aChargedFistHitAddsNothingToThePunchAndPaysNothingMore() {
        // Since 2026-12-22 the energy of a fist arrives as the second impact of Divergent Fist
        // (DivergentFistRulesTest); the punch itself stays a plain punch. It was +6 before.
        CeModel.ChargedHit fist = hit(1.0F, 50.0F, CeModel.Carrier.FIST);
        assertEquals(0.0F, fist.extraDamage(), 0.0F);
        assertEquals(50.0F, fist.cursedEnergy(), 0.0F);
        assertEquals(0, fist.extraDurabilityLoss());
    }

    @Test
    void aChargedWeaponHitIsWeakerCostsMoreAndWearsTheWeapon() {
        CeModel.ChargedHit sword = hit(1.0F, 50.0F, CeModel.Carrier.WEAPON);
        // 60% of focus.chargedHitDamage, 6: the same +3.6 as before the fist's charge moved away.
        assertEquals(3.6F, sword.extraDamage(), CLOSE);
        // The full Focus cost 20 when it was charged; the weapon takes half of that again.
        assertEquals(40.0F, sword.cursedEnergy(), CLOSE);
        assertEquals(2, sword.extraDurabilityLoss());
    }

    @Test
    void anUnbreakableWeaponPaysInCursedEnergyInsteadOfDurability() {
        CeModel.ChargedHit unbreakable = hit(1.0F, 50.0F, CeModel.Carrier.UNBREAKABLE_WEAPON);
        assertEquals(3.6F, unbreakable.extraDamage(), CLOSE);
        // Half the price again as for any weapon, and half more for not wearing: 20 on top.
        assertEquals(30.0F, unbreakable.cursedEnergy(), CLOSE);
        assertEquals(0, unbreakable.extraDurabilityLoss());
    }

    @Test
    void aWeaponNeverCostsLessCursedEnergyThanAFistWhateverTheFocusHolds() {
        for (float focus = 0.0F; focus <= 1.0F; focus += 0.125F) {
            CeModel.ChargedHit fist = hit(focus, 100.0F, CeModel.Carrier.FIST);
            CeModel.ChargedHit sword = hit(focus, 100.0F, CeModel.Carrier.WEAPON);
            CeModel.ChargedHit unbreakable = hit(focus, 100.0F, CeModel.Carrier.UNBREAKABLE_WEAPON);
            // The damage is no longer compared: the fist's energy is the second impact, not a bonus on the punch.
            assertEquals(0.0F, fist.extraDamage(), 0.0F, "a fist got damage from the Focus at " + focus);
            assertTrue(sword.cursedEnergy() <= fist.cursedEnergy(), "a sword was cheaper than a fist at Focus " + focus);
            assertTrue(unbreakable.cursedEnergy() <= sword.cursedEnergy(), "an unbreakable weapon was cheaper at Focus " + focus);
        }
    }

    @Test
    void halfAFocusOnAWeaponCostsAndGivesHalf() {
        CeModel.ChargedHit sword = hit(0.5F, 50.0F, CeModel.Carrier.WEAPON);
        assertEquals(1.8F, sword.extraDamage(), CLOSE);
        assertEquals(45.0F, sword.cursedEnergy(), CLOSE);
        assertEquals(2, sword.extraDurabilityLoss());
    }

    @Test
    void anEmptyPoolDoesNotDodgeTheWeaponPrice() {
        // The Focus cost 20, the weapon owes 10 more and the pool has nothing: two thirds of
        // the whole price were paid, so two thirds of the weapon's +3.6 are left.
        CeModel.ChargedHit sword = hit(1.0F, 0.0F, CeModel.Carrier.WEAPON);
        assertEquals(2.4F, sword.extraDamage(), CLOSE);
        assertEquals(0.0F, sword.cursedEnergy(), 0.0F);

        // Owes 10, has 4: 24 of 30 paid.
        CeModel.ChargedHit partly = hit(1.0F, 4.0F, CeModel.Carrier.WEAPON);
        assertEquals(3.6F * 24.0F / 30.0F, partly.extraDamage(), CLOSE);
        assertEquals(0.0F, partly.cursedEnergy(), 0.0F);

        // An unbreakable weapon owes 20: half of the price was paid.
        CeModel.ChargedHit unbreakable = hit(1.0F, 0.0F, CeModel.Carrier.UNBREAKABLE_WEAPON);
        assertEquals(1.8F, unbreakable.extraDamage(), CLOSE);
    }

    @Test
    void anEmptyFocusOnAWeaponIsAnOrdinaryHitThatCostsNothing() {
        CeModel.ChargedHit sword = hit(0.0F, 50.0F, CeModel.Carrier.WEAPON);
        assertEquals(0.0F, sword.extraDamage(), 0.0F);
        assertEquals(50.0F, sword.cursedEnergy(), 0.0F);
        assertEquals(0, sword.extraDurabilityLoss());
    }

    @Test
    void armorWeakensAWeaponHitTheSameWayAsAFistHit() {
        float diamond = CeModel.armorStrength(20, DEFAULTS);
        CeModel.ChargedHit sword = CeModel.chargedHit(1.0F, 50.0F, diamond, CeModel.Carrier.WEAPON, DEFAULTS, WEAPON_DEFAULTS);
        // 30% of the charge is left by the armor, and 60% of that by the weapon.
        assertEquals(1.08F, sword.extraDamage(), CLOSE);
    }

    @Test
    void whenChargingIsFreeAWeaponOwesNoCursedEnergy() {
        CeTuning free = new CeTuning(7, 20, 0.70F, 1.0F, 0.5F, 0.1F, 1.5F, 100.0F, 30.0F, 0.02F, 0.5F, 0.25F, 0.0F, 6.0F);
        CeModel.ChargedHit sword = CeModel.chargedHit(1.0F, 0.0F, 1.0F, CeModel.Carrier.WEAPON, free, WEAPON_DEFAULTS);
        assertEquals(3.6F, sword.extraDamage(), CLOSE);
        assertEquals(0.0F, sword.cursedEnergy(), 0.0F);
    }

    @Test
    void brokenWeaponNumbersNeverMakeAHitWeakerThanOrdinaryOrThePoolNegative() {
        WeaponTuning broken = new WeaponTuning(-3.0F, -5, -1.0F, Float.NaN);
        CeModel.ChargedHit sword = CeModel.chargedHit(1.0F, 50.0F, 1.0F, CeModel.Carrier.UNBREAKABLE_WEAPON, DEFAULTS, broken);
        assertEquals(0.0F, sword.extraDamage(), 0.0F);
        assertEquals(50.0F, sword.cursedEnergy(), 0.0F);
        assertEquals(0, sword.extraDurabilityLoss());

        CeModel.ChargedHit nanPool = hit(1.0F, Float.NaN, CeModel.Carrier.WEAPON);
        assertEquals(0.0F, nanPool.cursedEnergy(), 0.0F);
        assertTrue(nanPool.extraDamage() >= 0.0F);
    }
}
