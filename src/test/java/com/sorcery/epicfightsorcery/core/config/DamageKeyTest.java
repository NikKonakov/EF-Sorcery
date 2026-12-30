package com.sorcery.epicfightsorcery.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.sorcery.epicfightsorcery.combat.fist.OrdinaryHit;
import com.sorcery.epicfightsorcery.combat.special.PutAside;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The start values of all damage, and what becomes of an older config file. That each number really is the damage of its
 * blow is proven in the running server by {@code DamageConfigGameTests}.
 */
class DamageKeyTest {

    private static final double CLOSE = 0.0001;

    /** What a blow deals before armor with the start values of a profile. */
    private static double start(BalanceProfile profile, FightingStyle style, DamageKey blow) {
        return (1.0 + profile.damage(DamageKey.FIST_BONUS)) * profile.damage(DamageKey.FIST_MULTIPLIER)
            * profile.damage(DamageKey.everyBlow(style)) * profile.damage(blow);
    }

    /**
     * On the day all damage moved into the profiles no blow became stronger or weaker, in either of them. The
     * numbers of the ordinary hits are those of the build before, worked out by hand. Whoever changes a start value changes
     * them here. A special deals its number in {@link SpecialHit} times the plain punch of its style, in both.
     * Since then only Base has changed: its series is a new one, and all it does is worth a little less.
     */
    @Test
    void bothProfilesStartWithTheDamageWorkedOutByHand() {
        Map<FightingStyle, Double> punch = Map.of(FightingStyle.DIVERGENT, 3.6375, FightingStyle.STEP_IN, 3.375,
            FightingStyle.BRACED, 4.6875, FightingStyle.FOLDING, 3.1875);
        Map<OrdinaryHit, Double> seriesOfBase = Map.of(OrdinaryHit.HIT_1, 0.95, OrdinaryHit.HIT_2, 0.95, OrdinaryHit.HIT_3, 0.8, OrdinaryHit.HIT_4, 1.3);
        for (BalanceProfile profile : BalanceProfile.values()) {
            for (FightingStyle style : FightingStyle.values()) {
                for (OrdinaryHit hit : OrdinaryHit.values()) {
                    // Epic Fight's own factors for the hit out of a sprint and the one in the air.
                    double factor = hit == OrdinaryHit.SPRINT ? 1.1 : hit == OrdinaryHit.AIR ? 1.5 : hit == OrdinaryHit.PUNISH ? 0.33 : hit == OrdinaryHit.ZONE ? 0.5
                        : style == FightingStyle.DIVERGENT ? seriesOfBase.getOrDefault(hit, 1.0) : 1.0;
                    assertEquals(punch.get(style) * factor, start(profile, style, DamageKey.of(style, hit)), CLOSE, style + " " + hit);
                }
                assertEquals(style == FightingStyle.FOLDING ? 1.25 : 1.0, profile.damage(DamageKey.secondImpact(style)), CLOSE, style.id());
            }
            for (SpecialHit hit : SpecialHit.values()) {
                if (PutAside.is(hit)) {
                    continue;
                }
                assertEquals(punch.get(hit.style()) * hit.defaultDamage(), start(profile, hit.style(), DamageKey.of(hit)), CLOSE, hit.key());
            }
            assertEquals(3.6, profile.damage(DamageKey.WEAPON_ENERGY) * profile.damage(DamageKey.WEAPON_SHARE), CLOSE);
            assertEquals(profile == BalanceProfile.CANON ? 18.0 : 11.0, profile.damage(DamageKey.RUBBLE_BLOCK), CLOSE);
            assertEquals(profile == BalanceProfile.CANON ? 27.0 : 16.5, profile.damage(DamageKey.RUBBLE_CHUNK), CLOSE);
            assertEquals(3.0, profile.damage(DamageKey.OUTBURST_ENERGY), CLOSE);
            assertEquals(1.875, start(profile, FightingStyle.BRACED, DamageKey.LAST_HIT_SPLASH), CLOSE);
            // Half of the ram that meets him at once.
            assertEquals(4.6875 * 0.55, start(profile, FightingStyle.BRACED, DamageKey.RAM_LATE), CLOSE);
            assertEquals(0.25, profile.damage(DamageKey.ELBOW_PER_BLOCK), CLOSE);
            assertEquals(4.0, profile.damage(DamageKey.ELBOW_MOST), CLOSE);
            assertEquals(0.5, profile.damage(DamageKey.WAVE_OTHERS_SHARE), CLOSE);
            assertEquals(0.5, profile.damage(DamageKey.HEEL_OTHERS_SHARE), CLOSE);
            assertEquals(0.5, profile.damage(DamageKey.BURST_OTHERS_SHARE), CLOSE);
            assertEquals(0.25, profile.damage(DamageKey.STORM_OTHERS_SHARE), CLOSE);
        }
    }

    @Test
    void everyStartValueIsAllowedInTheConfig() {
        for (BalanceProfile profile : BalanceProfile.values()) {
            for (DamageKey key : DamageKey.all()) {
                assertTrue(profile.damage(key) >= key.least() && profile.damage(key) <= key.most(), profile.id() + ", " + key);
            }
        }
    }

    /** "1.1 punches" says little: the menu names the damage too. */
    @Test
    void theMenuSaysWhatABlowDealsInDamage() {
        String finalBlow = String.join("\n", DamageKey.of(SpecialHit.FINAL_BLOW).comment(BalanceProfile.BALANCED));
        assertTrue(finalBlow.contains("9.4 = 31.7 damage"), finalBlow);
        String sprint = String.join("\n", DamageKey.of(FightingStyle.STEP_IN, OrdinaryHit.SPRINT).comment(BalanceProfile.CANON));
        assertTrue(sprint.contains("1.1 = 5.0 damage"), sprint);
    }

    // ---- an older file ----

    @Test
    void aChangedNumberOfAnOlderFileIsKeptInEveryProfile() {
        CommentedConfig file = CommentedConfig.inMemory();
        file.set("style.itadori.fistDamage", 1.3);
        file.set("special.finalBlowWeight.damageInPunches", 5);
        file.set("reinforcement.fistDamageBonus", 1.0);
        file.set("special.finalBlowWeight.pushBlocks", 7.0);
        assertEquals(3 * BalanceProfile.values().length, OldConfigKeys.bringOver(file));
        SorceryConfig.SPEC.correct(file);
        for (BalanceProfile profile : BalanceProfile.values()) {
            String damage = "profile." + profile.id() + ".damage.";
            assertEquals(1.3, file.<Double>get(damage + "itadori.everyBlow"), CLOSE);
            assertEquals(5.0, file.<Double>get(damage + "itadori.finalBlowWeight"), CLOSE);
            assertEquals(1.0, file.<Double>get(damage + "common.fistDamageBonus"), CLOSE);
            // Not in the old file: the start value.
            assertEquals(1.1, file.<Double>get(damage + "itadori.sprintHit"), CLOSE);
        }
        assertEquals(7.0, file.<Double>get("special.finalBlowWeight.pushBlocks"), CLOSE);
        assertTrue(!file.contains("style.itadori.fistDamage") && !file.contains("reinforcement"), "NeoForge left the old places in the file");
        // The next start of the game finds nothing to do.
        assertEquals(0, OldConfigKeys.bringOver(file));
    }

    @Test
    void aNumberAtItsNewPlaceIsNotOverwritten() {
        CommentedConfig file = CommentedConfig.inMemory();
        file.set("style.todo.fistDamage", 2.0);
        file.set("profile.balanced.damage.todo.everyBlow", 1.1);
        OldConfigKeys.bringOver(file);
        assertEquals(1.1, file.<Double>get("profile.balanced.damage.todo.everyBlow"), CLOSE);
        assertEquals(2.0, file.<Double>get("profile.canon.damage.todo.everyBlow"), CLOSE);
    }

    @Test
    void theFileItselfIsRewrittenAndABrokenOneIsLeftAlone(@TempDir Path folder) throws java.io.IOException {
        Path file = folder.resolve("old.toml");
        Files.writeString(file, "[style]\n\t[style.mahito]\n\t\t#A comment\n\t\tfistDamage = 0.5\n");
        OldConfigKeys.bringOver(file);
        String now = Files.readString(file);
        assertTrue(now.contains("everyBlow = 0.5") && now.contains("A comment"), now);

        Path broken = folder.resolve("broken.toml");
        Files.writeString(broken, "[style\nfistDamage = = 3");
        OldConfigKeys.bringOver(broken);
        assertEquals("[style\nfistDamage = = 3", Files.readString(broken));
        OldConfigKeys.bringOver(folder.resolve("none.toml"));
        assertTrue(!Files.exists(folder.resolve("none.toml")), "a file was made");
    }

    /** Three skills were off for everybody and are now there to be chosen in the tree. A file that knows the tree says what was meant. */
    @Test
    void theSkillsNobodyHadAreThereToBeChosenOnce() {
        CommentedConfig file = CommentedConfig.inMemory();
        file.set("energySkills.rebound.reboundOn", false);
        file.set("energySkills.thorns.thornsOn", false);
        assertEquals(1, OldConfigKeys.bringOver(file));
        assertEquals(true, file.<Boolean>get("energySkills.rebound.reboundOn"));
        assertEquals(false, file.<Boolean>get("energySkills.thorns.thornsOn"), "somebody has switched this one off");
        SorceryConfig.SPEC.correct(file);
        file.set("energySkills.rebound.reboundOn", false);
        assertEquals(0, OldConfigKeys.bringOver(file));
        assertEquals(false, file.<Boolean>get("energySkills.rebound.reboundOn"));
    }

    /** Two start values have changed. Who never touched them gets the new ones; what somebody has set himself, or sets later, stays. */
    @Test
    void anUntouchedStartValueFollowsTheNewOne() {
        CommentedConfig file = CommentedConfig.inMemory();
        file.set("style.answerAfterBlockSeconds", 0.4);
        file.set("energySkills.thorns.thornsParryFactor", 2.0);
        OldConfigKeys.bringOver(file);
        assertEquals(0.6, file.<Double>get("style.answerAfterBlockSeconds"), CLOSE);
        assertEquals(2.5, file.<Double>get("energySkills.thorns.thornsParryFactor"), CLOSE);

        CommentedConfig own = CommentedConfig.inMemory();
        own.set("style.answerAfterBlockSeconds", 0.5);
        OldConfigKeys.bringOver(own);
        assertEquals(0.5, own.<Double>get("style.answerAfterBlockSeconds"), CLOSE);
        SorceryConfig.SPEC.correct(own);
        own.set("style.answerAfterBlockSeconds", 0.4);
        OldConfigKeys.bringOver(own);
        assertEquals(0.4, own.<Double>get("style.answerAfterBlockSeconds"), CLOSE, "somebody has set the old value on purpose");
    }

    /** The start values the balance plan has changed, in both profiles. */
    @Test
    void theOldNumbersOfTheProfilesFollowTheBalancePlan() {
        CommentedConfig file = CommentedConfig.inMemory();
        file.set("profile.balanced.ceGainOnHitDealt", 0.5);
        file.set("profile.canon.ceGainOnHitDealt", 1.0);
        file.set("profile.balanced." + DamageKey.RUBBLE_BLOCK.path(), 12.0);
        file.set("profile.canon." + DamageKey.RUBBLE_CHUNK.path(), 20.0);
        file.set("profile.balanced." + DamageKey.secondImpact(FightingStyle.FOLDING).path(), 1.5);
        OldConfigKeys.bringOver(file);
        assertEquals(0.75, file.<Double>get("profile.balanced.ceGainOnHitDealt"), CLOSE);
        assertEquals(1.3, file.<Double>get("profile.canon.ceGainOnHitDealt"), CLOSE);
        assertEquals(11.0, file.<Double>get("profile.balanced." + DamageKey.RUBBLE_BLOCK.path()), CLOSE);
        assertEquals(20.0, file.<Double>get("profile.canon." + DamageKey.RUBBLE_CHUNK.path()), CLOSE, "somebody has set this one himself");
        assertEquals(1.25, file.<Double>get("profile.balanced." + DamageKey.secondImpact(FightingStyle.FOLDING).path()), CLOSE);
    }

    /** Five numbers of Black Flash were the same in every profile. A value somebody has set goes into both; an untouched one gives way to the profile's own. */
    @Test
    void theNumbersOfBlackFlashMoveIntoTheProfiles() {
        CommentedConfig file = CommentedConfig.inMemory();
        file.set("blackFlash.gauge.piecesToFull", 9.0);
        file.set("blackFlash.zone.maxFlashes", 4);
        OldConfigKeys.bringOver(file);
        SorceryConfig.SPEC.correct(file);
        for (BalanceProfile profile : BalanceProfile.values()) {
            String path = "profile." + profile.id() + ".blackFlash.";
            assertEquals(9.0, file.<Number>get(path + "gaugePiecesToFull").doubleValue(), CLOSE, profile.id());
            assertEquals(profile.number(ProfileNumber.ZONE_MAX_FLASHES), file.<Number>get(path + "zoneMaxFlashes").doubleValue(), CLOSE, profile.id());
        }
        assertFalse(file.contains("blackFlash.gauge.piecesToFull"));
        assertFalse(file.contains("blackFlash.zone.maxFlashes"));
    }

    /** The numbers nothing asks for yet have a section of their own, and keep what somebody has set. */
    @Test
    void whatIsNotUsedYetMovesWithItsValue() {
        CommentedConfig file = CommentedConfig.inMemory();
        file.set("technique.pointBudget", 30);
        file.set("rush.feat.minEnemies", 7);
        // The old technique ladder is gone. What a file still says of it is dropped and not carried along.
        file.set("ladder.mastery.cursedMobKill", false);
        file.set("notUsedYet.ladder.control.sparkKills", 9);
        file.set("hitStop.comboSeconds", 0.07);
        // The timed hit is built: its length is used and stays in its section.
        file.set("hitStop.timedSeconds", 0.2);
        assertEquals(2, OldConfigKeys.bringOver(file));
        SorceryConfig.SPEC.correct(file);
        assertEquals(30, file.<Integer>get("notUsedYet.technique.pointBudget"));
        assertEquals(7, file.<Integer>get("notUsedYet.rush.feat.minEnemies"));
        assertTrue(!file.contains("notUsedYet.ladder"), "the old ladder stayed in the file");
        assertEquals(0.07, file.<Double>get("hitStop.comboSeconds"), CLOSE);
        assertEquals(0.2, file.<Double>get("hitStop.timedSeconds"), CLOSE);
        assertTrue(!file.contains("technique") && !file.contains("ladder"), "the old places stayed in the file");
    }

    /** A file with the start value of an older version closes the skills that came to the list later. A list somebody has made himself stays as it is. */
    @Test
    void theListOfClosedSkillsGrowsInAnOlderFile() {
        List<String> first = List.of("epicfight:forbidden_strength", "epicfight:stamina_pillager", "epicfight:adrenaline_fiend", "epicfight:emergency_escape");
        List<String> second = new ArrayList<>(first);
        second.addAll(List.of("epicfight:demolition_leap", "epicfight:phantom_ascent", "epicfight:revelation", "epicfight:meteor_slam",
            "epicfight:hypervitality"));
        CommentedConfig file = CommentedConfig.inMemory();
        for (List<String> before : List.of(first, second)) {
            file.set("skills.forbidden", before);
            assertEquals(1, OldConfigKeys.bringOver(file));
            assertEquals(SorceryConfig.GUARD.skillsForbidden.getDefault(), file.<List<String>>get("skills.forbidden"));
            assertTrue(file.<List<String>>get("skills.forbidden").containsAll(before));
            assertEquals(0, OldConfigKeys.bringOver(file));
        }

        List<String> own = List.of("epicfight:berserker");
        file.set("skills.forbidden", own);
        assertEquals(0, OldConfigKeys.bringOver(file));
        assertEquals(own, file.<List<String>>get("skills.forbidden"));
    }

    /** What a dodge cost before the specials cost stamina too gives way to the new price. A number somebody has chosen stays, and so does one chosen later. */
    @Test
    void theOldPricesInStaminaGiveWayOnce() {
        CommentedConfig file = CommentedConfig.inMemory();
        file.set("style.mahito.secondDodge.secondStamina", 1.5);
        file.set("special.backKickStamina", 2.0);
        file.set("style.todo.defense.dodgeStamina", 3.3);
        assertEquals(2, OldConfigKeys.bringOver(file));
        SorceryConfig.SPEC.correct(file);
        assertEquals(1.25, file.<Double>get("style.mahito.secondDodge.secondStamina"), CLOSE);
        assertEquals(1.5, file.<Double>get("special.backKickStamina"), CLOSE);
        assertEquals(3.3, file.<Double>get("style.todo.defense.dodgeStamina"), CLOSE);

        file.set("special.backKickStamina", 2.0);
        assertEquals(0, OldConfigKeys.bringOver(file));
        assertEquals(2.0, file.<Double>get("special.backKickStamina"), CLOSE);
    }

    /** Every number that had a place before has one now. New are the ordinary hits and what came later than the move of all the others. */
    @Test
    void onlyTheOrdinaryHitsHadNoNumberBefore() {
        int lateHalfOfTheRam = 1;
        List<DamageKey> cameLater = List.of(DamageKey.HEEL_OTHERS_SHARE, DamageKey.BURST_OTHERS_SHARE, DamageKey.STORM_OTHERS_SHARE,
            DamageKey.RUBBLE_BLOCK, DamageKey.RUBBLE_CHUNK, DamageKey.OUTBURST_ENERGY);
        Map<String, DamageKey> places = new LinkedHashMap<>(OldConfigKeys.places());
        List<DamageKey> fresh = DamageKey.all().stream().filter(key -> !places.containsValue(key) && !cameLater.contains(key)).toList();
        assertEquals(FightingStyle.values().length * OrdinaryHit.values().length + lateHalfOfTheRam, fresh.size(), fresh.toString());
        assertTrue(fresh.stream().allMatch(key -> key.style().isPresent()), fresh.toString());
    }
}
