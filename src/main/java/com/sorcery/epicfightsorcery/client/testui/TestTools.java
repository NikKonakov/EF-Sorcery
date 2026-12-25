package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.client.book.SorceryBookScreen;
import com.sorcery.epicfightsorcery.client.dig.BattleDig;
import com.sorcery.epicfightsorcery.client.hud.EnergyStatus;
import com.sorcery.epicfightsorcery.client.ui.ButtonGrid;
import com.sorcery.epicfightsorcery.client.ui.HudPositions;
import com.sorcery.epicfightsorcery.client.ui.HudSpots;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.SorceryView;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.testui.TestSwitch;
import com.sorcery.epicfightsorcery.testui.TestSwitchPayload;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The window "Test tools" on F7: what a tester sets often, and the switches for testing, as buttons
 * (the author's ask of 2026-12-25). {@link TestUiClient} declares it.
 * <p>
 * A button for something that has a command types that command, so there is one set of rules for
 * both, and the answer is in the chat as usual. A switch has a button and no command: a new one of the
 * server is a value of {@link TestSwitch} and one line in the row "Switches".
 */
final class TestTools {
    private TestTools() {}

    static ButtonGrid grid() {
        return new ButtonGrid()
            .row("Path", List.of(
                command("Human", "path human", () -> view().path() == SorceryPath.HUMAN),
                command("Sorcerer", "path sorcerer", () -> view().path() == SorceryPath.SORCERER)))
            .row("Style", List.of(
                style(FightingStyle.DIVERGENT), style(FightingStyle.STEP_IN), style(FightingStyle.BRACED), style(FightingStyle.FOLDING)))
            .row("Stage", List.of(
                command("Lag", "stage lag", () -> view().styleStep() == StyleStep.LAG),
                command("Echo", "stage echo", () -> view().styleStep() == StyleStep.ECHO),
                command("Rhythm", "stage rhythm", () -> view().styleStep() == StyleStep.RHYTHM),
                command("Mastery", "stage mastery", () -> view().styleStep() == StyleStep.MASTERY)))
            .row("Fill", List.of(
                button("Energy", "Fill the cursed energy", TestTools::noCommands, () -> false,
                    () -> type("energy " + EnergyStatus.now().capacity())),
                command("Focus", "focus 100", () -> false)))
            .row("Dummy", List.of(
                command("Stands", "dummy", () -> false),
                command("Can die", "dummy mortal", () -> false),
                command("Cursed", "dummy cursed", () -> false),
                command("Remove", "dummy remove", () -> false)))
            .row("Switches", List.of(
                serverSwitch("All goals", "The book shows the goal of every step", TestSwitch.ALL_GOALS),
                button("Voices", "Every Cursed mob you kill says a line", TestTools::noVoices,
                    () -> TestSwitch.VOICES.isOnIn(TestPanelHud.received()), () -> press(TestSwitch.VOICES)),
                serverSwitch("Charged", "The Powerhouse's blows on the ground are charged, for free", TestSwitch.CHARGED),
                button("Enemy", "A window says whether the enemy you fight is stunned", TestTools::noCommands,
                    () -> TestSwitch.ENEMY_STATUS.isOnIn(TestPanelHud.received()), TestTools::enemyStatus),
                button("Dig blocks", "The left button breaks blocks in battle mode", TestTools::noCommands, BattleDig::isOn, BattleDig::flip)))
            .row("Book", List.of(
                button("Lightning", "Opens the book: one black lightning after the other", SorceryBookScreen::whyNoCracks, () -> false,
                    SorceryBookScreen::openToSeeCracks)));
    }

    private static ButtonGrid.Button button(String words, String hint, Supplier<String> problem, BooleanSupplier lit, Runnable action) {
        return new ButtonGrid.Button(words, hint, problem, lit, action);
    }

    private static ButtonGrid.Button style(FightingStyle style) {
        return command(style.shownName(), "style " + style.commandWord(), () -> view().fightingStyle() == style);
    }

    private static ButtonGrid.Button command(String words, String line, BooleanSupplier lit) {
        return button(words, "/sorcery " + line, TestTools::noCommands, lit, () -> type(line));
    }

    private static ButtonGrid.Button serverSwitch(String words, String hint, TestSwitch which) {
        return button(words, hint, TestTools::noCommands, () -> which.isOnIn(TestPanelHud.received()),
            () -> press(which));
    }

    private static void press(TestSwitch which) {
        PacketDistributor.sendToServer(new TestSwitchPayload(which));
    }

    private static void enemyStatus() {
        // Closed with its own X earlier: a button that lights up and shows nothing would look broken.
        HudPositions.setHidden(HudSpots.ENEMY, false);
        press(TestSwitch.ENEMY_STATUS);
    }

    /** Why the buttons do nothing in this world, or null when they work: the same right as for the commands. */
    private static String noCommands() {
        return Minecraft.getInstance().player.hasPermissions(2) ? null : "Needs a world with cheats on";
    }

    private static String noVoices() {
        return SorceryConfig.HINTS_ENABLED.get() ? noCommands() : "Hints are off in the config (hints.enabled), so nobody says a line";
    }

    private static void type(String line) {
        Minecraft.getInstance().player.connection.sendCommand("sorcery " + line);
    }

    private static SorceryView view() {
        return SorceryPlayers.view(Minecraft.getInstance().player);
    }
}
