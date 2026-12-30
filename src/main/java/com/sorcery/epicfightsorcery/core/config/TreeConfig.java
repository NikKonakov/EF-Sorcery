package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.progress.tree.PointWell;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The skill tree: its points and what a change of mind costs. Section {@code tree}.
 * Read a value as {@code SorceryConfig.TREE.name.get()}, only while a world is running.
 */
public final class TreeConfig {
    /** The numbers of a fresh config file, for the test of the rules and the start values here. */
    private static final Map<StyleStep, Integer> POINTS = new EnumMap<>(Map.of(StyleStep.LAG, 1, StyleStep.ECHO, 3, StyleStep.RHYTHM, 5,
        StyleStep.MASTERY, 8, StyleStep.BLACK_FLASH, 10));

    private final Map<StyleStep, ModConfigSpec.IntValue> points = new EnumMap<>(StyleStep.class);
    public final ModConfigSpec.IntValue pointsBelow;
    public final ModConfigSpec.IntValue levelsPerPoint;
    public final ModConfigSpec.IntValue levelsPerVariation;

    TreeConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();

        builder.comment("The skill tree on the page Tree of the book. A Sorcerer puts the points of his step into the skills he wants.",
            "A skill whose own switch is off in this file takes no point.").push("tree");
        for (StyleStep step : StyleStep.values()) {
            points.put(step, file.track(builder
                .comment("All points a player has at this step of the style ladder, not how many it adds.")
                .defineInRange(pointsKey(step), POINTS.get(step), 0, 100)));
        }
        pointsBelow = file.track(builder
            .comment("How many points a branch needs in its first two tiers before its third, fourth and fifth open. 0 = none.")
            .defineInRange("pointsBelow", 2, 0, 10));
        levelsPerPoint = file.track(builder
            .comment("Levels of experience for each skill a player gives up again. His first reshuffle is free whatever stands here.")
            .defineInRange("levelsPerPoint", 3, 0, 100));
        levelsPerVariation = file.track(builder
            .comment("Levels of experience for each skill he keeps and switches to another variation.")
            .defineInRange("levelsPerVariation", 2, 0, 100));
        builder.pop();
    }

    /** {@code pointsLag}, {@code pointsEcho}, ..., {@code pointsBlackFlash}. */
    static String pointsKey(StyleStep step) {
        StringBuilder key = new StringBuilder("points");
        for (String word : step.id().split("_")) {
            key.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return key.toString();
    }

    /** The numbers as plain values, for {@link PointWell}. The book asks on the client: a server config is sent to everyone who joins. */
    public PointWell.Tuning tuning() {
        return new PointWell.Tuning(Arrays.stream(StyleStep.values()).map(step -> points.get(step).get()).toList(), pointsBelow.get(),
            levelsPerPoint.get(), levelsPerVariation.get());
    }
}
