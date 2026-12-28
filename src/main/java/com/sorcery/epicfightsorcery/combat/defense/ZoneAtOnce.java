package com.sorcery.epicfightsorcery.combat.defense;

import com.sorcery.epicfightsorcery.dev.testui.Testers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * A tester's way to the Zone out of the block without its conditions (the author, playing: in the test menu "the zone can be used without
 * conditions: you press the right mouse button, the block, and you can use the zone, only in test mode, as an option of its own").
 * With the switch on, the special key is the Zone for as long as the guard is up: no blow has to be stopped first, and the Zone does
 * not rest. With the skill key it is the Outburst, which takes the Zone's place, so that one comes without a blow too.
 * <p>
 * What stays: the guard has to be up, he stands on the ground, and after a parry the key is still the counter. The Punish, the
 * other answer out of a block, still needs its blow.
 */
public final class ZoneAtOnce {
    private ZoneAtOnce() {}

    /** Testers for whom the block gives the Zone at once. */
    private static final Testers ON_FOR_TEST = new Testers();

    /**
     * Tunes for how long his client is told that the key is the Zone. The server says it again when that time is over, so it is one
     * message a second and not one in every tick. Not longer: a click in the block takes the sign from his screen until the next one.
     */
    private static final int TOLD_FOR_TICKS = 20;

    /** For {@code dev/testui/TestSwitch}. */
    public static boolean isOnForTest(Player player) {
        return ON_FOR_TEST.has(player);
    }

    /** {@code /sorcery test zonenow}. A rest that runs is over with it, or his screen would still show that rest. */
    public static void toggleForTest(ServerPlayer player) {
        ON_FOR_TEST.toggle(player);
        if (isOnForTest(player)) {
            StyleDefense.endZoneRest(player);
        }
    }

    /**
     * For how many ticks from this one his screen may say that the special key is the Zone. All ticks of one stretch end at the same
     * moment, so what the client is told changes only from one stretch to the next.
     */
    static int shownTicks(long now) {
        return TOLD_FOR_TICKS - (int) Math.floorMod(now, (long) TOLD_FOR_TICKS);
    }
}
