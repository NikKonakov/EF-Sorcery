package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Which balance profile the world uses, and the numbers of each: the energy, and the damage of every blow. Sections {@code balance}
 * and {@code profile} of the file.
 * Read a value as {@code SorceryConfig.BALANCE.name.get()}, only while a world is running.
 */
public final class BalanceConfig {
    // ---- balance ----
    public final ModConfigSpec.EnumValue<BalanceProfile> inUse;
    /** The numbers of every profile that are no damage. The list of them is {@link ProfileNumber}; read one through {@link #number}. */
    private final Map<BalanceProfile, Map<ProfileNumber, ModConfigSpec.ConfigValue<? extends Number>>> numbers = new EnumMap<>(BalanceProfile.class);

    /**
     * The damage of every blow, for each profile on its own. The list of them is {@link DamageKey};
     * read one through {@link #damage(DamageKey)}.
     */
    private final Map<BalanceProfile, Map<DamageKey, ModConfigSpec.DoubleValue>> damages = new EnumMap<>(BalanceProfile.class);

    BalanceConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();

        builder.push("balance");
        inUse = file.track(builder
            .comment("Which set of balance values the whole world uses: BALANCED (the default) or CANON (close to the anime:",
                "the energy hits harder and comes back faster). The numbers of each, all damage too, are in the section 'profile' below.",
                "Change it in game with /sorcery config. A value from an older file, such as PVE,",
                "is replaced by BALANCED when the file is read.")
            .defineEnum("profile", BalanceProfile.BALANCED));
        builder.pop();

        builder.comment("The numbers of each balance profile. Only the profile named by balance.profile is used.",
            "steps: what a punch is worth at each step, and a cell of the Focus. economy: how much energy there is, how fast it comes and what it buys.",
            "blackFlash: how soon Black Flash comes and what it does. combat: what the rules of a fight are.",
            "How many cells each step has by itself is in the section steps of this file, beside the profiles.",
            "damage: the damage of every blow, for each fighting style. A change counts from the next hit.",
            "All of these are calculated first guesses; nobody has measured them in game.").translation(ConfigFile.MENU_NAME + "profiles").push("profile");
        for (BalanceProfile profile : BalanceProfile.values()) {
            builder.push(profile.id());
            numbers(file, profile);
            damage(file, profile);
            builder.pop();
        }
        builder.pop();
    }

    /** The balance profile the world uses right now ({@code balance.profile}). Call it only while a world is running. */
    public BalanceProfile profile() {
        return inUse.get();
    }

    /**
     * One number of the profile in use, as the config has it right now: a change in the menu or another profile counts at
     * once. Call it only while a world is running.
     */
    public float number(ProfileNumber number) {
        return number(profile(), number).floatValue();
    }

    /**
     * The setting behind a number of the profile in use, for a tester who changes it while he plays. Not for a whole number.
     * With no world running no profile is in use; then it is the one of Balanced, whose name and limits are the same.
     */
    public ModConfigSpec.DoubleValue setting(ProfileNumber number) {
        BalanceProfile profile = SorceryConfig.SPEC.isLoaded() ? profile() : BalanceProfile.BALANCED;
        return (ModConfigSpec.DoubleValue) numbers.get(profile).get(number);
    }

    /** So many seconds of rest of a special or of a skill of cursed energy, in the profile in use. */
    public double rest(double seconds) {
        return seconds * number(ProfileNumber.COOLDOWN);
    }

    /** A moment a player has to hit, a parry for example, so many seconds long: how long it is in the profile in use. */
    public double timingWindow(double seconds) {
        return seconds * number(ProfileNumber.TIMING_WINDOW);
    }

    private Number number(BalanceProfile profile, ProfileNumber number) {
        return numbers.get(profile).get(number).get();
    }

    /**
     * The numbers of one profile the rules of the Focus take together, as the config has them right now. Call it only while a
     * world is running.
     */
    public BalanceProfile.Numbers profileNumbers(BalanceProfile profile) {
        return BalanceProfile.Numbers.of(number -> number(profile, number).doubleValue());
    }

    /** The numbers of the profile in use. Call it only while a world is running. */
    public BalanceProfile.Numbers numbers() {
        return profileNumbers(profile());
    }

    /**
     * One damage number of the profile in use, as the config has it right now: a change in the menu or another profile
     * counts from the next hit. Call it only while a world is running.
     */
    public float damage(DamageKey key) {
        return damages.get(profile()).get(key).get().floatValue();
    }

    /**
     * Makes another profile the one in use, at once and for everyone: the next hit already
     * uses its numbers. The choice is not written to the config file; {@link #saveProfile} does that.
     */
    public void useProfile(BalanceProfile profile) {
        inUse.set(profile);
    }

    /** Writes the profile in use to the config file, so it is still in use after a restart. */
    public void saveProfile() {
        inUse.save();
    }

    /** The damage of a special move's blow, as a multiplier of a plain punch. */
    public float damage(SpecialHit hit) {
        DamageKey key = DamageKey.of(hit);
        return key == null ? (float) hit.defaultDamage() : damage(key);
    }

    /**
     * What one plain punch of this style takes from somebody without armor at this step of the style ladder: a bare hand counts
     * as 1 before the numbers of the profile.
     */
    public float plainPunch(FightingStyle style, StyleStep step) {
        return plainPunches().at(step) * damage(DamageKey.everyBlow(style));
    }

    /**
     * The same before the fighting style, for every step: what the energy of the Focus is counted in, because the second impact
     * has a number of its own for each style.
     */
    public StagePunches plainPunches() {
        float whole = (1.0F + damage(DamageKey.FIST_BONUS)) * damage(DamageKey.FIST_MULTIPLIER);
        return StagePunches.of(step -> whole * punchFactor(step));
    }

    /** What every blow of the bare hands is multiplied by at this step of the style ladder. */
    public float punchFactor(StyleStep step) {
        return number(ProfileNumber.punchAt(step));
    }

    /** Defines what one profile has beside its damage: a section for each {@link ProfileNumber.Section}, and the numbers beside them. */
    private void numbers(ConfigFile file, BalanceProfile profile) {
        ModConfigSpec.Builder builder = file.builder();
        Map<ProfileNumber, ModConfigSpec.ConfigValue<? extends Number>> values = new EnumMap<>(ProfileNumber.class);
        for (ProfileNumber.Section section : ProfileNumber.Section.values()) {
            boolean ownSection = !section.path().isEmpty();
            if (ownSection) {
                builder.comment(section.comment());
                section.menuName().ifPresent(name -> builder.translation(ConfigFile.MENU_NAME + name));
                builder.push(section.path());
            }
            for (ProfileNumber number : section.numbers()) {
                double start = profile.number(number);
                builder.comment(number.comment());
                // A value with a decimal point and one without are two kinds for NeoForge, and an old file has the cells as a whole number.
                values.put(number, number.isWhole()
                    ? file.track(builder.defineInRange(number.key(), (int) start, (int) number.least(), (int) number.most()))
                    : file.track(builder.defineInRange(number.key(), start, number.least(), number.most())));
            }
            if (ownSection) {
                builder.pop();
            }
        }
        numbers.put(profile, values);
    }

    /**
     * Defines the section "damage" of one profile: what all styles share, then a part for each style. Only the static
     * block above calls it. The start values come from {@link BalanceProfile#damage}.
     */
    private void damage(ConfigFile file, BalanceProfile profile) {
        ModConfigSpec.Builder builder = file.builder();
        Map<DamageKey, ModConfigSpec.DoubleValue> values = new LinkedHashMap<>();
        builder.comment("The damage of every blow in this profile. First what all styles share, then a part for each fighting style.",
            "The hits and specials count in plain punches: 1.0 = one plain punch. What one is worth is in the part for all styles.").push("damage");
        damage(file, profile, Optional.empty(), values);
        for (FightingStyle style : FightingStyle.values()) {
            damage(file, profile, Optional.of(style), values);
        }
        builder.pop();
        damages.put(profile, values);
    }

    private void damage(ConfigFile file, BalanceProfile profile, Optional<FightingStyle> style,
                               Map<DamageKey, ModConfigSpec.DoubleValue> values) {
        ModConfigSpec.Builder builder = file.builder();
        builder.comment(style.isPresent() ? "The damage of every hit and every special of this style, and of its second impact."
            : "What all styles share: one plain punch, and the energy in a weapon.");
        if (style.filter(FightingStyle.DIVERGENT::equals).isPresent()) {
            // The section's own word is the name of the technique as well, and the menu would show that.
            builder.translation(ConfigFile.MENU_NAME + "baseStyle");
        }
        builder.push(DamageKey.sectionOf(style));
        for (DamageKey key : DamageKey.inSection(style)) {
            values.put(key, file.track(builder.comment(key.comment(profile)).defineInRange(key.name(), profile.damage(key), key.least(), key.most())));
        }
        builder.pop();
    }
}
