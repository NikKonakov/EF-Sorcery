package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import java.util.EnumMap;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Ancient Vows: how one is found and kept, and what each gives and takes. Section {@code ancientVows}.
 * Read a value as {@code SorceryConfig.VOWS.name.get()}, only while a world is running.
 */
public final class VowsConfig {
    private final Map<AncientVow, ModConfigSpec.BooleanValue> on = new EnumMap<>(AncientVow.class);

    public final ModConfigSpec.IntValue switchLevels;
    public final ModConfigSpec.BooleanValue deedsOn;
    public final ModConfigSpec.DoubleValue stillCoreReserve;
    public final ModConfigSpec.DoubleValue stillCoreGain;
    public final ModConfigSpec.DoubleValue ashEnergyPerHeart;
    public final ModConfigSpec.DoubleValue ashPower;
    public final ModConfigSpec.DoubleValue ashSeconds;
    public final ModConfigSpec.IntValue weightlessPushes;
    public final ModConfigSpec.DoubleValue weightlessAirDamage;
    public final ModConfigSpec.DoubleValue weightlessPushedFarther;
    public final ModConfigSpec.DoubleValue weightlessGuardCost;

    VowsConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();

        builder.comment("The Ancient Vows. Each is written on a scroll in the structure it belongs to, and a Sorcerer keeps one of those he has found.").push("ancientVows");
        switchLevels = file.track(builder
            .comment("Levels of experience for another vow in the slot. The first vow a player finds goes into it for nothing.")
            .defineInRange("vowSwitchLevels", 5, 0, 100));
        deedsOn = file.track(builder
            .comment("The guardian of a structure drops the scroll for a Sorcerer who kills it and does not know the vow. false = scrolls lie in chests only.")
            .define("vowDeedsOn", true));

        begin(file, builder, AncientVow.STILL_CORE, "Still Core: a deeper reserve and a Focus that waits. A fight fills less.");
        stillCoreReserve = file.track(builder
            .comment("The reserve that comes back by itself out of combat, as a share of the full pool, in place of ce.reserveShare.")
            .defineInRange("stillCoreReserve", 0.7, 0.0, 1.0));
        stillCoreGain = file.track(builder
            .comment("How many times as much cursed energy his hits and the hits he takes give.")
            .defineInRange("stillCoreGain", 0.5, 0.0, 10.0));
        builder.pop();

        begin(file, builder, AncientVow.ASH_AND_BLOOD, "Ash and Blood: a skill is paid with health when the energy is not enough. Food heals nothing in a fight.");
        ashEnergyPerHeart = file.track(builder
            .comment("How much missing cursed energy one heart pays. He never pays his last half heart.")
            .defineInRange("ashEnergyPerHeart", 15.0, 1.0, 1000.0));
        ashPower = file.track(builder
            .comment("How many times as strong his skills hurt for a moment after he has paid with blood.")
            .defineInRange("ashPower", 1.3, 0.0, 10.0));
        ashSeconds = file.track(builder
            .comment("Seconds of that moment. Fire does not harm him in it.")
            .defineInRange("ashSeconds", 3.0, 0.0, 60.0));
        builder.pop();

        begin(file, builder, AncientVow.WEIGHTLESSNESS, "Weightlessness: strong in the air and no harm from a fall. On the ground everything pushes him.");
        weightlessPushes = file.track(builder
            .comment("Pushes off the air that cost nothing, after each jump. Those he has from his skills come after them.")
            .defineInRange("weightlessPushes", 2, 0, 10));
        weightlessAirDamage = file.track(builder
            .comment("How many times as hard his blows and special moves hit while he is in the air.")
            .defineInRange("weightlessAirDamage", 1.35, 0.0, 10.0));
        weightlessPushedFarther = file.track(builder
            .comment("How many times as far he is pushed while he stands on the ground.")
            .defineInRange("weightlessPushedFarther", 1.8, 0.0, 10.0));
        weightlessGuardCost = file.track(builder
            .comment("How many times as much stamina or energy a block costs him.")
            .defineInRange("weightlessGuardCost", 1.5, 0.0, 10.0));
        builder.pop();

        builder.pop();
    }

    /** Opens the section of one vow, with its switch: {@code stillCore.stillCoreOn}. */
    private void begin(ConfigFile file, ModConfigSpec.Builder builder, AncientVow vow, String what) {
        String key = key(vow);
        builder.comment(what).push(key);
        on.put(vow, file.track(builder.comment("false = this vow does nothing, its scroll is not dropped, and nobody can put it into his slot.").define(key + "On", true)));
    }

    /** {@code STILL_CORE} is {@code stillCore} in the file. */
    static String key(AncientVow vow) {
        StringBuilder key = new StringBuilder();
        for (String word : vow.id().split("_")) {
            key.append(key.isEmpty() ? word.charAt(0) : Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return key.toString();
    }

    public boolean isOn(AncientVow vow) {
        return on.get(vow).get();
    }
}
