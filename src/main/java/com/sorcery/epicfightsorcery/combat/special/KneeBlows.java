package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.dev.testui.Testers;
import net.minecraft.server.level.ServerPlayer;

/**
 * What the Brawler's Rising Knee becomes with Focus. The author (Dec 27): the knee goes on with a series, so it is to be followed by three quick blows
 * that keep the enemy there ({@link BrawlerForms.ThreeBlows}). Before that light blows did not break him off until the series was over
 * ({@link BrawlerForms.StaysSteady}); the test menu brings that back.
 */
public final class KneeBlows {
    private KneeBlows() {}

    private static final Testers OFF_FOR_TEST = new Testers();

    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.has(player);
    }

    public static void toggleForTest(ServerPlayer player) {
        OFF_FOR_TEST.toggle(player);
    }
}
