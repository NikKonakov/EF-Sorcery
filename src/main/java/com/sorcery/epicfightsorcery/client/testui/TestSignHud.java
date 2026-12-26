package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.client.ui.UiSize;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import com.sorcery.epicfightsorcery.testui.TestPanel;
import com.sorcery.epicfightsorcery.testui.TestSwitch;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The red sign "TEST: endless focus, energy", seen all the time while a meter never runs out: a
 * switch somebody forgot must not pass for the balance of the mod.
 */
final class TestSignHud {
    private TestSignHud() {}

    private static final int PADDING = 3;

    static boolean isOn() {
        TestPanel.Snapshot received = TestPanelHud.received();
        return received.on() && TestSwitch.ENDLESS.stream().anyMatch(each -> each.isOnIn(received));
    }

    private static Component words() {
        TestPanel.Snapshot received = TestPanelHud.received();
        return Component.translatable("ui.epicfight_sorcery.test_sign.endless", TestSwitch.ENDLESS.stream()
            .filter(each -> each.isOnIn(received)).map(TestSwitch::word).collect(Collectors.joining(", ")));
    }

    static UiSize size(UiSize screen) {
        return new UiSize(Minecraft.getInstance().font.width(words()) + 2 * PADDING, 8 + 2 * PADDING);
    }

    static void draw(GuiGraphics graphics, UiSize size) {
        graphics.fill(0, 0, size.width(), size.height(), UiTheme.PANE);
        graphics.renderOutline(0, 0, size.width(), size.height(), UiTheme.RED);
        graphics.drawString(Minecraft.getInstance().font, words(), PADDING, PADDING, UiTheme.RED, false);
    }
}
