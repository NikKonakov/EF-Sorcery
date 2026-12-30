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
    public final ModConfigSpec.DoubleValue blindSightHears;
    public final ModConfigSpec.DoubleValue blindSightWindow;
    public final ModConfigSpec.DoubleValue blindSightCounterDamage;
    public final ModConfigSpec.DoubleValue blindSightSees;
    public final ModConfigSpec.DoubleValue overtimeSealedSeconds;
    public final ModConfigSpec.DoubleValue overtimeSealedPower;
    public final ModConfigSpec.DoubleValue overtimeLateSeconds;
    public final ModConfigSpec.DoubleValue overtimePower;
    public final ModConfigSpec.IntValue overtimeCrowd;
    public final ModConfigSpec.DoubleValue overtimeCrowdPrice;
    public final ModConfigSpec.DoubleValue tideDodgeShare;
    public final ModConfigSpec.DoubleValue tideMissLongerSeconds;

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

        begin(file, builder, AncientVow.BLIND_SIGHT, "Blind Sight: he hears who moves near him and answers blows more easily. He does not see far and throws nothing.");
        blindSightHears = file.track(builder
            .comment("Blocks within which whoever moves or draws a bow is seen as a ring of sound, through walls too.")
            .defineInRange("blindSightHears", 16.0, 0.0, 64.0));
        blindSightWindow = file.track(builder
            .comment("How many times as long he has for a parry and for a perfect dodge.")
            .defineInRange("blindSightWindow", 1.35, 0.0, 10.0));
        blindSightCounterDamage = file.track(builder
            .comment("How many times as hard his counters hit.")
            .defineInRange("blindSightCounterDamage", 1.4, 0.0, 10.0));
        blindSightSees = file.track(builder
            .comment("Blocks he sees clearly. Behind them everything fades into a violet haze.")
            .defineInRange("blindSightSees", 20.0, 4.0, 512.0));
        builder.pop();

        begin(file, builder, AncientVow.OVERTIME, "Overtime: he holds back at the start of a fight and is stronger against one enemy alone or late in a long fight.");
        overtimeSealedSeconds = file.track(builder
            .comment("Seconds at the start of every fight in which he holds back.")
            .defineInRange("overtimeSealedSeconds", 15.0, 0.0, 600.0));
        overtimeSealedPower = file.track(builder
            .comment("How many times as much his blows and skills hurt in them.")
            .defineInRange("overtimeSealedPower", 0.7, 0.0, 10.0));
        overtimeLateSeconds = file.track(builder
            .comment("Seconds after which a fight against several enemies counts as long.")
            .defineInRange("overtimeLateSeconds", 45.0, 0.0, 3600.0));
        overtimePower = file.track(builder
            .comment("How many times as much his blows and skills hurt in overtime, press on a guard and give to the gauge of Black Flash.")
            .defineInRange("overtimePower", 1.3, 0.0, 10.0));
        overtimeCrowd = file.track(builder
            .comment("With so many enemies at once his skills cost more.")
            .defineInRange("overtimeCrowd", 3, 1, 100));
        overtimeCrowdPrice = file.track(builder
            .comment("How many times as much they cost then.")
            .defineInRange("overtimeCrowdPrice", 1.25, 0.0, 10.0));
        builder.pop();

        begin(file, builder, AncientVow.CRUSHING_TIDE, "Crushing Tide: he fights in water as on land, and his blows with Focus go through a guard. He is heavy on land.");
        tideDodgeShare = file.track(builder
            .comment("How far his dashes and dodges go, as a share of their usual way.")
            .defineInRange("tideDodgeShare", 0.75, 0.1, 10.0));
        tideMissLongerSeconds = file.track(builder
            .comment("Seconds by which a heavy special that meets nobody holds him longer.")
            .defineInRange("tideMissLongerSeconds", 0.3, 0.0, 10.0));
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
