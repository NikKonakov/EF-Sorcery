package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.ui.HudBox;
import com.sorcery.epicfightsorcery.client.ui.HudSpots;
import com.sorcery.epicfightsorcery.client.ui.UiBuilder;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import com.sorcery.epicfightsorcery.fightlog.FightLogLines;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only entry point for the test UI: it registers the panel and the fight log as layers of
 * the HUD and as movable parts of the interface. {@code dist = Dist.CLIENT} makes NeoForge load this class
 * only on a game client, so a dedicated server never sees the drawing code.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class TestUiClient {

    public TestUiClient(IEventBus modEventBus) {
        registerMovableParts();
        // Mod bus: one-time registration.
        modEventBus.addListener(TestUiClient::registerGuiLayers);
        // Game bus: things that happen while playing.
        NeoForge.EVENT_BUS.addListener(TestUiClient::onClientTick);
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

    /**
     * The panel and the fight log draw and place themselves, as they did before there was
     * {@link UiBuilder}. Registered here, they are on the arranging screen with the same buttons
     * as every other element, but only in debug mode.
     */
    private static void registerMovableParts() {
        UiBuilder.element(HudSpots.PANEL)
                .name("ui.epicfight_sorcery.panel")
                .about("ui.epicfight_sorcery.panel.about")
                .testPart(() -> TestPanelHud.isOn(Minecraft.getInstance()))
                .hasShortView()
                .placesItself(new UiBuilder.OwnPlacement() {
                    @Override
                    public HudBox box(UiSize screen) {
                        return TestPanelHud.box(Minecraft.getInstance(), screen.width(), screen.height());
                    }

                    @Override
                    public float size(UiSize screen) {
                        return TestPanelHud.size(Minecraft.getInstance(), screen.width(), screen.height());
                    }
                })
                .register();
        // The fight log has a fixed shape, so it has a frame on the screen also while it has no lines.
        UiBuilder.element(HudSpots.LOG)
                .name("ui.epicfight_sorcery.log")
                .about("ui.epicfight_sorcery.log.about")
                .testPart(() -> TestPanelHud.isOn(Minecraft.getInstance()))
                .placesItself(new UiBuilder.OwnPlacement() {
                    @Override
                    public HudBox box(UiSize screen) {
                        return FightLogHud.box(screen.width(), screen.height());
                    }

                    @Override
                    public float size(UiSize screen) {
                        return FightLogHud.size(screen.width(), screen.height());
                    }
                })
                .register();
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().player == null) {
            // No world: the fight log's lines belong to the world that was left.
            FightLogLines.ON_THIS_CLIENT.clear();
        }
    }
}
