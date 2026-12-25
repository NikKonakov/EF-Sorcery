package com.sorcery.epicfightsorcery.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.sorcery.epicfightsorcery.special.SpecialHit;
import com.sorcery.epicfightsorcery.special.SpecialPhases;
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
        // One section per profile (docs/plans/divergent-fist-v0.1.md, section 5). The numbers are
        // the plan's, approved by the author on Dec 21, so they are checked.
        keys.put("profile.balanced.energyDamageLag", 6.0);
        keys.put("profile.balanced.energyDamageEcho", 9.0);
        keys.put("profile.balanced.energyDamageRhythm", 10.0);
        keys.put("profile.balanced.energyDamageMastery", 12.0);
        keys.put("profile.balanced.ceGainOnHitDealt", 0.5);
        keys.put("profile.balanced.ceGainOnHitTaken", 0.25);
        keys.put("profile.canon.energyDamageLag", 10.0);
        keys.put("profile.canon.energyDamageEcho", 14.0);
        keys.put("profile.canon.energyDamageRhythm", 18.0);
        keys.put("profile.canon.energyDamageMastery", 22.0);
        keys.put("profile.canon.ceGainOnHitDealt", 1.0);
        keys.put("profile.canon.ceGainOnHitTaken", 0.5);
        keys.put("armor.freePoints", 7);
        keys.put("armor.fullPenaltyPoints", 20);
        keys.put("armor.maxPenalty", 0.70);
        // ce.gainOnHitDealt and ce.gainOnHitTaken moved into the profiles above (Dec 22).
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
        // The author's idea of Dec 24 and 25: good fighting fills the Focus. The numbers are first guesses.
        keys.put("focus.gain.blow", null);
        keys.put("focus.gain.parry", null);
        keys.put("focus.gain.dodge", null);
        keys.put("focus.gain.block", null);
        keys.put("focus.gain.weaponShare", null);
        keys.put("focus.gain.mixSeconds", null);
        keys.put("focus.gain.mixed", null);
        keys.put("focus.gain.defenceOnly", null);
        keys.put("focus.gain.spawnerMobs", true);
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
        // Not in the design doc's section 12 yet. divergent.impactDamage is gone: the impact's
        // damage is the energy damage of the profile. divergent.sparkMinFocus, sparkFocusCost and
        // controlFocusCost are gone too (Dec 22): the price of a punch is one full Focus divided by
        // the impacts of the style ladder's step, which are the keys of "steps" below.
        keys.put("divergent.impactStunSeconds", null);
        // The style ladder (build plan docs/plans/divergent-fist-v0.1.md, sections 5 and 8, which
        // the author approved on Dec 21). Not in the design doc. The defaults are the plan's
        // numbers, pinned here so that a change is a decision.
        keys.put("steps.lagMinFocus", 0.9);
        keys.put("steps.impactsLag", 1);
        keys.put("steps.impactsEcho", 2);
        keys.put("steps.impactsRhythm", 3);
        keys.put("steps.impactsMastery", 4);
        keys.put("steps.echoKills", 5);
        keys.put("steps.rhythmSeriesHits", 6);
        keys.put("steps.rhythmSeriesGapSeconds", 3.0);
        keys.put("steps.masteryCleanKills", 1);
        keys.put("steps.combatMinutes", 60);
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
        keys.put("style.mahito.finisherStunSeconds", 0.8);
        keys.put("style.mahito.finisherKnockbackBlocks", 2.0);
        // Hit-stop (the author's request of Dec 23). Not in the design doc; first guesses for the playtest.
        for (String key : List.of("enabled", "strength", "takenSeconds", "comboSeconds", "sprintSeconds", "airSeconds",
            "lastHitSeconds", "chargedExtraSeconds", "secondImpactSeconds", "timedSeconds", "specialSeconds", "heavySeconds", "blackFlashSeconds")) {
            keys.put("hitStop." + key, null);
        }
        keys.put("style.itadori.hitStopStrength", null);
        keys.put("style.todo.hitStopStrength", null);
        // The pause after every ordinary hit (the author's rule of Dec 24: half a second).
        keys.put("style.hitPauseSeconds", 0.5);
        // One relic for a change of style: the author, Dec 25.
        keys.put("style.changeRelics", 1);
        // Block, dash and dodge of every style, and its counter (the author's pick of Dec 24). First guesses.
        keys.put("style.answerSeconds", null);
        for (String style : List.of("divergent", "itadori", "todo", "mahito")) {
            for (String key : List.of("blockCost", "guardWalk", "dashStamina", "dodgeStamina", "dashProtectedSeconds",
                "dodgeProtectedSeconds", "dodgeRestSeconds", "answerStunSeconds", "answerPushBlocks")) {
                keys.put("style." + style + ".defense." + key, null);
            }
        }
        for (String key : List.of("todo.shoveBlocks", "todo.shoveRestSeconds", "todo.bargeBlocks", "mahito.giveWayBlocks")) {
            keys.put("style." + key, null);
        }
        // The hit out of a sprint (his words of Dec 24: a dash goes several blocks and opens no series at once). First guesses.
        keys.put("style.sprint.windUpSeconds", null);
        keys.put("style.sprint.nextHitSeconds", null);
        keys.put("style.sprint.sprintBlocks", null);
        // The small splash of Braced's last ground hit (the author's wish of Dec 24). First guesses.
        keys.put("style.todo.splashRadius", null);
        keys.put("style.todo.splashDamage", null);
        keys.put("style.mahito.hitStopStrength", null);
        // An enemy is held while the answer to him runs (the author's request of Dec 24). First guesses.
        for (String key : List.of("afterBlockSeconds", "afterHitSeconds", "longestAnswerSeconds", "mostInARowSeconds", "turnSeconds")) {
            keys.put("hold." + key, null);
        }
        // The special moves of the fighting styles (build plan block 3). Not in the design doc; first
        // guesses for the playtest. SpecialRulesTest holds the rule the damage numbers follow.
        for (SpecialHit hit : SpecialHit.values()) {
            keys.put("special." + hit.key() + ".damageInPunches", hit.defaultDamage());
            keys.put("special." + hit.key() + ".pushBlocks", hit.defaultPush());
            if (hit.defaultLift() > 0.0) {
                keys.put("special." + hit.key() + ".liftBlocks", hit.defaultLift());
            }
            keys.put("special." + hit.key() + ".blockDamage", hit.defaultBlockDamage());
            keys.put("special." + hit.key() + ".breaksBlock", hit.breaksBlockByDefault());
        }
        // The phases of the specials: the proposal the author took as a start on Dec 24.
        keys.put("special.phases.runUpSpeed", null);
        for (SpecialPhases phases : SpecialPhases.values()) {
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
        }
        keys.put("special.chargedFrom", null);
        keys.put("special.waveRadius", null);
        keys.put("special.elbowDamagePerBlock", null);
        keys.put("special.elbowMostDamage", null);
        keys.put("special.elbowSafeFall", null);
        // Todo's charged blows (his picks of Dec 24): prepared, switched on only for the test.
        for (String key : List.of("splashBlocks", "waveBlocks", "waveSeconds", "othersShare", "pushBlocks")) {
            keys.put("special.charged." + key, null);
        }
        // Mahito's chase: first guesses of the clips' author, ChaseRulesTest has the rules.
        keys.put("special.chase.leaps", 3);
        keys.put("special.chase.leapsUncharged", 1);
        keys.put("special.chase.focusShare", null);
        keys.put("special.chase.pauseSeconds", 2.0);
        keys.put("special.chase.catchUpBlocks", null);
        keys.put("special.chase.movementKeys", true);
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
        // The hints at the future (the author's request of Dec 23). Not in the design doc.
        keys.put("hints.enabled", true);
        keys.put("hints.lastWordsChance", null);
        // The book says "at half your health or less" (feat.epicfight_sorcery.back_from_the_brink.desc), as it says
        // "over half your health" for guard.feat.hpFraction.
        keys.put("awakening.hpFraction", 0.5);
        // Added after the author's play-test of milestone M2: a Sorcerer's plain fist hits harder.
        keys.put("reinforcement.fistDamageBonus", null);
        keys.put("reinforcement.fistDamageMultiplier", null);
        // Added by step 6.1 (CE Guard). Not in the design doc's section 12 yet; a first guess.
        keys.put("guard.staminaPerFullFocus", null);
        // Added with the parry of CE Guard (the author's request of Dec 23); first guesses.
        keys.put("guard.parry.windowSeconds", null);
        keys.put("guard.parry.restSeconds", null);
        keys.put("guard.parry.stunSeconds", null);
        keys.put("guard.parry.pushBlocks", null);
        // The author's pick of Dec 24: a parry charges the Focus.
        keys.put("guard.parry.chargesFocus", true);
        // The author's word of Dec 25: what a Sorcerer may not use of Epic Fight's skills.
        keys.put("skills.forbidden", List.of("epicfight:forbidden_strength", "epicfight:stamina_pillager", "epicfight:adrenaline_fiend"));
        keys.put("skills.weaponSkills", false);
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
    void everyProfileNumberOfTheConfigStartsAtThePlansNumber() {
        // One source for each number: the config takes its defaults from BalanceProfile.defaults().
        for (BalanceProfile profile : BalanceProfile.values()) {
            String section = "profile." + profile.id() + ".";
            BalanceProfile.Numbers numbers = profile.defaults();
            assertEquals(numbers.energyLag(), defaultOf(section + "energyDamageLag"), 0.0001, profile.id());
            assertEquals(numbers.energyEcho(), defaultOf(section + "energyDamageEcho"), 0.0001, profile.id());
            assertEquals(numbers.energyRhythm(), defaultOf(section + "energyDamageRhythm"), 0.0001, profile.id());
            assertEquals(numbers.energyMastery(), defaultOf(section + "energyDamageMastery"), 0.0001, profile.id());
            assertEquals(numbers.ceGainOnHitDealt(), defaultOf(section + "ceGainOnHitDealt"), 0.0001, profile.id());
            assertEquals(numbers.ceGainOnHitTaken(), defaultOf(section + "ceGainOnHitTaken"), 0.0001, profile.id());
        }
    }

    /**
     * The author's rule (plan decision 1.8): a charge never pays for itself. The punches that
     * one full Focus pays for, one per impact, give back less cursed energy than the charge
     * cost. Checked with the config's own defaults over every profile, every number of impacts
     * (1 at Lag to 4 at Mastery) and every fighting style. The second impacts give nothing back.
     */
    @Test
    void aChargeNeverPaysForItselfWithTheConfigsDefaults() {
        // A bare fist deals 1 in Minecraft; Reinforcement adds its bonus and then multiplies.
        double punch = (1.0 + SorceryConfig.REINFORCEMENT_FIST_DAMAGE_BONUS.getDefault())
            * SorceryConfig.REINFORCEMENT_FIST_DAMAGE_MULTIPLIER.getDefault();
        assertEquals(3.75, punch, 0.0001, "the plain punch of a Sorcerer (plan decision 1.4)");
        double[] styleFists = {1.0, SorceryConfig.STYLE_ITADORI_FIST_DAMAGE.getDefault(),
            SorceryConfig.STYLE_TODO_FIST_DAMAGE.getDefault(), SorceryConfig.STYLE_MAHITO_FIST_DAMAGE.getDefault()};
        double cost = SorceryConfig.FOCUS_CE_COST_FULL.getDefault();
        for (BalanceProfile profile : BalanceProfile.values()) {
            double perDamage = defaultOf("profile." + profile.id() + ".ceGainOnHitDealt");
            for (int punches = 1; punches <= 4; punches++) {
                for (double styleFist : styleFists) {
                    double back = punches * punch * styleFist * perDamage;
                    assertTrue(back < cost, profile.id() + ", " + punches + " punches, fist x" + styleFist
                        + ": " + back + " cursed energy back for a charge of " + cost);
                }
            }
        }
    }

    @Test
    void theWeakestSecondImpactIsStillWorthMoreThanAPlainPunch() {
        // The charge left the fist and travels in the second impact. It must stay the bigger
        // part, or charging is not worth its cursed energy: the smallest energy of a full Focus
        // (Balanced, Lag) is more than the plain punch it follows.
        double punch = (1.0 + SorceryConfig.REINFORCEMENT_FIST_DAMAGE_BONUS.getDefault())
            * SorceryConfig.REINFORCEMENT_FIST_DAMAGE_MULTIPLIER.getDefault();
        for (BalanceProfile profile : BalanceProfile.values()) {
            assertTrue(defaultOf("profile." + profile.id() + ".energyDamageLag") > punch, profile.id());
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
    void eachStepOfTheStyleLadderHoldsOneMoreImpactThanTheStepBefore() {
        // Plan decision 2.2: 1, 2, 3, 4 second impacts per full Focus.
        assertEquals(1, SorceryConfig.STEPS_IMPACTS_LAG.getDefault().intValue());
        assertEquals(2, SorceryConfig.STEPS_IMPACTS_ECHO.getDefault().intValue());
        assertEquals(3, SorceryConfig.STEPS_IMPACTS_RHYTHM.getDefault().intValue());
        assertEquals(4, SorceryConfig.STEPS_IMPACTS_MASTERY.getDefault().intValue());
        // Lag fires from a Focus that leaked a little, and never from a half-full one.
        assertTrue(SorceryConfig.STEPS_LAG_MIN_FOCUS.getDefault() > 0.5 && SorceryConfig.STEPS_LAG_MIN_FOCUS.getDefault() < 1.0);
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

    @Test
    void theBalanceProfileIsTheFirstValueOnTheSettingsScreen() {
        // The screen shows sections and values in the order they were defined.
        assertEquals("balance.profile", SorceryConfig.keyOf(SorceryConfig.all().get(0)));
    }
}
