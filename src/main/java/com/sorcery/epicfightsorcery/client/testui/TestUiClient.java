package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.ui.ButtonGrid;
import com.sorcery.epicfightsorcery.client.ui.HudPositions;
import com.sorcery.epicfightsorcery.client.ui.HudSpots;
import com.sorcery.epicfightsorcery.client.ui.UiBuilder;
import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.core.command.SorceryCommand;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLogLines;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only entry point for the test UI: it declares the test panel, the fight log, the
 * enemy status and the test menu as windows of the interface, which are there only in debug mode, the menu
 * for an operator always. {@code dist = Dist.CLIENT} makes
 * NeoForge load this class only on a game client, so a dedicated server never sees the drawing
 * code.
 * <p>
 * The panel and the log step aside for the F3 screen, which writes down both sides, until the player moved them
 * somewhere else: then they stay, so both can be read together.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class TestUiClient {

    private static final ButtonGrid MENU = TestTools.grid();

    public TestUiClient() {
        // The left side had the combat label at the top (an icon in the middle since #51) and the bars at the bottom; the top
        // right has only the icons of potion effects.
        UiBuilder.element(HudSpots.PANEL)
                .name("ui.epicfight_sorcery.panel")
                .testPart(TestPanelHud::isOn)
                .window()
                .hasShortView()
                .fit(TestPanelHud::fit)
                .place(UiPlace.topRight(4, 4))
                .stepsAsideForF3()
                .draw(TestPanelHud::draw)
                .register();
        // At the left edge, where the combat label was. The chat is lower on the same side.
        UiBuilder.element(HudSpots.LOG)
                .name("ui.epicfight_sorcery.log")
                .testPart(TestPanelHud::isOn)
                .window()
                .hasShortView()
                .fit(FightLogHud::fit)
                .place(UiPlace.topLeft(4, 40))
                .stepsAsideForF3()
                .draw(FightLogHud::draw)
                .register();
        // In the middle under the crosshair, where the eyes are in a fight. The server says when it is switched on.
        UiBuilder.element(HudSpots.ENEMY)
                .name("ui.epicfight_sorcery.enemy")
                .testPart(EnemyStatusHud::isOn)
                .window()
                .size(EnemyStatusHud.WIDTH, EnemyStatusHud.HEIGHT)
                .place(UiPlace.middle(0.68F))
                .draw(EnemyStatusHud::draw)
                .register();
        // At the top of the left edge, over the fight log: seen without looking for it, and nothing of the game is there.
        UiBuilder.element(HudSpots.TEST_SIGN)
                .name("ui.epicfight_sorcery.test_sign")
                .testPart(TestSignHud::isOn)
                .size(TestSignHud::size)
                .place(UiPlace.topLeft(4, 4))
                .stepsAsideForF3()
                .draw(TestSignHud::draw)
                .register();
        // Under a full fight log. On F7 only: in play the mouse is not free for its buttons, and it would cover the fight.
        UiBuilder.element(HudSpots.TOOLS)
                .name("ui.epicfight_sorcery.tools")
                .testPart(TestTools::isOffered)
                .window()
                .buttonGrid(MENU)
                .shownWhen(() -> false)
                .place(UiPlace.topLeft(4, 106))
                .register();
        NeoForge.EVENT_BUS.addListener(TestUiClient::onClientTick);
        if (SorceryCommand.debugIsRegistered()) {
            ShownSwitches.setUp();
        }
    }

    /** The tabs of the test menu, by the names they are remembered by. */
    public static List<String> testTabs() {
        return MENU.tabIds();
    }

    public static void openTestTab(String id) {
        MENU.openTab(id);
    }

    /** The three ways to look at the test menu, by the names they are remembered by; the first is the one nobody had to choose. */
    public static List<String> testViews() {
        return Arrays.stream(ButtonGrid.View.values()).map(ButtonGrid.View::id).toList();
    }

    /** As if the player had gone there with the arrows of its title bar. Not written to the file. */
    public static void showTestView(String id) {
        HudPositions.setLook(HudSpots.TOOLS, id.equals(testViews().getFirst()) ? null : id);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().player == null) {
            // No world: the fight log's lines belong to the world that was left.
            FightLogLines.ON_THIS_CLIENT.clear();
        }
    }
}
