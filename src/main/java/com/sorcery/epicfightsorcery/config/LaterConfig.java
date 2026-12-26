package com.sorcery.epicfightsorcery.config;

import java.util.List;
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

    // ---- Base's answer stance (special/AnswerStanceRules): the clip of its pose is not in the mod ----
    public final ModConfigSpec.DoubleValue answerStanceWaitSeconds;
    public final ModConfigSpec.DoubleValue answerStanceOpenSeconds;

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

    LaterConfig(ConfigFile file) {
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

        builder.comment("Base raises his forearms and waits for a blow. The clip of that pose is not in the mod, so no key gives it.").push("answerStance");
        answerStanceWaitSeconds = file.track(builder
            .comment("He waits so long for a blow, at most. First guess.")
            .defineInRange("waitSeconds", 1.0, 0.05, 10.0));
        answerStanceOpenSeconds = file.track(builder
            .comment("Nobody struck: so long he stands open after he has lowered his arms. First guess.")
            .defineInRange("openSeconds", 0.5, 0.0, 10.0));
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
            .defineListAllowEmpty("advancements", List.of("minecraft:nether/obtain_blaze_rod"), () -> "minecraft:story/root", ConfigFile::isResourceLocation));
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
            .defineListAllowEmpty("advancements", List.of("minecraft:end/root"), () -> "minecraft:story/root", ConfigFile::isResourceLocation));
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
        builder.pop();
    }
}
