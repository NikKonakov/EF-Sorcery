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
