package com.sorcery.epicfightsorcery.combat.flash;

import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.testui.Testers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * A tester's Zone without its conditions (the author, playing, of the test menu: "the zone can be used without conditions", and of
 * the Zone after a Black Flash: "that one is not bad either"). With the switch on he is in the Zone without a Black Flash that
 * landed, it does not end, and the next Black Flash is always ready, so the moves of the Zone come at once.
 * <p>
 * This class keeps only who has the switch on. {@link Zone#tick} does the rest: it opens one for a Sorcerer in battle mode, whatever his step,
 * keeps it ({@link ZoneState#neverEnds}) and fills his gauge as soon as the picture of a Black Flash moves again. A special still has to be
 * strengthened to be one. With the Zone switched off there is none.
 */
public final class ZoneForTest {
    private ZoneForTest() {}

    /** Testers whose Zone needs no Black Flash and does not end. */
    private static final Testers ON = new Testers();

    /** For {@code dev/testui/TestSwitch} and for the Zone itself. */
    public static boolean isOn(Player player) {
        return ON.has(player);
    }

    /** {@code /sorcery test zoneendless}. */
    public static void toggle(ServerPlayer player) {
        ON.toggle(player);
        FightLog.add(player, isOn(player) ? "The Zone for a test: without a Black Flash and without an end" : "The Zone for a test: off", "");
    }
}
