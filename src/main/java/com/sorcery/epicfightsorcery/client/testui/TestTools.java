package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.client.book.SorceryBookScreen;
import com.sorcery.epicfightsorcery.client.dig.BattleDig;
import com.sorcery.epicfightsorcery.client.ui.ButtonGrid;
import com.sorcery.epicfightsorcery.client.ui.HudPositions;
import com.sorcery.epicfightsorcery.client.ui.HudSpots;
import com.sorcery.epicfightsorcery.client.ui.UiDial;
import com.sorcery.epicfightsorcery.client.ui.UiIcon;
import com.sorcery.epicfightsorcery.command.MenuCommandPayload;
import com.sorcery.epicfightsorcery.command.MenuCommands;
import com.sorcery.epicfightsorcery.command.SorceryCommand;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.SorceryView;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.hitstop.HitStopSet;
import com.sorcery.epicfightsorcery.testui.TestDial;
import com.sorcery.epicfightsorcery.testui.TestSwitch;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.Commands;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The window "Test menu" on F7: test mode, the meters that never run out, and what a tester sets
 * often, as buttons (the author's asks of 2026-12-25 and 26). {@link TestUiClient} declares it.
 * <p>
 * A button stands for a command and its hint names it. A press runs the command without a word in the
 * chat ({@link MenuCommands}): the button lights up, or a red line in the menu says why nothing
 * happened. A new switch of the server is a value of {@link TestSwitch} and one line here.
 */
final class TestTools {
    private TestTools() {}

    /** Under this name {@link HudPositions} keeps the tab that was open last, as it keeps the look of a part. */
    private static final String TAB = HudSpots.TOOLS + "_tab";

    /** Until then the button "Copy" says that it has copied. */
    private static final long COPIED_MILLIS = 2000L;
    private static long copiedAt = -COPIED_MILLIS;

    /**
     * What is pressed again and again stands on one tab, the first: what the tester fights with and whom. So none of it is further
     * away than before there were tabs.
     */
    static ButtonGrid grid() {
        ButtonGrid grid = new ButtonGrid()
            .tabs(() -> HudPositions.look(TAB), id -> {
                HudPositions.setLook(TAB, id);
                HudPositions.save();
            })
            .row("Test mode", List.of(
                command("On", "The test windows, and every fight counts: in creative and with any mob too", "test", TestPanelHud::isOn)))
            .tab("set", "Set")
            .row(UiIcon.ENDLESS, List.of(
                named(TestSwitch.ENDLESS_HEALTH).showing(TestSigns.HEALTH),
                named(TestSwitch.ENDLESS_FOOD).showing(TestSigns.FOOD),
                named(TestSwitch.ENDLESS_STAMINA).showing(TestSigns.STAMINA),
                forSorcerers(named(TestSwitch.ENDLESS_FOCUS)).showing(TestSigns.FOCUS),
                forSorcerers(named(TestSwitch.ENDLESS_ENERGY)).showing(TestSigns.ENERGY),
                forSorcerers(named(TestSwitch.NO_COOLDOWNS)).showing(TestSigns.COOLDOWNS)))
            .row("Style", List.of(
                style(FightingStyle.DIVERGENT), style(FightingStyle.STEP_IN), style(FightingStyle.BRACED), style(FightingStyle.FOLDING)))
            .row("Step", List.of(step("Lag", StyleStep.LAG), step("Echo", StyleStep.ECHO), step("Rhythm", StyleStep.RHYTHM), step("Mastery", StyleStep.MASTERY)))
            .row("Dummy", List.of(
                command("Stands", "A dummy that never dies", "dummy", () -> false),
                command("Can die", "A dummy that dies and comes back: kills on it count", "dummy mortal", () -> false),
                command("Cursed", "The same as a Cursed mob", "dummy cursed", () -> false),
                command("Remove", "Takes the dummies near you away", "dummy remove", () -> false)))
            .tab("config", "Config")
            .row("Freeze", List.of(freeze("Short", HitStopSet.SHORT), freeze("Medium", HitStopSet.MEDIUM), freeze("Long", HitStopSet.LONG)));
        for (TestDial each : TestDial.values()) {
            grid.row(dial(each));
        }
        return grid
            .row("All", List.of(
                button("Copy my numbers", "Copies every number you have changed as text: paste it into a message", () -> null,
                    () -> Util.getMillis() - copiedAt < COPIED_MILLIS, TestTools::copy),
                button("Reset all", withCommand("Gives back the usual number of every row here", "test set " + TestDial.USUAL),
                    () -> TestDial.areAllUsual() ? "Everything here is as usual" : noCommands(), () -> false, () -> run("test set " + TestDial.USUAL))))
            .tab("more", "More")
            .row("Windows", List.of(
                window("Values", "Every value the mod keeps about you", HudSpots.PANEL),
                window("Fight log", "The last hits, blocks and stuns", HudSpots.LOG),
                button("Enemy", withCommand(TestSwitch.ENEMY_STATUS.effect(), "test " + TestSwitch.ENEMY_STATUS.word()), TestTools::noCommands,
                    TestTools::seesEnemy, TestTools::enemyWindow)))
            .row("Path", List.of(
                command("Human", "A player without cursed energy", "path human", () -> view().path() == SorceryPath.HUMAN),
                command("Sorcerer", "Cursed energy and its styles", "path sorcerer", () -> view().path() == SorceryPath.SORCERER)))
            .row("Fight", List.of(
                serverSwitch("Charged", TestSwitch.CHARGED),
                button("Voices", withCommand(TestSwitch.VOICES.effect(), "test " + TestSwitch.VOICES.word()), TestTools::noVoices,
                    () -> isOn(TestSwitch.VOICES), () -> run("test " + TestSwitch.VOICES.word())),
                button("Dig blocks", withCommand("The left button breaks blocks in battle mode", "test blocks"),
                    TestTools::noCommands, BattleDig::isOn, BattleDig::flip)))
            .row("Book", List.of(
                serverSwitch("All goals", TestSwitch.ALL_GOALS),
                button("Lightning", withCommand("Opens the book: one black lightning after the other", "test lightning"),
                    SorceryBookScreen::whyNoCracks, () -> false, SorceryBookScreen::openToSeeCracks)))
            .problem(MenuCommands::problem);
    }

    private static UiDial dial(TestDial which) {
        String line = "test set " + which.word() + " ";
        return new UiDial(which.shownName(), withCommand(which.effect(), line + "<number>"), TestTools::noCommands,
            new UiDial.Range(which.min(), which.max(), which.step(), which.usual()), which::number, which::isUsual,
            number -> which.words(number, view().fightingStyle()), number -> run(line + number), () -> run(line + TestDial.USUAL));
    }

    private static void copy() {
        Minecraft.getInstance().keyboardHandler.setClipboard(TestDial.changed(view().fightingStyle()));
        copiedAt = Util.getMillis();
    }

    /**
     * Whether F7 shows the menu: to whoever may use it, also while test mode is off, because the menu switches
     * it on. In a world without cheats it is there with test mode, and says why its buttons do nothing.
     */
    static boolean isOffered() {
        return SorceryCommand.debugIsRegistered() && Minecraft.getInstance().player != null && (noCommands() == null || TestPanelHud.isOn());
    }

    private static ButtonGrid.Button button(String words, String hint, Supplier<String> problem, BooleanSupplier lit, Runnable action) {
        return new ButtonGrid.Button(words, hint, problem, lit, action);
    }

    private static String withCommand(String hint, String line) {
        return hint + ".\n/sorcery " + line;
    }

    private static ButtonGrid.Button command(String words, String hint, String line, BooleanSupplier lit) {
        return button(words, withCommand(hint, line), TestTools::noCommands, lit, () -> run(line));
    }

    private static ButtonGrid.Button serverSwitch(String words, TestSwitch which) {
        return command(words, which.effect(), "test " + which.word(), () -> isOn(which));
    }

    /** A switch whose button shows a sign: the hint begins with its name. */
    private static ButtonGrid.Button named(TestSwitch which) {
        return command(which.shownName(), which.shownName() + "\n" + which.effect(), "test " + which.word(), () -> isOn(which));
    }

    private static ButtonGrid.Button step(String words, StyleStep step) {
        return forSorcerers(command(words, "The step " + words + ", its goals from zero", "stage " + step.id(), () -> view().styleStep() == step));
    }

    private static ButtonGrid.Button freeze(String words, HitStopSet set) {
        return command(words, "How long the picture stands still at a hit. Works from the next hit on", "test freeze " + set.word(),
            () -> SorceryConfig.HIT_STOP.hitStopSet().filter(set::equals).isPresent());
    }

    private static ButtonGrid.Button style(FightingStyle style) {
        return forSorcerers(command(style.shownName(), "The fighting style of your bare hands", "style " + style.commandWord(),
            () -> view().fightingStyle() == style));
    }

    /** The same button, which a Human cannot press, because for them it would light up and do nothing. What is on can be switched off. */
    private static ButtonGrid.Button forSorcerers(ButtonGrid.Button button) {
        return button(button.words(), button.hint(), () -> {
            String problem = button.problem().get();
            return problem != null || view().isSorcerer() || button.lit().getAsBoolean() ? problem
                : "Only for a Sorcerer: More, Path, Sorcerer";
        }, () -> button.lit().getAsBoolean(), button.action());
    }

    /** A window that is there in test mode, until it is closed with its own X or here. */
    private static ButtonGrid.Button window(String words, String hint, String id) {
        BooleanSupplier seen = () -> TestPanelHud.isOn() && !HudPositions.isHidden(id);
        return button(words, hint, TestTools::noCommands, seen, () -> {
            HudPositions.setHidden(id, seen.getAsBoolean());
            HudPositions.save();
            if (!TestPanelHud.isOn()) {
                run("test");
            }
        });
    }

    private static boolean seesEnemy() {
        return isOn(TestSwitch.ENEMY_STATUS) && !HudPositions.isHidden(HudSpots.ENEMY);
    }

    private static void enemyWindow() {
        boolean closed = HudPositions.isHidden(HudSpots.ENEMY);
        // Closed with its own X earlier: a button that lights up and shows nothing would look broken.
        HudPositions.setHidden(HudSpots.ENEMY, false);
        HudPositions.save();
        if (!closed || !isOn(TestSwitch.ENEMY_STATUS)) {
            run("test " + TestSwitch.ENEMY_STATUS.word());
        }
    }

    private static boolean isOn(TestSwitch which) {
        return which.isOnIn(TestPanelHud.received());
    }

    /** Why the buttons do nothing in this world, or null when they work: the same right as for the commands. */
    private static String noCommands() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.hasPermissions(Commands.LEVEL_GAMEMASTERS) ? null : "Needs a world with cheats on";
    }

    private static String noVoices() {
        return SorceryConfig.WORLD.hintsEnabled.get() ? noCommands() : "Hints are off in the config (hints.enabled), so nobody says a line";
    }

    private static void run(String line) {
        PacketDistributor.sendToServer(new MenuCommandPayload(line));
    }

    private static SorceryView view() {
        return SorceryPlayers.view(Minecraft.getInstance().player);
    }
}
