package com.sorcery.epicfightsorcery.testui;

import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.hint.LastWords;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.special.SpecialCharge;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;

/**
 * The switches for testing that the server keeps for a player. Each has a button in the window
 * "Test tools" on F7 ({@code client/testui/TestTools}).
 * <p>
 * <b>A new switch is one value here and one button there, never a new command</b> (the author's ask of
 * 2026-12-25). The feature keeps the switch itself, starts with it off, and does not ask this class.
 * The values travel as their place in the list, so a new one goes to the end.
 */
public enum TestSwitch {

    /** The book shows the goal of every step of the style ladder (plan decision 4.8). A normal client is told the next goal only. */
    ALL_GOALS(player -> player.getData(SorceryAttachments.SHOW_ALL_STYLE_GOALS), player -> {
        player.setData(SorceryAttachments.SHOW_ALL_STYLE_GOALS, !player.getData(SorceryAttachments.SHOW_ALL_STYLE_GOALS));
        // The book reads the flag from the player data's packet, so send that packet again.
        SorceryPlayers.syncToAll(player);
    }),
    /** Every Cursed mob the player kills says a line. */
    VOICES(LastWords::isAlways, LastWords::toggleAlways),
    /** Todo's blows on the floor count as charged, at no price. */
    CHARGED(SpecialCharge::isCharged, SpecialCharge::toggleForTest),
    /** The window "Enemy status" says what the enemy the player fights does right now, and whether he is stunned ({@link EnemyWatch}). */
    ENEMY_STATUS(player -> player.getData(SorceryAttachments.ENEMY_STATUS),
        player -> player.setData(SorceryAttachments.ENEMY_STATUS, !player.getData(SorceryAttachments.ENEMY_STATUS)));

    private final Predicate<ServerPlayer> state;
    private final Consumer<ServerPlayer> toggle;

    TestSwitch(Predicate<ServerPlayer> state, Consumer<ServerPlayer> toggle) {
        this.state = state;
        this.toggle = toggle;
    }

    public boolean isOn(ServerPlayer player) {
        return this.state.test(player);
    }

    /** Switches it for this player. @return whether it is on now */
    public boolean flip(ServerPlayer player) {
        this.toggle.accept(player);
        return this.isOn(player);
    }

    /** All switches of a player in one number, one bit for each: the client lights its buttons by it. */
    static int allOf(ServerPlayer player) {
        int bits = 0;
        for (TestSwitch each : values()) {
            if (each.isOn(player)) {
                bits |= each.bit();
            }
        }
        return bits;
    }

    /** Whether it is on in what the server sent last. */
    public boolean isOnIn(TestPanel.Snapshot snapshot) {
        return (snapshot.switches() & this.bit()) != 0;
    }

    private int bit() {
        return 1 << this.ordinal();
    }
}
