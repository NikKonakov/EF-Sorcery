package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.hud.HudPositions;
import com.sorcery.epicfightsorcery.fightlog.FightLogLines;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.testui.TestPanel;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only entry point for the test UI: it registers the panel as a layer of the HUD and the
 * key that opens the move screen. {@code dist = Dist.CLIENT} makes NeoForge load this class
 * only on a game client, so a dedicated server never sees the drawing code.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class TestUiClient {

    public TestUiClient(IEventBus modEventBus) {
        // Mod bus: one-time registration.
        modEventBus.addListener(TestUiClient::registerKeys);
        modEventBus.addListener(TestUiClient::registerGuiLayers);
        // Game bus: things that happen while playing.
        NeoForge.EVENT_BUS.addListener(TestUiClient::onClientTick);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(TestUiKeys.MOVE_HUD);
    }

    private static void registerGuiLayers(RegisterGuiLayersEvent event) {
        // "Above all" draws the panel over the rest of the HUD, so nothing hides a value.
        event.registerAboveAll(
                ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "test_panel"),
                TestPanelHud::render);
        // The fight log: the last lines about hits, impacts, stuns and blocks.
        event.registerAboveAll(
                ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "fight_log"),
                FightLogHud::render);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        // What a tester arranged on the move screen counts only while debug mode is on: with it
        // off, the bars and the combat label are where and as large as in a normal game.
        if (minecraft.player == null) {
            // No world: the next one may be a server on which this player has no debug mode.
            HudPositions.setApplied(false);
            // The fight log's lines belong to the world that was left.
            FightLogLines.ON_THIS_CLIENT.clear();
        } else {
            TestPanel.Snapshot panel = minecraft.player.getData(SorceryAttachments.CLIENT_TEST_PANEL);
            if (panel.on()) {
                HudPositions.setApplied(true);
            } else if (panel != TestPanel.Snapshot.OFF) {
                // "!=" on purpose. A packet that says "off" arrives as an object of its own.
                // The shared OFF is what a new player entity holds before its first packet,
                // after a respawn or a portal: then the last answer stands, or the moved bars
                // would jump to their usual place for a moment.
                HudPositions.setApplied(false);
            }
        }
        // consumeClick() is true once for every press since the last tick.
        while (TestUiKeys.MOVE_HUD.consumeClick()) {
            if (minecraft.screen != null || minecraft.player == null) {
                continue;
            }
            if (TestPanelHud.isOn(minecraft)) {
                minecraft.setScreen(new HudMoveScreen());
            } else if (!FMLEnvironment.production) {
                // The test UI belongs to debug mode. "true" puts the line above the hotbar instead of into the chat.
                // Only in the development run: a player of the built jar cannot use the command the
                // line names, so for them the key does nothing at all.
                minecraft.player.displayClientMessage(Component.translatable("message.epicfight_sorcery.move_hud_needs_debug"), true);
            }
        }
    }
}
