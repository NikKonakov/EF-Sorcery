package com.sorcery.epicfightsorcery.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.sorcery.epicfightsorcery.combat.flash.FirstFlash;
import com.sorcery.epicfightsorcery.combat.special.PutAside;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.Test;

/**
 * Checks the config against section 12 of the game design doc: every key exists, and every
 * value the doc fixes has the doc's default. Keys the doc marks "Playtest" are only checked for
 * existence, because their numbers are first guesses that step 8.1 will change.
 * <p>
 * The test reads defaults only. A server config has no loaded values until a world runs.
 */
class SorceryConfigTest {

    /** Design section 12, in its order. A null default means "Playtest": any number is fine for now. */
    private static Map<String, Object> designDocKeys() {
        Map<String, Object> keys = new LinkedHashMap<>();
        keys.put("balance.profile", BalanceProfile.BALANCED);
        // One section per profile (docs/archive/divergent-fist-v0.1.md, section 5). The numbers are
        // the plan's, approved by the author, so they are checked.
        keys.put("profile.balanced.steps.secondImpactPunchFactor", 1.0);
        keys.put("profile.balanced.steps.timedHitEnergyFactor", 1.75);
        keys.put("profile.balanced.economy.extraFocusCells", 0);
        keys.put("profile.balanced.economy.focusGainFactor", 1.0);
        keys.put("profile.balanced.ceGainOnHitDealt", 0.75);
        keys.put("profile.balanced.ceGainOnHitTaken", 0.35);
        keys.put("profile.canon.steps.secondImpactPunchFactor", 1.25);
        keys.put("profile.canon.steps.timedHitEnergyFactor", 2.0);
        keys.put("profile.canon.economy.extraFocusCells", 2);
        keys.put("profile.canon.economy.focusGainFactor", 1.65);
        keys.put("profile.canon.ceGainOnHitDealt", 1.3);
        keys.put("profile.canon.ceGainOnHitTaken", 0.65);
        // docs/topics/pages/balance.md, section 6.
        inEachProfile(keys, "economy.ceCapacity", 100.0, 140.0);
        inEachProfile(keys, "economy.ceRegenFactor", 1.0, 2.0);
        inEachProfile(keys, "economy.skillPriceFactor", 1.0, 0.55);
        inEachProfile(keys, "economy.zoneEntryCeShare", 0.25, 0.5);
        inEachProfile(keys, "economy.extraStamina", 0.0, 5.0);
        inEachProfile(keys, "economy.specialStaminaFactor", 1.0, 0.6);
        inEachProfile(keys, "combat.guardBreakCeLossShare", 0.0, 0.0);
        inEachProfile(keys, "steps.punchLag", 0.64, 1.0);
        inEachProfile(keys, "steps.punchEcho", 0.72, 1.08);
        inEachProfile(keys, "steps.punchRhythm", 0.8, 1.16);
        inEachProfile(keys, "steps.punchMastery", 0.91, 1.25);
        inEachProfile(keys, "steps.punchBlackFlash", 1.0, 1.35);
        inEachProfile(keys, "blackFlash.firstFlashTriesFactor", 1.0, 0.3);
        inEachProfile(keys, "blackFlash.gaugePiecesToFull", 14.0, 7.0);
        inEachProfile(keys, "blackFlash.gaugeLossFactor", 1.1, 0.45);
        inEachProfile(keys, "blackFlash.strikeExtraHits", 4.0, 6.5);
        inEachProfile(keys, "blackFlash.zoneDamageFactor", 1.2, 1.35);
        inEachProfile(keys, "blackFlash.zoneDurationFactor", 1.0, 1.35);
        inEachProfile(keys, "blackFlash.zoneNextFlashSeconds", 3.0, 1.4);
        inEachProfile(keys, "blackFlash.zoneMaxFlashes", 3, 6);
        inEachProfile(keys, "combat.damageTakenFactor", 1.0, 0.8);
        inEachProfile(keys, "combat.blockCostFactor", 1.0, 0.65);
        inEachProfile(keys, "combat.timingWindowFactor", 1.0, 1.2);
        inEachProfile(keys, "combat.cooldownFactor", 1.0, 0.6);
        // All damage, in every profile. DamageKeyTest pins the start values.
        for (BalanceProfile profile : BalanceProfile.values()) {
            for (DamageKey key : DamageKey.all()) {
                keys.put("profile." + profile.id() + "." + key.path(), profile.damage(key));
            }
        }
        keys.put("armor.freePoints", 7);
        keys.put("armor.fullPenaltyPoints", 20);
        keys.put("armor.maxPenalty", 0.70);
        // ce.gainOnHitDealt and ce.gainOnHitTaken moved into the profiles above.
        keys.put("ce.regenOutOfCombat", null);
        // Added after the author's review of milestone M2: the fast part of regeneration.
        keys.put("ce.regenToReserveShare", 0.015);
        // Added by step 2.1 (CE maths). Not in the design doc's section 12 yet; first guesses.
        keys.put("ce.reserveShare", 0.3);
        keys.put("focus.leakCellsPerSecond", 0.08);
        // The author's word: a charged Focus keeps its level for 20 seconds before it leaks.
        keys.put("focus.holdSeconds", 20.0);
        // Added by step 2.1 as well.
        // Added after the author's play-test of milestone M2: the stance on entering battle mode.
        keys.put("focus.battleModeCells", 1.0);
        keys.put("focus.battleModeWindupSeconds", null);
        keys.put("focus.battleModeSlow", null);
        // The author's idea: good fighting fills the Focus. The numbers are first guesses.
        keys.put("focus.gain.blowCells", 0.24);
        keys.put("focus.gain.parryCells", 0.6);
        keys.put("focus.gain.dodgeCells", 0.48);
        keys.put("focus.gain.blockCells", 0.16);
        keys.put("focus.gain.weaponShare", null);
        keys.put("focus.gain.mixSeconds", null);
        keys.put("focus.gain.mixed", null);
        keys.put("focus.gain.defenceOnly", null);
        keys.put("focus.gain.spawnerMobs", true);
        // The key puts energy into the next move. The three seconds are a first guess.
        keys.put("energyKey.pressLastsSeconds", null);
        keys.put("energyKey.toggle", false);
        // The skills of cursed energy. First values, to be balanced later.
        keys.put("tree.pointsLag", 1);
        keys.put("tree.pointsEcho", 3);
        keys.put("tree.pointsRhythm", 5);
        keys.put("tree.pointsMastery", 8);
        keys.put("tree.pointsBlackFlash", 10);
        keys.put("tree.pointsBelow", 2);
        keys.put("tree.levelsPerPoint", 3);
        keys.put("tree.levelsPerVariation", 2);
        keys.put("ancientVows.vowSwitchLevels", 5);
        keys.put("ancientVows.vowDeedsOn", true);
        keys.put("ancientVows.stillCore.stillCoreOn", true);
        keys.put("ancientVows.stillCore.stillCoreReserve", 0.7);
        keys.put("ancientVows.stillCore.stillCoreGain", 0.5);
        keys.put("ancientVows.ashAndBlood.ashAndBloodOn", true);
        keys.put("ancientVows.ashAndBlood.ashEnergyPerHeart", 15.0);
        keys.put("ancientVows.ashAndBlood.ashPower", 1.3);
        keys.put("ancientVows.ashAndBlood.ashSeconds", 3.0);
        keys.put("ancientVows.weightlessness.weightlessnessOn", true);
        keys.put("ancientVows.weightlessness.weightlessPushes", 2);
        keys.put("ancientVows.weightlessness.weightlessAirDamage", 1.35);
        keys.put("ancientVows.weightlessness.weightlessPushedFarther", 1.8);
        keys.put("ancientVows.weightlessness.weightlessGuardCost", 1.5);
        keys.put("ancientVows.blindSight.blindSightOn", true);
        keys.put("ancientVows.blindSight.blindSightHears", 16.0);
        keys.put("ancientVows.blindSight.blindSightWindow", 1.35);
        keys.put("ancientVows.blindSight.blindSightCounterDamage", 1.4);
        keys.put("ancientVows.blindSight.blindSightSees", 20.0);
        keys.put("ancientVows.overtime.overtimeOn", true);
        keys.put("ancientVows.overtime.overtimeSealedSeconds", 15.0);
        keys.put("ancientVows.overtime.overtimeSealedPower", 0.7);
        keys.put("ancientVows.overtime.overtimeLateSeconds", 45.0);
        keys.put("ancientVows.overtime.overtimePower", 1.3);
        keys.put("ancientVows.overtime.overtimeCrowd", 3);
        keys.put("ancientVows.overtime.overtimeCrowdPrice", 1.25);
        keys.put("ancientVows.crushingTide.crushingTideOn", true);
        keys.put("ancientVows.crushingTide.tideDodgeShare", 0.75);
        keys.put("ancientVows.crushingTide.tideMissLongerSeconds", 0.3);
        keys.put("energySkills.refillPauseSeconds", 5.0);
        // The skill key is heard as its energy is lit and as it goes out: not after a short press, twice a second at most.
        keys.put("energySkills.keySoundAfterSeconds", 0.35);
        keys.put("energySkills.keySoundPauseSeconds", 0.5);
        keys.put("energySkills.startedGoOn", true);
        keys.put("energySkills.outburst.outburstOn", true);
        keys.put("energySkills.outburst.outburstPricePoints", 25.0);
        keys.put("energySkills.outburst.outburstPriceShare", 0.2);
        keys.put("energySkills.outburst.outburstReach", 4.0);
        keys.put("energySkills.outburst.outburstDegrees", 360.0);
        keys.put("energySkills.outburst.outburstPushBlocks", 3.5);
        keys.put("energySkills.outburst.outburstRestSeconds", 10.0);
        keys.put("energySkills.thorns.thornsOn", true);
        keys.put("energySkills.thorns.thornsNeedsKey", true);
        keys.put("energySkills.thorns.thornsPricePoints", 2.0);
        keys.put("energySkills.thorns.thornsShare", 0.25);
        keys.put("energySkills.thorns.thornsParryFactor", 2.5);
        keys.put("energySkills.thorns.thornsMost", 6.0);
        keys.put("energySkills.thorns.thornsParryKills", true);
        keys.put("energySkills.thorns.thornsFlinchSeconds", 0.15);
        keys.put("energySkills.storedPulse.storedPulseOn", true);
        keys.put("energySkills.storedPulse.storedPulsePricePoints", 5.0);
        keys.put("energySkills.storedPulse.storedPulseShare", 0.5);
        keys.put("energySkills.storedPulse.storedPulseMost", 8.0);
        keys.put("energySkills.storedPulse.storedPulseReach", 3.0);
        keys.put("energySkills.storedPulse.storedPulseDegrees", 90.0);
        keys.put("energySkills.storedPulse.storedPulseStunSeconds", 0.6);
        keys.put("energySkills.shockSlow.shockSlowOn", true);
        keys.put("energySkills.shockSlow.shockSlowPricePoints", 3.0);
        keys.put("energySkills.shockSlow.shockSlowShare", 0.35);
        keys.put("energySkills.shockSlow.shockSlowSeconds", 3.0);
        keys.put("energySkills.breakFree.breakFreeOn", true);
        keys.put("energySkills.breakFree.breakFreePricePoints", 20.0);
        keys.put("energySkills.breakFree.breakFreePriceShare", 0.1);
        keys.put("energySkills.breakFree.breakFreeRestSeconds", 30.0);
        keys.put("energySkills.breakFree.breakFreeMinStunSeconds", 0.4);
        keys.put("energySkills.breakFree.breakFreeSteadySeconds", 1.0);
        keys.put("energySkills.breakFree.breakFreeInTheAir", true);
        keys.put("energySkills.quickLegs.quickLegsOn", true);
        keys.put("energySkills.quickLegs.quickLegsPricePoints", 15.0);
        keys.put("energySkills.quickLegs.quickLegsBlocks", 1.6);
        keys.put("energySkills.quickLegs.quickLegsSpeed", 1.4);
        keys.put("energySkills.quickLegs.quickLegsDodges", true);
        keys.put("energySkills.quickLegs.quickLegsDodgePricePoints", 10.0);
        keys.put("energySkills.quickLegs.quickLegsDodgeSpeed", null);
        keys.put("energySkills.quickLegs.cursedRunOn", true);
        keys.put("energySkills.quickLegs.cursedRunWaitSeconds", 0.25);
        keys.put("energySkills.quickLegs.cursedRunSpeed", null);
        keys.put("energySkills.quickLegs.cursedRunSpeedBraced", null);
        keys.put("energySkills.quickLegs.cursedRunBlocks", null);
        keys.put("energySkills.quickLegs.cursedRunRestSeconds", null);
        keys.put("energySkills.quickLegs.cursedRunCalmSeconds", null);
        keys.put("energySkills.redirect.redirectOn", true);
        keys.put("energySkills.redirect.redirectPricePoints", 25.0);
        keys.put("energySkills.redirect.redirectReach", 2.0);
        keys.put("energySkills.redirect.redirectSeconds", 4.0);
        keys.put("energySkills.redirect.redirectStunSeconds", 0.6);
        keys.put("energySkills.ricochet.ricochetOn", true);
        keys.put("energySkills.ricochet.ricochetPricePoints", 10.0);
        keys.put("energySkills.ricochet.ricochetReach", 16.0);
        keys.put("energySkills.ricochet.ricochetShooterReach", 48.0);
        keys.put("energySkills.arrowCatch.arrowCatchOn", true);
        keys.put("energySkills.arrowCatch.arrowCatchSeconds", 5.0);
        keys.put("energySkills.arrowCatch.arrowCatchDamage", 2.5);
        keys.put("energySkills.arrowCatch.arrowCatchStunSeconds", 0.5);
        keys.put("energySkills.scatter.scatterOn", true);
        keys.put("energySkills.scatter.scatterDegrees", 12.0);
        keys.put("energySkills.scatter.scatterDamage", 0.5);
        keys.put("energySkills.pierce.pierceOn", true);
        keys.put("energySkills.pierce.piercePricePoints", 1.0);
        keys.put("energySkills.pierce.pierceShare", 0.2);
        keys.put("energySkills.pierce.pierceMost", 4.0);
        keys.put("energySkills.pierce.pierceReach", 2.0);
        keys.put("energySkills.pierce.pierceTargets", 3);
        keys.put("energySkills.pierce.pierceFlinchSeconds", 0.25);
        keys.put("energySkills.crushingTouch.crushingTouchOn", true);
        keys.put("energySkills.crushingTouch.crushingTouchPricePoints", 12.0);
        keys.put("energySkills.crushingTouch.crushingTouchGuardTimes", 3.0);
        keys.put("energySkills.crushingTouch.crushingTouchArmorIgnored", 0.5);
        keys.put("energySkills.phantomReach.phantomReachOn", true);
        keys.put("energySkills.phantomReach.phantomReachPricePoints", 6.0);
        keys.put("energySkills.phantomReach.phantomReachBlocks", 2.5);
        keys.put("energySkills.implosion.implosionOn", true);
        keys.put("energySkills.implosion.implosionPricePoints", 25.0);
        keys.put("energySkills.implosion.implosionPriceShare", 0.2);
        keys.put("energySkills.implosion.implosionHeapBlocks", 1.5);
        keys.put("energySkills.implosion.implosionStunSeconds", 1.2);
        keys.put("energySkills.instantPulse.instantPulseOn", true);
        keys.put("energySkills.instantPulse.instantPulsePricePoints", 25.0);
        keys.put("energySkills.instantPulse.instantPulsePriceShare", 0.2);
        keys.put("energySkills.instantPulse.instantPulseReach", 3.0);
        keys.put("energySkills.instantPulse.instantPulseRestSeconds", 14.0);
        keys.put("energySkills.blastEscape.blastEscapeOn", true);
        keys.put("energySkills.blastEscape.blastEscapePricePoints", 20.0);
        keys.put("energySkills.blastEscape.blastEscapePriceShare", 0.1);
        keys.put("energySkills.blastEscape.blastEscapeReach", 2.5);
        keys.put("energySkills.blastEscape.blastEscapePushBlocks", 2.5);
        keys.put("energySkills.blastEscape.blastEscapeRestSeconds", 40.0);
        keys.put("energySkills.phantomSlip.phantomSlipOn", true);
        keys.put("energySkills.phantomSlip.phantomSlipPricePoints", 20.0);
        keys.put("energySkills.phantomSlip.phantomSlipPriceShare", 0.1);
        keys.put("energySkills.phantomSlip.phantomSlipSeconds", 0.8);
        keys.put("energySkills.rubble.rubbleOn", true);
        keys.put("energySkills.rubble.rubblePricePoints", 30.0);
        keys.put("energySkills.rubble.rubbleChunkPricePoints", 30.0);
        keys.put("energySkills.rubble.rubbleChunkPriceShare", 0.15);
        keys.put("energySkills.rubble.rubbleChunkArmorSeconds", 1.4);
        keys.put("energySkills.rubble.rubbleSpeed", 16.0);
        keys.put("energySkills.rubble.rubbleWiderAtHand", 0.25);
        keys.put("energySkills.rubble.rubbleWiderFar", 0.5);
        keys.put("energySkills.rubble.rubbleWidestFrom", 8.0);
        keys.put("energySkills.rubble.rubbleStunSeconds", 2.0);
        keys.put("energySkills.rubble.rubblePushBlocks", 1.2);
        keys.put("energySkills.rubble.rubbleDropReach", 4.0);
        keys.put("energySkills.rubble.rubbleDropStunSeconds", 1.0);
        keys.put("energySkills.rebound.reboundOn", true);
        keys.put("energySkills.rebound.reboundNeedsKey", true);
        keys.put("energySkills.rebound.reboundPricePoints", 20.0);
        keys.put("energySkills.rebound.reboundBlocks", 2.5);
        keys.put("energySkills.rebound.reboundSpeed", 5.0);
        keys.put("energySkills.rebound.reboundWithinSeconds", 1.5);
        keys.put("energySkills.rebound.reboundStunSeconds", 0.8);
        keys.put("energySkills.rebound.reboundOffTheWall", true);
        keys.put("energySkills.rebound.reboundHangSeconds", 0.15);
        keys.put("energySkills.rebound.reboundAgainSeconds", 1.0);
        keys.put("energySkills.phantomWall.phantomWallOn", true);
        keys.put("energySkills.phantomWall.phantomWallPricePoints", 25.0);
        keys.put("energySkills.phantomWall.phantomWallAfterSeconds", 0.15);
        keys.put("energySkills.wallCrush.wallCrushOn", true);
        keys.put("energySkills.wallCrush.wallCrushPricePoints", 30.0);
        keys.put("energySkills.wallCrush.wallCrushStunSeconds", 2.0);
        keys.put("energySkills.wallCrush.wallCrushDamageShare", 1.0);
        keys.put("energySkills.borrowedTime.borrowedTimeOn", true);
        keys.put("energySkills.borrowedTime.borrowedTimePricePoints", 10.0);
        keys.put("energySkills.borrowedTime.borrowedTimeShots", true);
        keys.put("energySkills.borrowedTime.borrowedTimeHits", 3);
        keys.put("energySkills.borrowedTime.borrowedTimeSameEnemySeconds", 1.0);
        keys.put("energySkills.borrowedTime.borrowedTimeHealth", 4.0);
        keys.put("energySkills.borrowedTime.borrowedTimeRestSeconds", 120.0);
        keys.put("energySkills.anyBloodPays.anyBloodPaysOn", true);
        keys.put("energySkills.anyBloodPays.anyBloodHits", 5);
        keys.put("energySkills.debtorsFury.debtorsFuryOn", true);
        keys.put("energySkills.debtorsFury.debtorsFuryPricePoints", 20.0);
        keys.put("energySkills.debtorsFury.debtorsFuryDamage", 1.4);
        keys.put("energySkills.wardingRing.wardingRingOn", true);
        keys.put("energySkills.wardingRing.wardingRingPricePoints", 30.0);
        keys.put("energySkills.wardingRing.wardingRingSeconds", 6.0);
        keys.put("energySkills.wardingRing.wardingRingReach", 3.0);
        keys.put("energySkills.wardingRing.wardingRingRestSeconds", 14.0);
        keys.put("energySkills.energySurge.energySurgeOn", true);
        keys.put("energySkills.energySurge.energySurgePricePoints", 25.0);
        keys.put("energySkills.energySurge.energySurgeCells", 1.0);
        keys.put("energySkills.energySurge.energySurgeRestSeconds", 4.0);
        keys.put("energySkills.energySurge.surgeBackOn", true);
        keys.put("energySkills.energySurge.surgeBackPricePoints", 0.0);
        keys.put("energySkills.energySurge.surgeBackPoints", 20.0);
        keys.put("energySkills.cursedPresence.cursedPresenceOn", true);
        keys.put("energySkills.cursedPresence.cursedPresencePricePoints", 20.0);
        keys.put("energySkills.cursedPresence.cursedPresenceHoldSeconds", 0.5);
        keys.put("energySkills.cursedPresence.cursedPresenceReach", 5.0);
        keys.put("energySkills.cursedPresence.cursedPresenceSeconds", 1.5);
        keys.put("energySkills.cursedPresence.cursedPresenceBlocks", 2.0);
        keys.put("energySkills.cursedPresence.cursedPresenceMostHealth", 20.0);
        keys.put("energySkills.cursedPresence.cursedPresenceRestSeconds", 20.0);
        keys.put("energySkills.cursedShroud.cursedShroudOn", true);
        keys.put("energySkills.cursedShroud.cursedShroudPricePoints", 25.0);
        keys.put("energySkills.cursedShroud.cursedShroudSeconds", 0.8);
        keys.put("energySkills.cursedShroud.cursedShroudDamage", 0.25);
        keys.put("energySkills.cursedShroud.cursedShroudDamagePerCell", 8.0);
        keys.put("energySkills.cursedShroud.cursedShroudRestSeconds", 15.0);
        keys.put("energySkills.cursedSense.cursedSenseOn", true);
        keys.put("energySkills.cursedSense.cursedSensePricePoints", 10.0);
        keys.put("energySkills.cursedSense.cursedSenseSeconds", 3.0);
        keys.put("energySkills.cursedSense.cursedSenseReach", 24.0);
        keys.put("energySkills.cursedSense.cursedSenseTraceReach", 64.0);
        keys.put("energySkills.surfaceStride.surfaceStrideOn", true);
        keys.put("energySkills.surfaceStride.surfaceStridePricePoints", 2.5);
        keys.put("energySkills.surfaceStride.surfaceStrideLavaSeconds", 0.5);
        keys.put("energySkills.wallVault.wallVaultOn", true);
        keys.put("energySkills.wallVault.wallVaultPricePoints", 10.0);
        keys.put("energySkills.wallVault.wallVaultBlocks", 1.6);
        keys.put("energySkills.wallVault.wallVaultAhead", 0.35);
        keys.put("energySkills.wallVault.wallVaultReach", 5.0);
        keys.put("energySkills.skyHang.skyHangOn", true);
        keys.put("energySkills.skyHang.skyHangPricePoints", 8.0);
        keys.put("energySkills.skyHang.skyHangSeconds", 0.5);
        keys.put("energySkills.skyHang.skyHangMost", 3.0);
        keys.put("energySkills.heavyGround.heavyGroundOn", true);
        keys.put("energySkills.heavyGround.heavyGroundPricePoints", 20.0);
        keys.put("energySkills.heavyGround.heavyGroundFall", 1.5);
        keys.put("energySkills.heavyGround.heavyGroundReach", 3.5);
        keys.put("energySkills.heavyGround.heavyGroundSeconds", 4.0);
        keys.put("energySkills.heavyGround.heavyGroundSlower", 0.5);
        keys.put("energySkills.livingBomb.livingBombOn", true);
        keys.put("energySkills.livingBomb.livingBombPricePoints", 15.0);
        keys.put("energySkills.livingBomb.livingBombSpeed", 3.0);
        keys.put("energySkills.livingBomb.livingBombReach", 3.0);
        keys.put("energySkills.livingBomb.livingBombSeconds", 0.6);
        keys.put("energySkills.afterimageFeint.afterimageFeintOn", true);
        keys.put("energySkills.afterimageFeint.afterimageFeintPricePoints", 20.0);
        keys.put("energySkills.afterimageFeint.afterimageFeintSeconds", 2.0);
        keys.put("energySkills.afterimageFeint.afterimageFeintRestSeconds", 12.0);
        keys.put("energySkills.afterimageFeint.afterimageFeintLures", 16.0);
        keys.put("energySkills.afterimageFeint.afterimageFeintReach", 2.5);
        keys.put("energySkills.afterimageFeint.afterimageFeintStagger", 0.6);
        keys.put("energySkills.riskVow.riskVowOn", true);
        keys.put("energySkills.riskVow.riskVowHealth", 0.35);
        keys.put("energySkills.riskVow.riskVowPrice", 0.5);
        keys.put("energySkills.riskVow.riskVowAttackSpeed", 1.15);
        keys.put("energySkills.riskVow.noGuardVowOn", true);
        keys.put("energySkills.riskVow.noGuardVowGain", 1.35);
        keys.put("energySkills.cursedJump.cursedJumpOn", true);
        keys.put("energySkills.cursedJump.cursedJumpPricePoints", 25.0);
        keys.put("energySkills.cursedJump.cursedJumpLeastPrice", null);
        keys.put("energySkills.cursedJump.cursedJumpFullSeconds", null);
        keys.put("energySkills.cursedJump.cursedJumpLowestBlocks", null);
        keys.put("energySkills.cursedJump.cursedJumpHighestBlocks", null);
        keys.put("energySkills.cursedJump.cursedJumpAhead", null);
        keys.put("energySkills.cursedJump.cursedJumpSoftLanding", true);
        keys.put("energySkills.cursedJump.airPushesOn", true);
        keys.put("energySkills.cursedJump.airPushesMost", null);
        keys.put("energySkills.cursedJump.airPushPricePoints", 10.0);
        keys.put("energySkills.cursedJump.airPushBlocks", null);
        keys.put("energySkills.cursedJump.airPushAhead", null);
        keys.put("energySkills.cursedJump.airPushStopsFall", false);
        keys.put("energySkills.cursedJump.airMasterOn", true);
        keys.put("energySkills.cursedJump.airMasterMore", 1.0);
        keys.put("energySkills.cursedJump.airMasterFarther", 1.5);
        keys.put("energySkills.cursedJump.jumpAtEnemyOn", true);
        keys.put("energySkills.cursedJump.jumpAtEnemyBlocks", null);
        keys.put("energySkills.cursedJump.jumpAtEnemyHigherBy", null);
        keys.put("energySkills.cursedJump.jumpAtEnemyDegrees", null);
        keys.put("energySkills.cursedJump.jumpAtEnemyPunches", null);
        keys.put("energySkills.cursedJump.jumpAtEnemyStunSeconds", null);
        keys.put("energySkills.cursedJump.jumpAtEnemyPushBlocks", null);
        // Added by step 2.2 (combat tracker). Not in the design doc's section 12 yet; first guesses.
        keys.put("combat.nearRadius", null);
        keys.put("combat.memorySeconds", null);
        // Added after the author's play-test of milestone M2: combat does not end on the tick of a kill.
        keys.put("combat.lingerAfterKillSeconds", null);
        keys.put("combat.threatRadius", null);
        keys.put("weapon.extraDurabilityLoss", null);
        // Added by step 2.7 (weapons). Not in the design doc's section 12 yet; first guesses.
        keys.put("guard.feat.hpFraction", 0.5);
        keys.put("notUsedYet.rush.feat.windowSeconds", 1.0);
        keys.put("notUsedYet.rush.feat.minEnemies", 3);
        // The gauge of Black Flash: start values, for the balance stage to replace.
        keys.put("blackFlash.gauge.pieceHit", 1.0);
        keys.put("blackFlash.gauge.pieceSpecial", 2.0);
        keys.put("blackFlash.gauge.pieceDefence", 2.0);
        keys.put("blackFlash.gauge.pieceChain", 1.0);
        keys.put("blackFlash.gauge.chainWindowSeconds", 1.5);
        keys.put("blackFlash.gauge.repeatShare", 0.33);
        keys.put("blackFlash.gauge.memory", 6);
        keys.put("blackFlash.gauge.lossPerHealthShare", 1.8);
        keys.put("blackFlash.gauge.graceSeconds", 3.0);
        keys.put("blackFlash.gauge.drainSeconds", 20.0);
        keys.put("blackFlash.gauge.lockSeconds", 8.0);
        keys.put("blackFlash.gauge.afterLock", 0.5);
        keys.put("blackFlash.gauge.lockedAgainstDamage", true);
        keys.put("blackFlash.gauge.pieceTimedHit", 3.0);
        keys.put("blackFlash.gauge.pieceShotAnswer", 4.0);
        keys.put("blackFlash.gauge.lockFreesDeliveringMoves", true);
        // The blow itself: start values too.
        keys.put("blackFlash.strike.enderDamageFactor", 1.5);
        keys.put("blackFlash.strike.nearFlightBlocks", 2.0);
        keys.put("blackFlash.strike.extraFlightBlocks", 4.0);
        keys.put("blackFlash.strike.maxFlightBlocks", 8.0);
        keys.put("blackFlash.strike.longRushFlightBlocks", 10.0);
        keys.put("blackFlash.strike.heavySlideBlocks", 1.5);
        keys.put("blackFlash.strike.recoverySeconds", 2.0);
        keys.put("blackFlash.strike.wallRecoverySeconds", 3.0);
        keys.put("blackFlash.strike.longRushRecoveryTimes", 1.5);
        keys.put("blackFlash.strike.markSeconds", 10.0);
        keys.put("blackFlash.strike.markSlower", 0.33);
        keys.put("blackFlash.strike.markWeaker", 0.33);
        keys.put("blackFlash.strike.markBossShare", 0.5);
        keys.put("blackFlash.strike.crackBlocks", 2.5);
        keys.put("blackFlash.strike.flightHeightBlocks", 0.6);
        keys.put("blackFlash.strike.followsWithinBlocks", 5.0);
        keys.put("blackFlash.zone.seriesZoneSeconds", 7.0);
        keys.put("blackFlash.zone.defenceZoneSeconds", 10.0);
        keys.put("blackFlash.zone.bigZoneSeconds", 14.0);
        keys.put("blackFlash.zone.nextShare", 0.5);
        keys.put("blackFlash.zone.newMoveShare", 1.0);
        keys.put("blackFlash.zone.strengthenedFree", true);
        keys.put("blackFlash.zone.staminaCostFactor", 0.5);
        keys.put("blackFlash.zone.gaugeFactor", 2.0);
        keys.put("blackFlash.zone.secondsLostPerBlow", 1.0);
        keys.put("blackFlash.zone.sleepShare", 1.0);
        keys.put("blackFlash.step.carrier", FirstFlash.Carrier.EITHER);
        keys.put("blackFlash.step.gapSeconds", 30.0);
        keys.put("blackFlash.step.risePerTry", 0.01);
        keys.put("blackFlash.step.certainAt", 40);
        keys.put("blackFlash.step.sameBlowShare", 0.33);
        keys.put("blackFlash.step.opensZone", true);
        // The design doc's divergent.delaySeconds (0.3) became impactDelaySeconds (1.0) on the author's
        // word, after he played it: at 0.3 seconds the impact fell together with the punch.
        keys.put("divergent.impactDelaySeconds", 1.0);
        // Not in the design doc's section 12 yet. divergent.impactDamage is gone: the impact's
        // damage is the energy damage of the profile. divergent.sparkMinFocus, sparkFocusCost and
        // controlFocusCost are gone too: the price of a punch is one full Focus divided by
        // the impacts of the style ladder's step, which are the keys of "steps" below.
        keys.put("divergent.impactStunSeconds", null);
        // The timed hit of Mastery. Not in the design doc; first values, the balance comes later.
        keys.put("timedHit.enabled", true);
        keys.put("timedHit.tapSeconds", 0.15);
        keys.put("timedHit.earlySeconds", 0.05);
        keys.put("timedHit.lagSeconds", 0.15);
        keys.put("timedHit.missSeconds", 0.5);
        // The style ladder (build plan docs/archive/divergent-fist-v0.1.md, sections 5 and 8, which the author approved).
        // Not in the design doc. The defaults are the plan's
        // numbers, pinned here so that a change is a decision.
        // Added to the 15 of Epic Fight.
        keys.put("steps.extraStaminaLag", 0.0);
        keys.put("steps.extraStaminaEcho", 1.0);
        keys.put("steps.extraStaminaRhythm", 2.5);
        keys.put("steps.extraStaminaMastery", 4.0);
        keys.put("steps.extraStaminaBlackFlash", 5.0);
        keys.put("steps.focusCellsLag", 2);
        keys.put("steps.focusCellsEcho", 4);
        keys.put("steps.focusCellsRhythm", 4);
        keys.put("steps.focusCellsMastery", 6);
        keys.put("steps.weaponHitCells", 2);
        // The author: the steps were over in five minutes. Echo asks for twice as many kills, and Rhythm
        // for kills with each special of the style instead of a clean series.
        keys.put("steps.echoKills", 10);
        keys.put("steps.rhythmKillsPerSpecial", 3);
        keys.put("steps.rhythmKillSeconds", 5.0);
        keys.put("steps.masteryCleanKills", 1);
        keys.put("steps.combatMinutes", 60);
        // Added with the bare-hand fighting styles. Not in the
        // design doc; all three are first guesses.
        keys.put("style.itadori.attackSpeed", null);
        keys.put("style.todo.attackSpeed", null);
        keys.put("style.mahito.attackSpeed", null);
        // The last hit of each style's ground combo: stun and push. Proposed to the author and not
        // confirmed by him; the defaults are pinned here so a change is a decision.
        keys.put("style.divergent.finisherStunSeconds", 0.6);
        keys.put("style.divergent.finisherKnockbackBlocks", 2.5);
        keys.put("style.itadori.finisherStunSeconds", 0.5);
        keys.put("style.itadori.finisherKnockbackBlocks", 0.2);
        keys.put("style.todo.finisherStunSeconds", 1.0);
        keys.put("style.todo.finisherKnockbackBlocks", 3.0);
        keys.put("style.mahito.finisherStunSeconds", 0.8);
        keys.put("style.mahito.finisherKnockbackBlocks", 2.0);
        // Hit-stop. Not in the design doc; first guesses for the playtest.
        for (String key : List.of("enabled", "strength", "takenSeconds", "comboSeconds", "sprintFreezeSeconds", "airFreezeSeconds",
            "lastHitFreezeSeconds", "chargedExtraSeconds", "secondImpactSeconds", "timedSeconds", "specialFreezeSeconds", "heavyFreezeSeconds", "heaviestFreezeSeconds")) {
            keys.put("hitStop." + key, null);
        }
        keys.put("hitStop.blackFlashStopSeconds", null);
        // The perfect dodge. The author's pick: at the last moment for three styles, every dodged blow for the Trickster.
        // The numbers and the limit are first guesses.
        keys.put("perfectDodge.enabled", true);
        keys.put("perfectDodge.lastMomentSeconds", 0.2);
        keys.put("perfectDodge.tricksterSeconds", 1.0);
        keys.put("perfectDodge.oneForOne", true);
        keys.put("styleWeapon.daggersTurnView", true);
        keys.put("style.itadori.hitStopStrength", null);
        // The author: "one or a few blocks" break under him in the dash.
        keys.put("style.itadori.dashCrackBlocks", 6);
        keys.put("style.divergent.dodgeWalksFromSeconds", 0.56);
        keys.put("style.itadori.sideDodges", 2);
        keys.put("style.todo.hitStopStrength", null);
        keys.put("style.todo.seriesHitStop", null);
        keys.put("style.todo.lastHoldSeconds", 0.23);
        // The pause after every ordinary hit (half a second).
        keys.put("style.hitPauseSeconds", 0.5);
        keys.put("style.hitsReachDownToBlocks", 0.1);
        keys.put("style.hitBoxTimes", 1.0);
        keys.put("style.tricksterMeetsBesideBlocks", 0.9);
        keys.put("style.lightFliesAtMostTimes", 1.5);
        keys.put("style.killingBlowThrowsTimes", 1.5);
        // The author: "a little endlag after the end of the combo". The length is a first guess.
        keys.put("style.seriesEndlagSeconds", null);
        // The gesture at the end of a series.
        keys.put("style.seriesGesture", true);
        // Standing for a while: his yes to half a minute and to the 4th or 5th round; the rest is an agent's proposal.
        keys.put("style.idle.scenes", true);
        keys.put("style.idle.variationRound", 4);
        keys.put("style.idle.afkSeconds", 30.0);
        keys.put("style.idle.afkSceneRound", 3);
        keys.put("style.idle.enemyBlocks", 12.0);
        keys.put("style.idle.lookDegrees", 30.0);
        // One relic for a change of style: the author's pick.
        keys.put("style.changeRelics", 1);
        // Block, dash and dodge of every style, and its counter. First guesses.
        keys.put("style.dodgeRestTimes", 1.0);
        keys.put("style.answerSeconds", null);
        // First "a quarter of a second"; with the sign of the Zone his yes to 0.4, because whoever waits for the sign came too late.
        keys.put("style.answerAfterBlockSeconds", 0.6);
        // The Punish. The numbers are first guesses.
        keys.put("style.punish.punishReach", null);
        keys.put("style.punish.punishFlinchSeconds", null);
        keys.put("style.punish.punishStunAfterParrySeconds", 0.3);
        keys.put("style.punish.punishStamina", 0.0);
        keys.put("style.punish.punishAfterParry", true);
        // The Zone, the same day: small, all round, half a second, a step away, then three seconds of rest. The same for every style.
        keys.put("style.guardZone.zoneReach", 2.0);
        keys.put("style.guardZone.zoneDegrees", 360.0);
        keys.put("style.guardZone.zoneStunSeconds", 0.5);
        keys.put("style.guardZone.zonePushBlocks", 1.0);
        keys.put("style.guardZone.zoneRestSeconds", 3.0);
        for (String style : List.of("divergent", "itadori", "todo", "mahito")) {
            for (String key : List.of("blockCost", "guardWalk", "dashStamina", "dodgeStamina", "dashProtectedSeconds",
                "dodgeProtectedSeconds", "dodgeBackAfterSeconds", "dashBackAfterSeconds", "dashForwardBlocks", "dodgeSlantBlocks", "dodgeAsideBlocks", "dodgeBackBlocks",
                "answerStunSeconds", "answerPushBlocks")) {
                keys.put("style." + style + ".defense." + key, null);
            }
        }
        for (String key : List.of("todo.shoveBlocks", "todo.shoveRestSeconds", "todo.bargeBlocks", "todo.ramMissSeconds", "todo.ram.blockDamage",
                "todo.ram.lateBlockDamage", "todo.ram.latePushBlocks", "mahito.giveWayBlocks", "mahito.runDownSeconds", "mahito.runDownPushBlocks",
                "mahito.secondDodge.secondWindowSeconds", "mahito.secondDodge.secondStamina", "mahito.secondDodge.secondOpenSeconds",
                "mahito.secondDodge.secondDashBlocks", "mahito.secondDodge.secondAsideBlocks",
                "mahito.secondDodge.secondBackBlocks")) {
            keys.put("style." + key, null);
        }
        // The hit out of a sprint (the author: a dash goes several blocks and opens no series at once). First guesses.
        keys.put("style.sprint.nextHitSeconds", null);
        keys.put("style.sprint.aimDegrees", 90.0);
        keys.put("style.sprint.aimBlocks", 4.5);
        keys.put("style.sprint.aimFollowDegrees", 45.0);
        keys.put("style.sprint.aimFixedSeconds", 0.15);
        for (String style : List.of("divergent", "itadori", "todo", "mahito")) {
            keys.put("style." + style + ".sprint.windUpSeconds", null);
            keys.put("style." + style + ".sprint.chargeBlocks", null);
            keys.put("style." + style + ".sprint.sprintStunSeconds", 1.0);
        }
        // The small splash of Braced's last ground hit. First guesses.
        keys.put("style.todo.splashRadius", null);
        keys.put("style.mahito.hitStopStrength", null);
        // An enemy is held while the answer to him runs. First guesses.
        for (String key : List.of("afterBlockSeconds", "afterHitSeconds", "longestAnswerSeconds", "mostInARowSeconds", "turnSeconds", "holdReachBlocks")) {
            keys.put("hold." + key, null);
        }
        // The special moves of the fighting styles (build plan block 3). Not in the design doc; first
        // guesses for the playtest. Their damage is in the profiles above.
        for (SpecialHit hit : SpecialHit.values()) {
            if (PutAside.is(hit)) {
                continue;
            }
            keys.put("special." + hit.key() + ".pushBlocks", hit.defaultPush());
            if (hit.defaultLift() > 0.0) {
                keys.put("special." + hit.key() + ".liftBlocks", hit.defaultLift());
            }
            keys.put("special." + hit.key() + ".blockCostsTimes", hit.defaultBlockDamage());
            keys.put("special." + hit.key() + ".goesThroughAGuard", hit.breaksBlockByDefault());
        }
        // The phases of the specials: the proposal the author took as a start.
        keys.put("special.energyFrom", StyleStep.MASTERY);
        // A cooldown for every special that prolongs a combo or waits for a blow, 12 seconds to begin with.
        for (String move : List.of("returnBlow", "liverBlow", "kneeUp", "sideSweep", "chaseForward", "chaseRound", "chaseStorm", "counterBarrage",
                "braceAnswer")) {
            keys.put("special.cooldown." + move + "Seconds", 12.0);
        }
        keys.put("special.phases.runUpSpeed", null);
        keys.put("special.brokenBlockSeconds", null);
        keys.put("special.dropkickBrokenBlockSeconds", null);
        keys.put("special.dropkickBrokenPushBlocks", null);
        keys.put("special.dropkickChaseBlocks", null);
        keys.put("special.hammerRadius", null);
        keys.put("special.hammerCatchUpBlocks", null);
        keys.put("special.rareStanceChance", null);
        keys.put("special.uppercutHeight", null);
        keys.put("special.stompRadius", null);
        keys.put("special.crowdShare", null);
        keys.put("special.stompHopBlocks", null);
        keys.put("special.topRadius", null);
        keys.put("special.lastBlowTakesOthersBlocks", 3.5);
        keys.put("special.closeReach", null);
        keys.put("special.twoHandPushReach", null);
        keys.put("special.lariatBlocks", null);
        // A miss of the kick in the air costs Base a little.
        keys.put("special.axeKickRadius", null);
        keys.put("special.axeKickMissHurts", 1.0);
        // Without Focus a special costs stamina, and a little of it is enough to begin.
        keys.put("special.minStaminaToStart", 1.0);
        keys.put("special.staminaLight", 1.5);
        keys.put("special.staminaMedium", 2.5);
        keys.put("special.staminaHeavy", 3.5);
        keys.put("special.staminaUltimate", 4.0);
        keys.put("special.staminaInTheZone", 2.0);
        keys.put("special.backKickStamina", 1.5);
        // A press for a special that waits is heard, twice a second at most.
        keys.put("special.notReadySoundSeconds", 0.5);
        keys.put("special.finalBlowBreakOffSeconds", null);
        keys.put("special.finalBlowFeintSeconds", 0.4);
        keys.put("special.returnCatchUpBlocks", null);
        keys.put("special.headbuttCrackBlocks", null);
        keys.put("special.headbuttBrokenCrackBlocks", null);
        keys.put("special.headbuttKillStunSeconds", 0.5);
        for (SpecialPhases phases : SpecialPhases.values()) {
            if (PutAside.is(phases)) {
                continue;
            }
            String section = "special.phases." + phases.key() + ".";
            keys.put(section + "windUpSeconds", null);
            keys.put(section + "attackSeconds", null);
            keys.put(section + "endlagHitSeconds", null);
            if (phases.canFail()) {
                keys.put(section + "endlagBlockSeconds", null);
                keys.put(section + "endlagMissSeconds", null);
            }
            if (phases.isDash()) {
                keys.put(section + "attackBlocks", null);
            }
            if (phases.goesOnSeconds() > 0.0F) {
                keys.put(section + "goesOnSeconds", null);
            }
        }
        keys.put("special.waveRadius", null);
        keys.put("special.elbowSafeFall", null);
        keys.put("special.followUpCatchUpBlocks", null);
        keys.put("special.powerhouseStunSeconds", null);
        keys.put("special.shoveWallSeconds", null);
        keys.put("special.sweepReachBlocks", null);
        keys.put("special.sweepOthersPushBlocks", null);
        keys.put("special.braceWaitSeconds", null);
        keys.put("special.braceOpenSeconds", null);
        keys.put("special.roundReachBlocks", null);
        keys.put("special.runMissLongerSeconds", 0.5);
        keys.put("special.afterDodgeSeconds", 0.4);
        keys.put("special.afterDodgeStepBlocks", 1.5);
        keys.put("special.shoveWallWithinSeconds", null);
        // What Focus adds to the Powerhouse's blow on the ground.
        for (String key : List.of("splashBlocks", "waveBlocks", "waveSeconds", "pushBlocks")) {
            keys.put("special.charged." + key, null);
        }
        // The Trickster's chase: first guesses of the clips' author, ChaseRulesTest has the rules.
        keys.put("special.chase.leaps", 3);
        keys.put("special.chase.leapsUncharged", 1);
        keys.put("special.chase.pauseSeconds", 2.0);
        keys.put("special.chase.catchUpBlocks", null);
        keys.put("special.chase.movementKeys", true);
        // What the specials become with Focus: first guesses.
        keys.put("strengthened.focusWindUpSeconds", 0.25);
        keys.put("strengthened.lateCostsCells", 1.0);
        keys.put("strengthened.slowFromSeconds", 0.7);
        keys.put("strengthened.startShare", 0.33);
        keys.put("strengthened.lateSeconds", 0.5);
        keys.put("strengthened.pushStaysSeconds", null);
        keys.put("strengthened.returnJabShare", 0.25);
        keys.put("strengthened.burstBlocks", 5.0);
        keys.put("strengthened.burstWideBlocks", 4.0);
        keys.put("strengthened.tornUpToHealth", 4.0);
        keys.put("strengthened.roomAboveBlocks", 3.0);
        keys.put("strengthened.lungeBlocks", 7.0);
        keys.put("strengthened.lungeClimbsBlocks", 2.0);
        keys.put("strengthened.vanishBlocks", 10.0);
        keys.put("strengthened.vanishTurnsView", true);
        keys.put("strengthened.glideTurnsDegrees", 4.0);
        keys.put("strengthened.shotBlocks", 12.0);
        keys.put("strengthened.stanceWaitsSeconds", 1.5);
        keys.put("strengthened.throwUpBlocks", 2.2);
        keys.put("strengthened.heapBlocks", 1.3);
        keys.put("strengthened.shotCrackBlocks", 12.0);
        keys.put("strengthened.geyserSeconds", 0.6);
        keys.put("strengthened.craterBlocks", 2.0);
        keys.put("strengthened.topFindsBlocks", 6.0);
        keys.put("strengthened.topPullsBlocks", 1.5);
        keys.put("strengthened.longLeapBlocks", 12.0);
        keys.put("strengthened.zoneShadowBlocks", 16.0);
        keys.put("strengthened.zoneRollerBlocks", 6.0);
        keys.put("strengthened.zoneBreachBlocks", 6.6);
        keys.put("strengthened.glideBlocks", 15.0);
        keys.put("strengthened.farStompBlocks", 6.0);
        keys.put("strengthened.farStompHopBlocks", 2.5);
        keys.put("strengthened.leapsGoOn", true);
        keys.put("strengthened.nextEnemyBlocks", 6.0);
        keys.put("strengthened.nextEnemySeconds", 0.6);
        keys.put("strengthened.nextEnemyLeaps", 5);
        keys.put("notUsedYet.technique.pointBudget", 21);
        // The doc's hud.bookIconPosition is left out on purpose: it is a display setting of one
        // player and belongs in a client config, not in this server config.
        keys.put("cursedMob.chanceWorld", null);
        keys.put("cursedMob.chanceStructures", null);
        // Added by milestone M5 (Cursed mobs, awakening, Reinforcement). They are not in the
        // design doc's section 12 yet; all of them are first guesses for the playtest.
        keys.put("cursedMob.healthMultiplier", null);
        keys.put("cursedMob.damageMultiplier", null);
        keys.put("cursedMob.speedMultiplier", null);
        keys.put("cursedMob.buffEffect", null);
        keys.put("cursedMob.buffAmplifier", null);
        // The dummies of the test menu. The author: back "after 5 seconds, or 5 to 10"; the pace of the shots is an agent's number.
        keys.put("dummy.backAfterSeconds", 5.0);
        keys.put("dummy.shotEverySeconds", null);
        // The hints at the future. Not in the design doc.
        keys.put("hints.enabled", true);
        keys.put("hints.lastWordsChance", null);
        // The book says "at half your health or less" (feat.epicfight_sorcery.back_from_the_brink.desc), as it says
        // "over half your health" for guard.feat.hpFraction.
        keys.put("awakening.hpFraction", 0.5);
        keys.put("awakening.refusedRelicSeconds", 3.0);
        // Added by step 6.1 (CE Guard). Not in the design doc's section 12 yet; a first guess.
        keys.put("guard.energy.pointsPerStamina", 6.5);
        // The author's word: with the skill key cursed energy pays for the block.
        keys.put("guard.energy.pays", true);
        // Added with the parry of CE Guard; first guesses.
        keys.put("guard.parry.windowSeconds", null);
        keys.put("guard.parry.restSeconds", null);
        keys.put("guard.parry.stunSeconds", null);
        keys.put("guard.parry.pushBlocks", null);
        // The author's pick: a parry charges the Focus.
        keys.put("guard.parry.chargesFocus", true);
        keys.put("guard.parry.staminaRestore", 2.0);
        // A shot from far is waved aside.
        keys.put("guard.shots.wavedAside", true);
        keys.put("guard.shots.parryDodges", true);
        keys.put("guard.shots.parryWindowSeconds", null);
        // The author's word: what a Sorcerer may not use of Epic Fight's skills.
        keys.put("skills.forbidden", List.of("epicfight:forbidden_strength", "epicfight:stamina_pillager", "epicfight:adrenaline_fiend", "epicfight:emergency_escape",
            "epicfight:demolition_leap", "epicfight:phantom_ascent", "epicfight:revelation", "epicfight:meteor_slam", "epicfight:hypervitality",
            "epicfight:technician"));
        keys.put("skills.weaponSkills", false);
        // The empty slot for bare hands.
        keys.put("hotbar.emptySlot", true);
        // Battle mode takes it by itself.
        keys.put("hotbar.fistsInBattle", true);
        return keys;
    }

    private static void inEachProfile(Map<String, Object> keys, String path, Object balanced, Object canon) {
        keys.put("profile.balanced." + path, balanced);
        keys.put("profile.canon." + path, canon);
    }

    @Test
    void everyDesignDocKeyExistsWithItsDefault() {
        Map<String, Object> actualDefaults = new LinkedHashMap<>();
        for (ModConfigSpec.ConfigValue<?> value : SorceryConfig.all()) {
            actualDefaults.put(SorceryConfig.keyOf(value), value.getDefault());
        }

        designDocKeys().forEach((key, expectedDefault) -> {
            assertTrue(actualDefaults.containsKey(key), "The design doc key '" + key + "' is missing from SorceryConfig.");
            if (expectedDefault != null) {
                assertEquals(expectedDefault, actualDefaults.get(key), "default of '" + key + "'");
            }
        });
    }

    @Test
    void thereAreNoKeysTheDesignDocDoesNotKnow() {
        for (ModConfigSpec.ConfigValue<?> value : SorceryConfig.all()) {
            String key = SorceryConfig.keyOf(value);
            assertTrue(designDocKeys().containsKey(key),
                "The key '" + key + "' is in SorceryConfig but not in this test's list. "
                    + "Add it to the list here, and to the design doc if it is a new tunable.");
        }
    }

    /** The default of a key, read from the spec like the game does. */
    private static double defaultOf(String key) {
        for (ModConfigSpec.ConfigValue<?> value : SorceryConfig.all()) {
            if (SorceryConfig.keyOf(value).equals(key)) {
                return ((Number) value.getDefault()).doubleValue();
            }
        }
        throw new AssertionError("no config key '" + key + "'");
    }

    @Test
    void inEveryProfileHitsGiveMoreCursedEnergyThanBeingHit() {
        // The one relation the design doc fixes for these values: dealt > taken (plan decision 1.6).
        for (BalanceProfile profile : BalanceProfile.values()) {
            String section = "profile." + profile.id() + ".";
            assertTrue(defaultOf(section + "ceGainOnHitDealt") > defaultOf(section + "ceGainOnHitTaken"), profile.id());
        }
    }

    @Test
    void everyProfileNumberOfTheConfigStartsAtTheNumberOfItsProfile() {
        // One source for each number: the config takes its defaults from BalanceProfile.number(...).
        for (BalanceProfile profile : BalanceProfile.values()) {
            String section = "profile." + profile.id() + ".";
            for (ProfileNumber number : ProfileNumber.values()) {
                assertEquals(profile.number(number), defaultOf(section + number.path()), 0.0001, profile.id() + ", " + number);
            }
        }
    }

    @Test
    void aPunchWithEnergyIsWorthAtLeastTwoPunches() {
        // The fist deals its own damage and the second impact at least as much again: that is what a cell buys.
        for (BalanceProfile profile : BalanceProfile.values()) {
            assertTrue(defaultOf("profile." + profile.id() + ".steps.secondImpactPunchFactor") >= 1.0, profile.id());
        }
    }

    /**
     * An old config file says {@code profile = "PVE"}, a name that no longer exists. NeoForge
     * checks a file against the spec when it loads it and replaces what does not fit with the
     * default. This runs the same check on a config that holds the old value: it must end as
     * BALANCED, and a value that is still known must be left alone (plan decision 1.11).
     */
    @Test
    void anOldFileThatSaysPveEndsAsBalanced() {
        CommentedConfig old = CommentedConfig.inMemory();
        old.set("balance.profile", "PVE");
        assertFalse(SorceryConfig.SPEC.isCorrect(old));
        SorceryConfig.SPEC.correct(old);
        assertEquals("BALANCED", String.valueOf(old.<Object>get("balance.profile")));
        assertTrue(SorceryConfig.SPEC.isCorrect(old), "after the correction the file fits the spec");

        CommentedConfig canon = CommentedConfig.inMemory();
        canon.set("balance.profile", "CANON");
        SorceryConfig.SPEC.correct(canon);
        assertEquals("CANON", String.valueOf(canon.<Object>get("balance.profile")));
    }

    @Test
    void theReserveFitsIntoThePool() {
        // Design doc section 3: a relic gives "a small permanent CE reserve".
        assertTrue(SorceryConfig.ENERGY.reserveShare.getDefault() > 0.0);
        assertTrue(SorceryConfig.ENERGY.reserveShare.getDefault() <= 1.0);
    }

    @Test
    void cursedEnergyComesBackMuchFasterBelowTheReserveThanAboveIt() {
        // The author's decision: fast up to the reserve, much slower up to the capacity.
        for (BalanceProfile profile : BalanceProfile.values()) {
            double fast = SorceryConfig.ENERGY.regenToReserveShare.getDefault() * profile.number(ProfileNumber.CE_CAPACITY);
            double slow = SorceryConfig.ENERGY.regenOutOfCombat.getDefault() * profile.number(ProfileNumber.CE_REGEN_FACTOR);
            assertTrue(fast >= 5.0 * slow, profile.id());
        }
    }

    @Test
    void theFocusGrowsFromTwoToFourToSixCells() {
        assertEquals(2, SorceryConfig.DIVERGENT.focusCellsLag.getDefault().intValue());
        assertEquals(4, SorceryConfig.DIVERGENT.focusCellsEcho.getDefault().intValue());
        assertEquals(4, SorceryConfig.DIVERGENT.focusCellsRhythm.getDefault().intValue());
        assertEquals(6, SorceryConfig.DIVERGENT.focusCellsMastery.getDefault().intValue());
        // A weapon in the hand can be charged from the first step on.
        assertTrue(SorceryConfig.DIVERGENT.weaponHitCells.getDefault() <= SorceryConfig.DIVERGENT.focusCellsLag.getDefault());
    }

    @Test
    void theSecondImpactComesClearlyAfterThePunchAndStuns() {
        // The impact must come "a second or some short time" after the hit, and
        // its point is that it stuns. Half a second is longer than a punch's own flinch.
        assertTrue(SorceryConfig.DIVERGENT.delaySeconds.getDefault() >= 0.5);
        assertTrue(SorceryConfig.DIVERGENT.delaySeconds.getDefault() <= 1.5);
        assertTrue(SorceryConfig.DIVERGENT.stunSeconds.getDefault() > 0.0);
    }

    @Test
    void everyCharacterStyleGivesSomethingUpForWhatItGains() {
        // A style with every number at 1 or above would simply be better than the default one.
        for (BalanceProfile profile : BalanceProfile.values()) {
            for (FightingStyle style : List.of(FightingStyle.STEP_IN, FightingStyle.BRACED, FightingStyle.FOLDING)) {
                List<Double> numbers = List.of(defaultOf("style." + style.id() + ".attackSpeed"),
                    profile.damage(DamageKey.everyBlow(style)), profile.damage(DamageKey.secondImpact(style)));
                assertTrue(numbers.stream().anyMatch(number -> number > 1.0) && numbers.stream().anyMatch(number -> number < 1.0),
                    style.id() + " must be better at one thing and worse at another: " + numbers);
            }
        }
    }

    @Test
    void theArmorPenaltyStartsBeforeItIsFull() {
        assertTrue(SorceryConfig.ENERGY.armorFreePoints.getDefault() < SorceryConfig.ENERGY.armorFullPenaltyPoints.getDefault());
    }

    /**
     * The settings screen ({@code /sorcery config}) is NeoForge's own. It names a section or a
     * value by the language file's entry {@code epicfight_sorcery.configuration.<name>}, where
     * the name is the last word of the key; without the entry it shows the bare key. The
     * tooltip is the value's comment.
     */
    @Test
    void everySectionAndValueHasANameOnTheSettingsScreen() throws java.io.IOException {
        // The working folder of the tests is the project's folder.
        String language = java.nio.file.Files.readString(
            java.nio.file.Path.of("src/main/resources/assets/epicfight_sorcery/lang/en_us.json"));
        for (ModConfigSpec.ConfigValue<?> value : SorceryConfig.all()) {
            String key = SorceryConfig.keyOf(value);
            for (String part : key.split("\\.")) {
                assertTrue(language.contains("\"epicfight_sorcery.configuration." + part + "\""),
                    "en_us.json has no name for \"" + part + "\" of the config key " + key);
            }
        }
    }

    /** Two sections have a name of their own on the screen, because the last word of their key says too little there. */
    @Test
    void theSectionsWithAnotherNameHaveItInTheLanguageFile() throws java.io.IOException {
        String language = java.nio.file.Files.readString(
            java.nio.file.Path.of("src/main/resources/assets/epicfight_sorcery/lang/en_us.json"));
        for (List<String> section : List.of(List.of("profile"), List.of("profile", "canon", "damage", "divergent"), List.of("profile", "canon", "combat"))) {
            String name = SorceryConfig.SPEC.getLevelTranslationKey(section);
            assertTrue(name != null && language.contains("\"" + name + "\""), section + " is called " + name);
        }
    }

    /** Whoever opens a profile's damage sees five parts and not one long list. */
    @Test
    void noPartOfTheDamageMenuIsLong() {
        assertEquals(DamageKey.all().size(), DamageKey.all().stream().map(DamageKey::path).distinct().count(), "two damage numbers share a place");
        for (FightingStyle style : FightingStyle.values()) {
            assertTrue(DamageKey.inSection(java.util.Optional.of(style)).size() <= 30, style.id());
        }
    }

    /**
     * What nothing asks for stands in the last section, and nothing else does: whoever builds the Zone moves its lines out
     * of there. It looks for the constant's name in the code; the tests in the running server do not count as use.
     */
    @Test
    void theSectionNotUsedYetHoldsExactlyWhatNoCodeAsksFor() throws Exception {
        java.nio.file.Path root = java.nio.file.Path.of("src/main/java/com/sorcery/epicfightsorcery");
        StringBuilder code = new StringBuilder();
        try (var files = java.nio.file.Files.walk(root)) {
            for (java.nio.file.Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                code.append(java.nio.file.Files.readString(file));
            }
        }
        List<String> wrong = new java.util.ArrayList<>();
        int values = 0;
        for (java.lang.reflect.Field section : SorceryConfig.class.getFields()) {
            if (!section.getType().getSimpleName().endsWith("Config")) {
                continue;
            }
            // In its own class a value goes by its bare name; comments and texts there say it too and do not count.
            String own = java.nio.file.Files.readString(root.resolve("core/config/" + section.getType().getSimpleName() + ".java"))
                .replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("\"(\\\\.|[^\"\\\\\n])*\"", "").replaceAll("//.*", "");
            for (java.lang.reflect.Field field : section.getType().getDeclaredFields()) {
                if (!ModConfigSpec.ConfigValue.class.isAssignableFrom(field.getType())) {
                    continue;
                }
                values++;
                field.setAccessible(true);
                String key = SorceryConfig.keyOf((ModConfigSpec.ConfigValue<?>) field.get(section.get(null)));
                // In its own class it stands once where it is declared and once where it is defined; every other place asks for it.
                long asked = java.util.regex.Pattern.compile("\\b" + field.getName() + "\\b(?!\\s*(=|;))").matcher(own).results().count()
                    + java.util.regex.Pattern.compile("\\b" + section.getName() + "\\." + field.getName() + "\\b").matcher(code).results().count();
                if (asked > 0 == key.startsWith(SorceryConfig.NOT_USED_YET + ".")) {
                    wrong.add(key + (asked > 0 ? " is used: move it out of the section" : " is used nowhere: it belongs into the section"));
                }
            }
        }
        assertTrue(values > 100, "only " + values + " values were looked at");
        assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        assertTrue(SorceryConfig.keyOf(SorceryConfig.all().get(SorceryConfig.all().size() - 1)).startsWith(SorceryConfig.NOT_USED_YET + "."), "the section is not the last one");
    }

    @Test
    void theBalanceProfileIsTheFirstValueOnTheSettingsScreen() {
        // The screen shows sections and values in the order they were defined.
        assertEquals("balance.profile", SorceryConfig.keyOf(SorceryConfig.all().get(0)));
    }
}
