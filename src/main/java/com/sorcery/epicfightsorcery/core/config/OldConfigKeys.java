package com.sorcery.epicfightsorcery.core.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.file.FileNotFoundAction;
import com.electronwill.nightconfig.core.io.WritingMode;
import com.electronwill.nightconfig.toml.TomlFormat;
import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.combat.special.PutAside;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.slf4j.Logger;
import java.util.stream.Stream;

/**
 * Keeps what somebody has changed in a config file from before Dec 25, 2026. Until then the damage of the specials, the
 * styles and the plain punch stood in sections of their own, one for all profiles, and the numbers nothing asks for yet
 * stood among the others. NeoForge drops a key it does not know, so without this they would go back to the start values.
 * <p>
 * It runs once at every start, before NeoForge reads the file: a value that stands at its old place and not yet at the
 * new one is written there, a damage number into every profile. NeoForge then takes the old place out of the file itself,
 * so the next start finds nothing to do. A few values change at their own place: a file that
 * still has the old start value there gets the new one. Only the file in the game's own config folder is looked at, not one a server owner
 * has put into a single world's {@code serverconfig}. The class can go once v0.1 is out.
 */
public final class OldConfigKeys {
    private OldConfigKeys() {}

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final String CLOSED_SKILLS = "skills.forbidden";
    /** What {@link #CLOSED_SKILLS} started with before, the oldest first. Whoever has another list has made it himself and keeps it. */
    private static final List<List<String>> CLOSED_BEFORE = List.of(
        List.of("epicfight:forbidden_strength", "epicfight:stamina_pillager", "epicfight:adrenaline_fiend", "epicfight:emergency_escape"),
        List.of("epicfight:forbidden_strength", "epicfight:stamina_pillager", "epicfight:adrenaline_fiend", "epicfight:emergency_escape",
            "epicfight:demolition_leap", "epicfight:phantom_ascent", "epicfight:revelation", "epicfight:meteor_slam", "epicfight:hypervitality"));

    /** Off in every file from before the skill tree, because every Sorcerer had them without asking. Now a player chooses them, so they are there to be chosen. */
    private static final List<String> OFF_BEFORE_THE_TREE = List.of("energySkills.rebound.reboundOn", "energySkills.borrowedTime.borrowedTimeOn",
        "energySkills.redirect.redirectOn");

    /**
     * A number whose start value has changed at its own place. A file that has the old one never chose it.
     *
     * @param cameWithIt a key that came with the new start value: a file that has it is a newer one, and the old number in it was meant
     */
    private record OtherStart(String key, double before, String cameWithIt) {}

    /** The key that came with the numbers of the balance stage: a punch for each step. */
    private static final String STAGE_PUNCH = "profile.balanced." + ProfileNumber.PUNCH_LAG.path();

    /** The key that came with the prices of the specials in stamina, and with the lower ones of a dash and a dodge. */
    private static final String SPECIALS_COST = "special.minStaminaToStart";

    private static final List<OtherStart> OTHER_START_VALUES = Stream.concat(
        Stream.of(
            new OtherStart(defense(FightingStyle.DIVERGENT, "dodgeStamina"), 2.0, SPECIALS_COST),
            new OtherStart(defense(FightingStyle.STEP_IN, "dashStamina"), 3.0, SPECIALS_COST),
            new OtherStart(defense(FightingStyle.STEP_IN, "dodgeStamina"), 2.0, SPECIALS_COST),
            new OtherStart(defense(FightingStyle.BRACED, "dashStamina"), 3.0, SPECIALS_COST),
            new OtherStart(defense(FightingStyle.BRACED, "dodgeStamina"), 4.0, SPECIALS_COST),
            new OtherStart(defense(FightingStyle.FOLDING, "dashStamina"), 3.0, SPECIALS_COST),
            new OtherStart(defense(FightingStyle.FOLDING, "dodgeStamina"), 4.0, SPECIALS_COST),
            new OtherStart("style." + FightingStyle.FOLDING.id() + ".secondDodge.secondStamina", 1.5, SPECIALS_COST),
            new OtherStart("special.backKickStamina", 2.0, SPECIALS_COST),
            new OtherStart("style.answerAfterBlockSeconds", 0.4, "energySkills.breakFree.breakFreeInTheAir"),
            new OtherStart("energySkills.thorns.thornsParryFactor", 2.0, "energySkills.thorns.thornsPricePoints"),
            new OtherStart("profile.balanced." + ProfileNumber.CE_GAIN_DEALT.path(), 0.5, STAGE_PUNCH),
            new OtherStart("profile.balanced." + ProfileNumber.CE_GAIN_TAKEN.path(), 0.25, STAGE_PUNCH),
            new OtherStart("profile.canon." + ProfileNumber.CE_GAIN_DEALT.path(), 1.0, STAGE_PUNCH),
            new OtherStart("profile.canon." + ProfileNumber.CE_GAIN_TAKEN.path(), 0.5, STAGE_PUNCH)),
        Map.of(DamageKey.RUBBLE_BLOCK, 12.0, DamageKey.RUBBLE_CHUNK, 18.0, DamageKey.secondImpact(FightingStyle.FOLDING), 1.5).entrySet().stream()
            .flatMap(one -> inEveryProfile(one.getKey().path()).stream().map(key -> new OtherStart(key, one.getValue(), STAGE_PUNCH)))).toList();

    /** Numbers of Black Flash that stood in its own section and belong to each profile now, with the start value they had there. */
    private record ToTheProfiles(String old, double before, ProfileNumber now) {}

    private static final List<ToTheProfiles> TO_THE_PROFILES = List.of(
        new ToTheProfiles("blackFlash.gauge.piecesToFull", 12.0, ProfileNumber.GAUGE_PIECES),
        new ToTheProfiles("blackFlash.strike.extraHits", 5.0, ProfileNumber.STRIKE_EXTRA_HITS),
        new ToTheProfiles("blackFlash.zone.damageFactor", 1.2, ProfileNumber.ZONE_DAMAGE_FACTOR),
        new ToTheProfiles("blackFlash.zone.nextFlashRestSeconds", 2.5, ProfileNumber.ZONE_NEXT_FLASH),
        new ToTheProfiles("blackFlash.zone.maxFlashes", 4.0, ProfileNumber.ZONE_MAX_FLASHES));

    private static String defense(FightingStyle style, String key) {
        return "style." + style.id() + ".defense." + key;
    }

    private static List<String> inEveryProfile(String path) {
        return Arrays.stream(BalanceProfile.values()).map(profile -> "profile." + profile.id() + "." + path).toList();
    }

    /** The place of a damage number until Dec 25, and what it is now. */
    static Map<String, DamageKey> places() {
        Map<String, DamageKey> places = new LinkedHashMap<>();
        places.put("reinforcement.fistDamageBonus", DamageKey.FIST_BONUS);
        places.put("reinforcement.fistDamageMultiplier", DamageKey.FIST_MULTIPLIER);
        places.put("focus.chargedHitDamage", DamageKey.WEAPON_ENERGY);
        places.put("weapon.efficiency", DamageKey.WEAPON_SHARE);
        for (FightingStyle style : FightingStyle.values()) {
            places.put("style." + style.id() + ".fistDamage", DamageKey.everyBlow(style));
            places.put("style." + style.id() + ".impactDamage", DamageKey.secondImpact(style));
        }
        places.put("style.todo.splashDamage", DamageKey.LAST_HIT_SPLASH);
        for (SpecialHit hit : SpecialHit.values()) {
            if (!PutAside.is(hit)) {
                places.put("special." + hit.key() + ".damageInPunches", DamageKey.of(hit));
            }
        }
        places.put("special.elbowDamagePerBlock", DamageKey.ELBOW_PER_BLOCK);
        places.put("special.elbowMostDamage", DamageKey.ELBOW_MOST);
        places.put("special.charged.othersShare", DamageKey.WAVE_OTHERS_SHARE);
        return places;
    }

    /** Every old place, with the new ones: a damage number goes into each profile. */
    static Map<String, List<String>> moves() {
        Map<String, List<String>> moves = new LinkedHashMap<>();
        places().forEach((old, key) -> moves.put(old, inEveryProfile(key.path())));
        String section = SorceryConfig.NOT_USED_YET + ".";
        for (ModConfigSpec.ConfigValue<?> value : SorceryConfig.all()) {
            String now = SorceryConfig.keyOf(value);
            if (now.startsWith(section)) {
                moves.put(now.substring(section.length()), List.of(now));
            }
        }
        return moves;
    }

    /** Called from the mod's set-up, before the config is registered. A file that cannot be read is NeoForge's to deal with. */
    public static void bringOver(Path file) {
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            CommentedConfig old = TomlFormat.instance().createParser().parse(file, FileNotFoundAction.READ_NOTHING);
            int moved = bringOver(old);
            if (moved > 0) {
                TomlFormat.instance().createWriter().write(old, file, WritingMode.REPLACE);
                LOGGER.info("{} values of {} moved to their new places", moved, file.getFileName());
            }
        } catch (RuntimeException broken) {
            LOGGER.warn("The values of the old config file {} could not be kept", file, broken);
        }
    }

    /** @return how many values were written anew */
    static int bringOver(Config file) {
        int moved = 0;
        for (Map.Entry<String, List<String>> move : moves().entrySet()) {
            Object value = file.get(move.getKey());
            // What NeoForge does not like at the new place it corrects itself, as it would have at the old one.
            if (value == null || value instanceof Config) {
                continue;
            }
            if (value instanceof Number number && places().containsKey(move.getKey())) {
                // Somebody may have typed 2 for 2.0.
                value = number.doubleValue();
            }
            for (String now : move.getValue()) {
                if (!file.contains(now)) {
                    file.set(now, value);
                    moved++;
                }
            }
        }
        if (file.get(CLOSED_SKILLS) instanceof List<?> closed && CLOSED_BEFORE.contains(closed)) {
            file.set(CLOSED_SKILLS, List.copyOf(SorceryConfig.GUARD.skillsForbidden.getDefault()));
            moved++;
        }
        // A file with the section of the tree is a newer one: a "false" there was meant.
        if (!file.contains("tree")) {
            for (String skill : OFF_BEFORE_THE_TREE) {
                if (Boolean.FALSE.equals(file.get(skill))) {
                    file.set(skill, true);
                    moved++;
                }
            }
        }
        // Before the energy numbers: these write some of the keys that tell an older file from a newer one.
        moved += followTheNewStartValues(file);
        moved += giveToTheProfiles(file);
        return moved + OldEnergyNumbers.bringOver(file);
    }

    /** A number somebody has set himself counts in every profile, as it did before. An old start value is left behind, so the profiles differ as they should. */
    private static int giveToTheProfiles(Config file) {
        int moved = 0;
        for (ToTheProfiles number : TO_THE_PROFILES) {
            if (!(file.get(number.old()) instanceof Number value) || value.doubleValue() == number.before()) {
                continue;
            }
            for (String key : inEveryProfile(number.now().path())) {
                if (!file.contains(key)) {
                    file.set(key, number.now().isWhole() ? (Object) value.intValue() : (Object) value.doubleValue());
                    moved++;
                }
            }
        }
        return moved;
    }

    private static int followTheNewStartValues(Config file) {
        List<OtherStart> untouched = OTHER_START_VALUES.stream()
            .filter(start -> !file.contains(start.cameWithIt()) && file.get(start.key()) instanceof Number number && number.doubleValue() == start.before())
            .toList();
        for (OtherStart start : untouched) {
            SorceryConfig.all().stream().filter(value -> SorceryConfig.keyOf(value).equals(start.key()))
                .forEach(value -> file.set(start.key(), value.getDefault()));
        }
        return untouched.size();
    }
}
