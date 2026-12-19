package com.sorcery.epicfightsorcery.config;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The tunable numbers of milestone M5 ("World and awakening"), in their own
 * file: {@code config/epicfight_sorcery-world.toml}.
 * <p>
 * The mod-wide config arrives with step 1.5. Until then this small file keeps
 * the M5 numbers out of the code, so balance changes need no rebuild. When
 * step 1.5 lands, move these keys into it and delete this class.
 * <p>
 * Values must be read while a world is running, not during start-up: NeoForge
 * throws if a config value is read before its file was loaded.
 */
public final class SorceryWorldConfig {

    public static final ModConfigSpec SPEC;

    /** How much more health a Cursed mob has than its vanilla twin. 2.0 = double. */
    public static final ModConfigSpec.DoubleValue CURSED_HEALTH_MULTIPLIER;
    /** How much harder a Cursed mob hits than its vanilla twin. */
    public static final ModConfigSpec.DoubleValue CURSED_DAMAGE_MULTIPLIER;
    /** How much faster a Cursed mob moves than its vanilla twin. */
    public static final ModConfigSpec.DoubleValue CURSED_SPEED_MULTIPLIER;
    /** Id of the status effect every Cursed mob carries, or an empty text for none. */
    public static final ModConfigSpec.ConfigValue<String> CURSED_BUFF_EFFECT;
    /** Level of that effect, counted from 0: 0 = level I, 1 = level II. */
    public static final ModConfigSpec.IntValue CURSED_BUFF_AMPLIFIER;

    /** Chance from 0 to 1 that a natural spawn in the open world is cursed. */
    public static final ModConfigSpec.DoubleValue CURSED_CHANCE_WORLD;
    /** The same chance for spawner mobs and for spawns inside the cursed_grounds structures. */
    public static final ModConfigSpec.DoubleValue CURSED_CHANCE_STRUCTURES;

    /** Health limit of the awakening kill as a share of max health. 0.5 = half. */
    public static final ModConfigSpec.DoubleValue AWAKENING_HP_FRACTION;
    /** How much harder a Sorcerer's bare fists hit. 1.25 = 25% more. */
    public static final ModConfigSpec.DoubleValue REINFORCEMENT_FIST_DAMAGE_MULTIPLIER;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Cursed mobs: stronger cursed variants of vanilla mobs.").push("cursedMob");
        CURSED_HEALTH_MULTIPLIER = builder
                .comment("Max health compared with the vanilla mob. 2.0 = double health. First guess, to be tuned in playtests.")
                .defineInRange("healthMultiplier", 2.0, 1.0, 100.0);
        CURSED_DAMAGE_MULTIPLIER = builder
                .comment("Attack damage compared with the vanilla mob. First guess, to be tuned in playtests.")
                .defineInRange("damageMultiplier", 1.5, 1.0, 100.0);
        CURSED_SPEED_MULTIPLIER = builder
                .comment("Movement speed compared with the vanilla mob. First guess, to be tuned in playtests.")
                .defineInRange("speedMultiplier", 1.1, 1.0, 3.0);
        CURSED_BUFF_EFFECT = builder
                .comment("Status effect every Cursed mob carries for its whole life, as an id like minecraft:resistance. Leave empty for no effect.")
                .define("buffEffect", "minecraft:resistance");
        CURSED_BUFF_AMPLIFIER = builder
                .comment("Level of that effect, counted from 0: 0 = level I, 1 = level II.")
                .defineInRange("buffAmplifier", 0, 0, 255);
        CURSED_CHANCE_WORLD = builder
                .comment("Chance (0 to 1) that a zombie, husk, skeleton or spider spawning naturally in the open world is its cursed variant.",
                        "0.005 = 1 in 200. First guess for 'the first one after about 1-2 hours', to be tuned in playtests.")
                .defineInRange("chanceWorld", 0.005, 0.0, 1.0);
        CURSED_CHANCE_STRUCTURES = builder
                .comment("The same chance for mobs from a monster spawner and for natural spawns inside the structures",
                        "of the tag epicfight_sorcery:cursed_grounds (mineshafts by default). First guess, to be tuned in playtests.")
                .defineInRange("chanceStructures", 0.2, 0.0, 1.0);
        builder.pop();

        builder.comment("Awakening: how a Human becomes a Sorcerer.").push("awakening");
        AWAKENING_HP_FRACTION = builder
                .comment("After eating a relic, the awakening kill must happen at or below this share of max health. 0.5 = half.")
                .defineInRange("hpFraction", 0.5, 0.0, 1.0);
        builder.pop();

        builder.comment("Reinforcement: the passive every Sorcerer gets at awakening.").push("reinforcement");
        REINFORCEMENT_FIST_DAMAGE_MULTIPLIER = builder
                .comment("Bare-fist damage of a Sorcerer compared with a Human. 1.25 = 25% more. First guess, to be tuned in playtests.")
                .defineInRange("fistDamageMultiplier", 1.25, 1.0, 100.0);
        builder.pop();

        SPEC = builder.build();
    }

    private SorceryWorldConfig() {
    }

    public static void register(ModContainer modContainer) {
        // COMMON = one file in the config folder, loaded on clients and servers.
        modContainer.registerConfig(ModConfig.Type.COMMON, SPEC, EpicFightSorcery.MOD_ID + "-world.toml");
    }
}
