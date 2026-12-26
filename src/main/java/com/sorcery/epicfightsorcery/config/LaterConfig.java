package com.sorcery.epicfightsorcery.config;

import com.sorcery.epicfightsorcery.hitstop.HitKind;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * What nothing reads yet: numbers of features that are not built. The last section of the file, {@link SorceryConfig#NOT_USED_YET}.
 * Whoever builds one of them moves its lines to where it belongs.
 * Read a value as {@code SorceryConfig.LATER.name.get()}, only while a world is running.
 */
public final class LaterConfig {
    // ---- CE Guard (step 6.1; not in the design doc's key list yet) ----
    public final ModConfigSpec.DoubleValue guardStaminaPerFullFocus;
    public final ModConfigSpec.DoubleValue rushFeatWindowSeconds;
    public final ModConfigSpec.IntValue rushFeatMinEnemies;

    // ---- flow ----
    public final ModConfigSpec.DoubleValue flowLossPerHpFraction;
    public final ModConfigSpec.DoubleValue flowDodgeGain;
    public final ModConfigSpec.DoubleValue flowGraceSeconds;
    public final ModConfigSpec.DoubleValue flowDecayPerSecond;

    // ---- zone ----
    public final ModConfigSpec.DoubleValue zoneBaseSeconds;
    public final ModConfigSpec.DoubleValue zoneChainSeconds;
    public final ModConfigSpec.IntValue zoneMaxChains;
    public final ModConfigSpec.DoubleValue zoneRingWindowSeconds;

    // ---- technique ladder gates ----
    public final ModConfigSpec.IntValue ladderControlSparkKills;
    public final ModConfigSpec.IntValue ladderControlCombatMinutes;
    public final ModConfigSpec.ConfigValue<List<? extends String>> ladderMasteryAdvancements;
    public final ModConfigSpec.BooleanValue ladderMasteryCursedMobKill;
    public final ModConfigSpec.IntValue ladderMasteryCombatMinutes;
    public final ModConfigSpec.ConfigValue<List<? extends String>> ladderMaximumAdvancements;
    public final ModConfigSpec.IntValue ladderMaximumCombatMinutes;

    // ---- technique system ----
    public final ModConfigSpec.IntValue techniquePointBudget;

    LaterConfig(ConfigFile file, HitStopConfig hitStop) {
        ModConfigSpec.Builder builder = file.builder();

        builder.comment("Numbers of things that are planned and not built. Nothing here changes the game yet.",
            "Each part keeps the name it will have when its feature is there.").push(SorceryConfig.NOT_USED_YET);
        builder.comment("CE Guard: the Focus pays the stamina a block costs. Every style has a price of its own for a block since Dec 25.").push("guard");
        guardStaminaPerFullFocus = file.track(builder
            .comment("Stamina a full Focus can pay for. A player has 15 stamina by default, so 3.0 is a fifth of the bar.",
                "0 switches CE Guard's payment off. Playtest value: first guess.")
            .defineInRange("staminaPerFullFocus", 3.0, 0.0, 1000.0));
        builder.pop();
        builder.push("rush");
        builder.push("feat");
        rushFeatWindowSeconds = file.track(builder
            .comment("CE Rush feat: seconds after a dodge in which the hit must land.")
            .defineInRange("windowSeconds", 1.0, 0.05, 60.0));
        rushFeatMinEnemies = file.track(builder
            .comment("CE Rush feat: how many enemies must be near.")
            .defineInRange("minEnemies", 3, 1, 100));
        builder.pop();
        builder.pop();

        builder.comment("The hidden Flow meter, from 0 to 1. A full meter allows a Black Flash.").push("flow");
        flowLossPerHpFraction = file.track(builder
            .comment("Flow lost per share of max health taken in one hit. 1.8 means a hit worth a third of your health costs 60%.")
            .defineInRange("lossPerHpFraction", 1.8, 0.0, 100.0));
        flowDodgeGain = file.track(builder
            .comment("Flow gained by an Epic Fight dodge.")
            .defineInRange("dodgeGain", 0.05, 0.0, 1.0));
        flowGraceSeconds = file.track(builder
            .comment("Seconds without a hit before Flow starts to drain.")
            .defineInRange("graceSeconds", 3.0, 0.0, 600.0));
        flowDecayPerSecond = file.track(builder
            .comment("Flow drained per second after the grace time.")
            .defineInRange("decayPerSecond", 0.05, 0.0, 1.0));
        builder.pop();

        builder.comment("The Zone after a Black Flash. 7.2 s is 3 bars at 100 BPM, 2.4 s is 1 bar.").push("zone");
        zoneBaseSeconds = file.track(builder
            .comment("Length of the Zone in seconds.")
            .defineInRange("baseSeconds", 7.2, 0.05, 600.0));
        zoneChainSeconds = file.track(builder
            .comment("Seconds each chained Black Flash adds.")
            .defineInRange("chainSeconds", 2.4, 0.0, 600.0));
        zoneMaxChains = file.track(builder
            .comment("How many Black Flashes can be chained in one Zone.")
            .defineInRange("maxChains", 4, 0, 100));
        zoneRingWindowSeconds = file.track(builder
            .comment("How close to the mark a hit must land to chain, in seconds. 0.15 s is 3 game ticks.")
            .defineInRange("ringWindowSeconds", 0.15, 0.05, 5.0));
        builder.pop();
        builder.comment("Gates of the technique ladder (Spark, Control, Mastery, Maximum). The bare hands use the",
            "style ladder, section steps; these are kept for the innate techniques of later releases.").push("ladder");
        builder.push("control");
        ladderControlSparkKills = file.track(builder
            .comment("Control stage of the technique ladder: kills needed, counted at the Spark stage (or the combat minutes below).")
            .defineInRange("sparkKills", 5, 0, 10000));
        ladderControlCombatMinutes = file.track(builder
            .comment("Control stage: minutes of real combat at the Spark stage that also open it.")
            .defineInRange("combatMinutes", 60, 0, 100000));
        builder.pop();
        builder.push("mastery");
        ladderMasteryAdvancements = file.track(builder
            .comment("Mastery stage: advancements the player must have. The default is \"Into Fire\".")
            .defineListAllowEmpty("advancements", List.of("minecraft:nether/obtain_blaze_rod"), () -> "minecraft:story/root", LaterConfig::isResourceLocation));
        ladderMasteryCursedMobKill = file.track(builder
            .comment("Mastery stage: also require that the player has killed any Cursed mob.")
            .define("cursedMobKill", true));
        ladderMasteryCombatMinutes = file.track(builder
            .comment("Mastery stage: minutes of real combat in the Control stage that also open it.")
            .defineInRange("combatMinutes", 60, 0, 100000));
        builder.pop();
        builder.push("maximum");
        ladderMaximumAdvancements = file.track(builder
            .comment("Maximum stage: advancements the player must have. The default is \"The End?\".")
            .defineListAllowEmpty("advancements", List.of("minecraft:end/root"), () -> "minecraft:story/root", LaterConfig::isResourceLocation));
        ladderMaximumCombatMinutes = file.track(builder
            .comment("Maximum stage: minutes of real combat in the Mastery stage that also open it.")
            .defineInRange("combatMinutes", 120, 0, 100000));
        builder.pop();
        builder.pop();

        builder.push("technique");
        techniquePointBudget = file.track(builder
            .comment("Total of the seven stat letters of a technique (E = 1 up to S = 6).")
            .defineInRange("pointBudget", 21, 7, 42));
        builder.pop();
        builder.comment("Hit-stop for hits that do not exist yet.").push("hitStop");
        hitStop.define(file, HitKind.TIMED, "timedSeconds", 0.18, "A hit with the right timing.");
        hitStop.define(file, HitKind.BLACK_FLASH, "blackFlashSeconds", 0.5, "Black Flash.");
        builder.pop();
        builder.pop();
    }

    /** Checks one entry of an advancement list: it must be text that is a valid id like {@code minecraft:end/root}. */
    private static boolean isResourceLocation(Object element) {
        return element instanceof String text && ResourceLocation.tryParse(text) != null;
    }
}
