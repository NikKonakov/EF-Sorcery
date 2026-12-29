package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.dev.testui.Testers;
import net.minecraft.server.level.ServerPlayer;

/**
 * After a special that goes on with the series ({@link FollowUps#extendsTheSeries}) the series begins again with its first hit. The author: all of
 * them "have one thing in common: they reset your combo completely. You did one, two, three, the extender, then again one, two, three, four." Every other
 * special sets the count back by itself.
 */
public final class SeriesAnew {
    private SeriesAnew() {}

    /** Testers whose series goes on where it was. */
    private static final Testers GOES_ON_FOR_TEST = new Testers();

    /** For {@code dev/testui/TestSwitch}. */
    public static boolean isOffForTest(ServerPlayer player) {
        return GOES_ON_FOR_TEST.has(player);
    }

    public static void toggleForTest(ServerPlayer player) {
        GOES_ON_FOR_TEST.toggle(player);
    }

    /** Which ordinary hit follows the special, counted from 0. @param without the one that would come without the special */
    static int hitAfter(ServerPlayer player, SpecialMove move, int without) {
        return isOffForTest(player) ? without : SpecialCard.of(move).nextInTheSeries();
    }
}
