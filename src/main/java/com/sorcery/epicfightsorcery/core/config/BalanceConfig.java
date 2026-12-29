package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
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
    /**
     * The numbers of every profile, in the order of {@link BalanceProfile#values()}: one config
     * section each. Read them through {@link #profileNumbers}.
     */
    private final Map<BalanceProfile, ProfileKeys> profileKeys = new EnumMap<>(BalanceProfile.class);

    /** The config values of one profile that are no damage of a blow. */
    private record ProfileKeys(ModConfigSpec.DoubleValue secondImpactPunchFactor, ModConfigSpec.DoubleValue timedHitEnergyFactor,
                               ModConfigSpec.IntValue extraFocusCells, ModConfigSpec.DoubleValue focusGainFactor,
                               ModConfigSpec.DoubleValue ceGainOnHitDealt, ModConfigSpec.DoubleValue ceGainOnHitTaken) {}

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
            "steps: what a cell of the Focus is worth. economy: how many cells there are and how fast they fill.",
            "How many cells each step has by itself is in the section steps of this file, beside the profiles.",
            "damage: the damage of every blow, for each fighting style. A change counts from the next hit.",
            "All of these are calculated first guesses; nobody has measured them in game.").translation(ConfigFile.MENU_NAME + "profiles").push("profile");
        for (BalanceProfile profile : BalanceProfile.values()) {
            BalanceProfile.Numbers defaults = profile.defaults();
            builder.push(profile.id());
            builder.comment("What the energy of one cell of the Focus is worth, counted in plain punches.").push("steps");
            ModConfigSpec.DoubleValue secondImpact = file.track(builder
                .comment("The second impact of one cell: 1.0 = as much as the punch itself, before armor and the fighting style.")
                .defineInRange("secondImpactPunchFactor", asWritten(defaults.secondImpactPunchFactor()), 0.0, 20.0));
            ModConfigSpec.DoubleValue timedHit = file.track(builder
                .comment("The same cell in a timed hit, where the energy comes at once.")
                .defineInRange("timedHitEnergyFactor", asWritten(defaults.timedHitEnergyFactor()), 0.0, 20.0));
            builder.pop();
            builder.comment("How much the Focus holds and how fast fighting fills it.").push("economy");
            ModConfigSpec.IntValue extraCells = file.track(builder
                .comment("Cells the Focus has on top of steps.focusCells<Step>. The sum is kept between 1 and 8.")
                .defineInRange("extraFocusCells", defaults.extraFocusCells(), -8, 8));
            ModConfigSpec.DoubleValue gain = file.track(builder
                .comment("What every gain of the section focus.gain is multiplied by. 1.0 = as written there.")
                .defineInRange("focusGainFactor", asWritten(defaults.focusGainFactor()), 0.0, 20.0));
            builder.pop();
            profileKeys.put(profile, new ProfileKeys(secondImpact, timedHit, extraCells, gain,
                file.track(builder.comment("Cursed energy gained per point of damage a melee hit deals.")
                    .defineInRange("ceGainOnHitDealt", asWritten(defaults.ceGainOnHitDealt()), 0.0, 1000.0)),
                file.track(builder.comment("Cursed energy gained per point of damage taken. Keep it below ceGainOnHitDealt.")
                    .defineInRange("ceGainOnHitTaken", asWritten(defaults.ceGainOnHitTaken()), 0.0, 1000.0))));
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
     * The numbers of one profile as the config has them right now. Call it only while a world
     * is running.
     */
    public BalanceProfile.Numbers profileNumbers(BalanceProfile profile) {
        ProfileKeys keys = profileKeys.get(profile);
        return new BalanceProfile.Numbers(
            keys.secondImpactPunchFactor().get().floatValue(),
            keys.timedHitEnergyFactor().get().floatValue(),
            keys.extraFocusCells().get(),
            keys.focusGainFactor().get().floatValue(),
            keys.ceGainOnHitDealt().get().floatValue(),
            keys.ceGainOnHitTaken().get().floatValue());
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

    /** What one plain punch of this style takes from somebody without armor: a bare hand counts as 1 before the numbers of the profile. */
    public float plainPunch(FightingStyle style) {
        return plainPunch() * damage(DamageKey.everyBlow(style));
    }

    /** The same before the fighting style: what the energy of the Focus is counted in, because the second impact has a number of its own for each style. */
    public float plainPunch() {
        return (1.0F + damage(DamageKey.FIST_BONUS)) * damage(DamageKey.FIST_MULTIPLIER);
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

    /** 1.65F widened to a double is 1.649999976. The file shall say 1.65, as the profile does. */
    private static double asWritten(float number) {
        return Double.parseDouble(Float.toString(number));
    }
}
