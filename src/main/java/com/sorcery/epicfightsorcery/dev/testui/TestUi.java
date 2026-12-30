package com.sorcery.epicfightsorcery.dev.testui;

import com.sorcery.epicfightsorcery.combat.special.SpecialForms;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Debug mode and the server side of the test UI.
 * <p>
 * <b>Debug mode</b> (the player reads "test mode") is one switch per player: {@code /sorcery test}. It starts on in the
 * development run and off in a built jar ({@link TestUiRules#startsOn}), where the command is not
 * registered and the test UI never shows ({@link TestUiRules#shows}). While it is on, the server
 * sends that player the rows of the test panel a few times a second, and the client draws them
 * ({@code client/testui}).
 * <p>
 * Debug mode also lifts the limits of a real fight, so that a tester's progress counts in
 * creative and with every mob. That is the one rule of the mod that
 * asks this package, in one place: {@code combat/rules/CombatTracker.debugLifts}. The meters that never
 * run out ({@link Endless}) change values and ask nothing of a rule.
 * <p>
 * Apart from that the test UI stands apart from the game a player gets. It only reads: the sources
 * registered in {@link TestPanelSources} ask the mod's own classes for their values. For a player
 * with debug mode off no row is built
 * and no packet is sent; all that runs here is the one check in {@link #onPlayerTick}.
 * <p>
 * Three things the panel shows are remembered by the features themselves, for every player,
 * because no other rule may ask whether debug mode is on: the last hit given and the last hit
 * taken ({@code energy/focus/HitReport}) and the last block ({@code combat/guard/GuardDebug}). Each is one
 * small record per player, replaced by the next one.
 */
public final class TestUi {
    private TestUi() {}

    /** Called once from the mod constructor. */
    public static void init() {
        NeoForge.EVENT_BUS.addListener(TestUi::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(TestUi::onChangedDimension);
        Endless.init();
        KeptSwitches.init();
        RestsOffForTest.init();
        CoreTestPanelRows.register();
    }

    /** Called from {@code core/network/SorceryPayloads}. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToClient(TestPanelPayload.TYPE, TestPanelPayload.STREAM_CODEC, TestUi::handlePanel);
    }

    /**
     * Whether debug mode is on for this player. A player who never switched it has the starting
     * value and nothing saved, so the mod writes nothing into the save files of ordinary players.
     */
    public static boolean isOn(ServerPlayer player) {
        return player.hasData(SorceryAttachments.DEBUG_MODE)
            ? player.getData(SorceryAttachments.DEBUG_MODE)
            : TestUiRules.startsOn(FMLEnvironment.production);
    }

    /**
     * Switches debug mode for this player. The choice is saved with the player and survives death. Off means
     * a player like every other: with it every switch for testing is as usual again.
     */
    public static void setOn(ServerPlayer player, boolean on) {
        if (!on) {
            resetSwitches(player);
        }
        player.setData(SorceryAttachments.DEBUG_MODE, on);
    }

    /** Every switch for testing is as usual again for this player, and none is kept for his next world ({@link KeptSwitches}). */
    public static void resetSwitches(ServerPlayer player) {
        for (TestSwitch each : TestSwitch.values()) {
            if (each.isChanged(player)) {
                each.flip(player);
            }
        }
        SpecialForms.allBack(player);
        KeptSwitches.forget(player);
    }

    /** True when debug mode works for this player right now (the panel, the fight log, no limits on a real fight): switched on, and not in a built jar. */
    public static boolean shows(ServerPlayer player) {
        // The switch is asked first: for a player with debug mode off this is all that runs.
        return isOn(player)
            && TestUiRules.shows(true, FMLEnvironment.production);
    }

    /** Server, every tick of every player: send the panel's rows when they are due, or "off" once. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        boolean clientHasIt = player.hasData(SorceryAttachments.TEST_PANEL_SENT) && player.getData(SorceryAttachments.TEST_PANEL_SENT);
        if (!shows(player)) {
            if (clientHasIt) {
                // Switched off: the client is told once to stop drawing.
                PacketDistributor.sendToPlayer(player, new TestPanelPayload(TestPanel.Snapshot.OFF));
                player.setData(SorceryAttachments.TEST_PANEL_SENT, false);
            }
            return;
        }
        Endless.fill(player);
        EnemyWatch.tick(player);
        if (TestUiRules.sendsNow(player.tickCount, clientHasIt)) {
            KeptSwitches.remember(player);
            PacketDistributor.sendToPlayer(player, new TestPanelPayload(TestPanelSources.snapshot(player)));
            if (!clientHasIt) {
                player.setData(SorceryAttachments.TEST_PANEL_SENT, true);
            }
        }
    }

    /**
     * After a portal the client has a new player object, whose panel starts empty, while the
     * server's player is the same one. Forgetting that the rows were sent makes the next tick
     * send them at once, so the panel does not blink off until the next regular send.
     */
    private static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.setData(SorceryAttachments.TEST_PANEL_SENT, false);
        }
    }

    /**
     * Runs on the client, on the main thread, when the panel's rows arrive: they are kept on the
     * local player, where the drawing code finds them.
     * <p>
     * This method uses no client-only class, so it is safe to load on a dedicated server, where
     * it is registered but never called.
     */
    private static void handlePanel(TestPanelPayload payload, IPayloadContext context) {
        context.player().setData(SorceryAttachments.CLIENT_TEST_PANEL, payload.snapshot());
    }
}
