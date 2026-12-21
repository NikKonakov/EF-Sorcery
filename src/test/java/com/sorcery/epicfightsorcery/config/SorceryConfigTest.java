package com.sorcery.epicfightsorcery.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        keys.put("balance.profile", SorceryConfig.BalanceProfile.PVE);
        keys.put("armor.freePoints", 7);
        keys.put("armor.fullPenaltyPoints", 20);
        keys.put("armor.maxPenalty", 0.70);
        keys.put("ce.gainOnHitDealt", null);
        keys.put("ce.gainOnHitTaken", null);
        keys.put("ce.regenOutOfCombat", null);
        // Added after the author's review of milestone M2: the fast part of regeneration.
        keys.put("ce.regenToReserve", null);
        // Added by step 2.1 (CE maths). Not in the design doc's section 12 yet; first guesses.
        keys.put("ce.capacity", null);
        keys.put("ce.reserve", null);
        keys.put("focus.leakPerSecond", null);
        // The author's word of Dec 21: a charged Focus keeps its level for 20 seconds before it leaks.
        keys.put("focus.holdSeconds", 20.0);
        keys.put("focus.chargeSpeedInCombat", null);
        // Added by step 2.1 as well.
        keys.put("focus.chargeSpeedOutOfCombat", null);
        keys.put("focus.ceCostFull", null);
        // Added by step 2.6 (charged hit).
        keys.put("focus.chargedHitDamage", null);
        // Added after the author's play-test of milestone M2: the stance on entering battle mode.
        keys.put("focus.battleModeCharge", null);
        keys.put("focus.battleModeWindupSeconds", null);
        keys.put("focus.battleModeSlow", null);
        // Added by step 2.2 (combat tracker). Not in the design doc's section 12 yet; first guesses.
        keys.put("combat.nearRadius", null);
        keys.put("combat.memorySeconds", null);
        // Added after the author's play-test of milestone M2: combat does not end on the tick of a kill.
        keys.put("combat.lingerAfterKillSeconds", null);
        keys.put("combat.threatRadius", null);
        keys.put("weapon.efficiency", null);
        keys.put("weapon.extraDurabilityLoss", null);
        // Added by step 2.7 (weapons). Not in the design doc's section 12 yet; first guesses.
        keys.put("weapon.extraCeCost", null);
        keys.put("weapon.unbreakableExtraCeCost", null);
        keys.put("guard.feat.hpFraction", 0.5);
        keys.put("rush.feat.windowSeconds", 1.0);
        keys.put("rush.feat.minEnemies", 3);
        keys.put("flow.lossPerHpFraction", 1.8);
        keys.put("flow.dodgeGain", 0.05);
        keys.put("flow.graceSeconds", 3.0);
        keys.put("flow.decayPerSecond", 0.05);
        keys.put("zone.baseSeconds", 7.2);
        keys.put("zone.chainSeconds", 2.4);
        keys.put("zone.maxChains", 4);
        keys.put("zone.ringWindowSeconds", 0.15);
        // The design doc's divergent.delaySeconds (0.3) became impactDelaySeconds (1.0) on the author's
        // word of Dec 21, after he played it: at 0.3 seconds the impact fell together with the punch.
        keys.put("divergent.impactDelaySeconds", 1.0);
        // Added with the first two ladder stages (steps 3.2, 3.3 and 6.3). Not in the design doc's
        // section 12 yet. The Control price of 0.2 is the author's own example, so it is checked.
        keys.put("divergent.impactDamage", null);
        keys.put("divergent.impactStunSeconds", null);
        keys.put("divergent.sparkMinFocus", null);
        keys.put("divergent.controlFocusCost", 0.2);
        // Every stage's price is a config value (the author's word of Dec 21). 1.0 = Spark spends all, his rule of Dec 20.
        keys.put("divergent.sparkFocusCost", 1.0);
        // Added with the bare-hand fighting styles (the author's request of Dec 20). Not in the
        // design doc; all nine are first guesses.
        keys.put("style.itadori.attackSpeed", null);
        keys.put("style.itadori.fistDamage", null);
        keys.put("style.itadori.impactDamage", null);
        keys.put("style.todo.attackSpeed", null);
        keys.put("style.todo.fistDamage", null);
        keys.put("style.todo.impactDamage", null);
        keys.put("style.mahito.attackSpeed", null);
        keys.put("style.mahito.fistDamage", null);
        keys.put("style.mahito.impactDamage", null);
        // The last hit of each style's ground combo: stun and push. Proposed to the author on
        // Dec 21 and not confirmed by him; the defaults are pinned here so a change is a decision.
        keys.put("style.divergent.finisherStunSeconds", 0.6);
        keys.put("style.divergent.finisherKnockbackBlocks", 1.0);
        keys.put("style.itadori.finisherStunSeconds", 0.5);
        keys.put("style.itadori.finisherKnockbackBlocks", 0.2);
        keys.put("style.todo.finisherStunSeconds", 1.0);
        keys.put("style.todo.finisherKnockbackBlocks", 3.0);
        keys.put("style.mahito.finisherStunSeconds", 0.4);
        keys.put("style.mahito.finisherKnockbackBlocks", 0.5);
        keys.put("ladder.control.sparkKills", 5);
        keys.put("ladder.control.combatMinutes", 60);
        keys.put("ladder.mastery.advancements", List.of("minecraft:nether/obtain_blaze_rod"));
        // Not a key of its own in the design doc: its "advancements" row says "plus any Cursed mob kill".
        keys.put("ladder.mastery.cursedMobKill", true);
        keys.put("ladder.mastery.combatMinutes", 60);
        keys.put("ladder.maximum.advancements", List.of("minecraft:end/root"));
        keys.put("ladder.maximum.combatMinutes", 120);
        keys.put("technique.pointBudget", 21);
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
        keys.put("awakening.hpFraction", null);
        // Added after the author's play-test of milestone M2: a Sorcerer's plain fist hits harder.
        keys.put("reinforcement.fistDamageBonus", null);
        keys.put("reinforcement.fistDamageMultiplier", null);
        // Added by step 6.1 (CE Guard). Not in the design doc's section 12 yet; a first guess.
        keys.put("guard.staminaPerFullFocus", null);
        return keys;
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

    @Test
    void hitsGiveMoreCursedEnergyThanBeingHit() {
        // The one relation the design doc fixes for the Playtest values: dealt > taken.
        assertTrue(SorceryConfig.CE_GAIN_ON_HIT_DEALT.getDefault() > SorceryConfig.CE_GAIN_ON_HIT_TAKEN.getDefault());
    }

    @Test
    void aChargeAddsMoreToAFistThanReinforcementDoes() {
        // The plain fist was made stronger and the charge weaker (the author's play-test of
        // milestone M2). The charge must stay the bigger part, or charging is not worth its
        // cursed energy.
        assertTrue(SorceryConfig.FOCUS_CHARGED_HIT_DAMAGE.getDefault() > SorceryConfig.REINFORCEMENT_FIST_DAMAGE_BONUS.getDefault());
    }

    @Test
    void chargingIsFasterInCombatThanOutOfCombat() {
        // Design doc section 4: "Charging speed: faster in combat than out of combat."
        assertTrue(SorceryConfig.FOCUS_CHARGE_SPEED_IN_COMBAT.getDefault() > SorceryConfig.FOCUS_CHARGE_SPEED_OUT_OF_COMBAT.getDefault());
    }

    @Test
    void theReserveIsEnoughForOneChargedHitAndFitsIntoThePool() {
        // Design doc section 3: a relic gives "a small permanent CE reserve: enough for one charged hit".
        assertTrue(SorceryConfig.CE_RESERVE.getDefault() >= SorceryConfig.FOCUS_CE_COST_FULL.getDefault());
        assertTrue(SorceryConfig.CE_RESERVE.getDefault() <= SorceryConfig.CE_CAPACITY.getDefault());
    }

    @Test
    void cursedEnergyComesBackMuchFasterBelowTheReserveThanAboveIt() {
        // The author's decision of Dec 20: fast up to the reserve, much slower up to the capacity.
        assertTrue(SorceryConfig.CE_REGEN_TO_RESERVE.getDefault() >= 5.0 * SorceryConfig.CE_REGEN_OUT_OF_COMBAT.getDefault());
    }

    @Test
    void controlIsCheaperThanSpark() {
        // The author's wording of Dec 20: Spark puts the whole Focus into the hit, the next
        // stage works the same for a part of it.
        assertTrue(SorceryConfig.DIVERGENT_CONTROL_FOCUS_COST.getDefault() < SorceryConfig.DIVERGENT_SPARK_MIN_FOCUS.getDefault());
    }

    @Test
    void theSecondImpactComesClearlyAfterThePunchAndStuns() {
        // The author, Dec 21: the impact must come "a second or some short time" after the hit, and
        // its point is that it stuns. Half a second is longer than a punch's own flinch.
        assertTrue(SorceryConfig.DIVERGENT_DELAY_SECONDS.getDefault() >= 0.5);
        assertTrue(SorceryConfig.DIVERGENT_DELAY_SECONDS.getDefault() <= 1.5);
        assertTrue(SorceryConfig.DIVERGENT_STUN_SECONDS.getDefault() > 0.0);
    }

    @Test
    void everyCharacterStyleGivesSomethingUpForWhatItGains() {
        // A style with every number at 1 or above would simply be better than the default one.
        double[][] styles = {
            {SorceryConfig.STYLE_ITADORI_ATTACK_SPEED.getDefault(), SorceryConfig.STYLE_ITADORI_FIST_DAMAGE.getDefault(),
                SorceryConfig.STYLE_ITADORI_IMPACT_DAMAGE.getDefault()},
            {SorceryConfig.STYLE_TODO_ATTACK_SPEED.getDefault(), SorceryConfig.STYLE_TODO_FIST_DAMAGE.getDefault(),
                SorceryConfig.STYLE_TODO_IMPACT_DAMAGE.getDefault()},
            {SorceryConfig.STYLE_MAHITO_ATTACK_SPEED.getDefault(), SorceryConfig.STYLE_MAHITO_FIST_DAMAGE.getDefault(),
                SorceryConfig.STYLE_MAHITO_IMPACT_DAMAGE.getDefault()},
        };
        for (double[] style : styles) {
            boolean gains = style[0] > 1.0 || style[1] > 1.0 || style[2] > 1.0;
            boolean pays = style[0] < 1.0 || style[1] < 1.0 || style[2] < 1.0;
            assertTrue(gains && pays, "a character style must be better at one thing and worse at another");
        }
    }

    @Test
    void theArmorPenaltyStartsBeforeItIsFull() {
        assertTrue(SorceryConfig.ARMOR_FREE_POINTS.getDefault() < SorceryConfig.ARMOR_FULL_PENALTY_POINTS.getDefault());
    }
}
