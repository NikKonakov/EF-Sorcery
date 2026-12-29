package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.client.ui.UiSize;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The red sign "TEST: endless focus, energy, no cooldowns, changed zone, rebound", seen all the time while a meter never runs
 * out, no special has to wait or another switch that changes the fight is not as a player has it: a switch somebody forgot
 * must not pass for the balance of the mod. What a tester switched is kept when he leaves the world, so the sign is how the
 * next world tells him. The switches are named by the words of their commands, as the meters are.
 */
final class TestSignHud {
    private TestSignHud() {}

    private static final int PADDING = 3;
    /** So many changed switches are named, the others counted: the sign stays one short line. */
    private static final int NAMED = 4;
    /** What only shows something to the tester and changes no fight. A new switch is not here, so it is named until somebody says it is harmless. */
    private static final Set<TestSwitch> ONLY_SHOWN = EnumSet.of(TestSwitch.ALL_GOALS, TestSwitch.VOICES, TestSwitch.ENEMY_STATUS);

    static boolean isOn() {
        TestPanel.Snapshot received = TestPanelHud.received();
        return received.on() && (!endless(received).isEmpty() || TestSwitch.NO_COOLDOWNS.isOnIn(received) || !changed(received).isEmpty());
    }

    /** The meters that never run out, or an empty text. */
    private static String endless(TestPanel.Snapshot received) {
        return TestSwitch.ENDLESS.stream().filter(each -> each.isOnIn(received)).map(TestSwitch::word).collect(Collectors.joining(", "));
    }

    /** The other switches that are not as a player has them and change the fight: a rule or a skill taken away, or one given. */
    private static List<String> changed(TestPanel.Snapshot received) {
        Stream<String> switches = Arrays.stream(TestSwitch.values()).filter(each -> each.isChangedIn(received) && !ONLY_SHOWN.contains(each)
            && !TestSwitch.ENDLESS.contains(each) && each != TestSwitch.NO_COOLDOWNS).map(TestSwitch::word);
        return Stream.concat(switches, received.formsOff().stream()).toList();
    }

    private static String named(List<String> changed) {
        String first = changed.stream().limit(NAMED).collect(Collectors.joining(", "));
        return changed.size() <= NAMED ? first : first + ", +" + (changed.size() - NAMED);
    }

    private static Component words() {
        TestPanel.Snapshot received = TestPanelHud.received();
        String endless = endless(received);
        List<String> changed = changed(received);
        boolean noCooldowns = TestSwitch.NO_COOLDOWNS.isOnIn(received);
        if (endless.isEmpty() && !noCooldowns) {
            return Component.translatable("ui.epicfight_sorcery.test_sign.changed", named(changed));
        }
        Component first = !noCooldowns ? Component.translatable("ui.epicfight_sorcery.test_sign.endless", endless)
            : endless.isEmpty() ? Component.translatable("ui.epicfight_sorcery.test_sign.no_cooldowns")
            : Component.translatable("ui.epicfight_sorcery.test_sign.both", endless);
        return changed.isEmpty() ? first : Component.translatable("ui.epicfight_sorcery.test_sign.and_changed", first, named(changed));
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
