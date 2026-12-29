package com.sorcery.epicfightsorcery.core.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * What nothing reads yet: numbers of features that are not built. The last section of the file, {@link SorceryConfig#NOT_USED_YET}.
 * Whoever builds one of them moves its lines to where it belongs.
 * Read a value as {@code SorceryConfig.LATER.name.get()}, only while a world is running.
 */
public final class LaterConfig {
    public final ModConfigSpec.DoubleValue rushFeatWindowSeconds;
    public final ModConfigSpec.IntValue rushFeatMinEnemies;

    // ---- technique system ----
    public final ModConfigSpec.IntValue techniquePointBudget;

    LaterConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();

        builder.comment("Numbers of things that are planned and not built. Nothing here changes the game yet.",
            "Each part keeps the name it will have when its feature is there.").push(SorceryConfig.NOT_USED_YET);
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

        builder.push("technique");
        techniquePointBudget = file.track(builder
            .comment("Total of the seven stat letters of a technique (E = 1 up to S = 6).")
            .defineInRange("pointBudget", 21, 7, 42));
        builder.pop();
        builder.pop();
    }
}
