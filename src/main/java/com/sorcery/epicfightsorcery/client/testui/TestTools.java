package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.client.book.SorceryBookScreen;
import com.sorcery.epicfightsorcery.client.dig.BattleDig;
import com.sorcery.epicfightsorcery.client.ui.ButtonGrid;
import com.sorcery.epicfightsorcery.client.ui.HudPositions;
import com.sorcery.epicfightsorcery.client.ui.HudSpots;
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
import com.sorcery.epicfightsorcery.defense.DodgeRestStretch;
import com.sorcery.epicfightsorcery.hitstop.HitStopSet;
import com.sorcery.epicfightsorcery.testui.TestSwitch;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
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

    /** Whether the rows a tester needs now and then are open. Closed again with every start of the game. */
    private static boolean more;

    static ButtonGrid grid() {
        return new ButtonGrid()
            .row("Test mode", List.of(
                command("On", "The test windows, and every fight counts: in creative and with any mob too", "test", TestPanelHud::isOn)))
            .row(UiIcon.ENDLESS, List.of(
                named(TestSwitch.ENDLESS_HEALTH).showing(TestSigns.HEALTH),
                named(TestSwitch.ENDLESS_FOOD).showing(TestSigns.FOOD),
                named(TestSwitch.ENDLESS_STAMINA).showing(TestSigns.STAMINA),
                forSorcerers(named(TestSwitch.ENDLESS_FOCUS)).showing(TestSigns.FOCUS),
                forSorcerers(named(TestSwitch.ENDLESS_ENERGY)).showing(TestSigns.ENERGY),
                forSorcerers(named(TestSwitch.NO_COOLDOWNS)).showing(TestSigns.COOLDOWNS)))
            .row("Step", List.of(step("Lag", StyleStep.LAG), step("Echo", StyleStep.ECHO), step("Rhythm", StyleStep.RHYTHM), step("Mastery", StyleStep.MASTERY)))
            .row("Style", List.of(
                style(FightingStyle.DIVERGENT), style(FightingStyle.STEP_IN), style(FightingStyle.BRACED), style(FightingStyle.FOLDING)))
            .row("Freeze", List.of(freeze("Short", HitStopSet.SHORT), freeze("Medium", HitStopSet.MEDIUM), freeze("Long", HitStopSet.LONG)))
            .row("Dodge rest", Arrays.stream(DodgeRestStretch.values()).map(TestTools::dodgeRest).toList())
            .row("Dummy", List.of(
                command("Stands", "A dummy that never dies", "dummy", () -> false),
                command("Can die", "A dummy that dies and comes back: kills on it count", "dummy mortal", () -> false),
                command("Cursed", "The same as a Cursed mob", "dummy cursed", () -> false),
                command("Remove", "Takes the dummies near you away", "dummy remove", () -> false)))
            .row("Windows", List.of(
                window("Values", "Every value the mod keeps about you", HudSpots.PANEL),
                window("Fight log", "The last hits, blocks and stuns", HudSpots.LOG),
                button("Enemy", withCommand(TestSwitch.ENEMY_STATUS.effect(), "test " + TestSwitch.ENEMY_STATUS.word()), TestTools::noCommands,
                    TestTools::seesEnemy, TestTools::enemyWindow)))
            .row("Rare", List.of(
                button("More", "What is needed now and then", () -> null, () -> more, () -> more = !more)))
            .rowWhile(() -> more, "Book", List.of(
                serverSwitch("All goals", TestSwitch.ALL_GOALS),
                button("Lightning", withCommand("Opens the book: one black lightning after the other", "test lightning"),
                    SorceryBookScreen::whyNoCracks, () -> false, SorceryBookScreen::openToSeeCracks)))
            .rowWhile(() -> more, "Fight", List.of(
                serverSwitch("Charged", TestSwitch.CHARGED),
                button("Voices", withCommand(TestSwitch.VOICES.effect(), "test " + TestSwitch.VOICES.word()), TestTools::noVoices,
                    () -> isOn(TestSwitch.VOICES), () -> run("test " + TestSwitch.VOICES.word())),
                button("Dig blocks", withCommand("The left button breaks blocks in battle mode", "test blocks"),
                    TestTools::noCommands, BattleDig::isOn, BattleDig::flip)))
            .rowWhile(() -> more, "Path", List.of(
                command("Human", "A player without cursed energy", "path human", () -> view().path() == SorceryPath.HUMAN),
                command("Sorcerer", "Cursed energy and its styles", "path sorcerer", () -> view().path() == SorceryPath.SORCERER)))
            .problem(MenuCommands::problem);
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
            () -> SorceryConfig.hitStopSet().filter(set::equals).isPresent());
    }

    private static ButtonGrid.Button dodgeRest(DodgeRestStretch stretch) {
        return command(stretch.shownName(), "How long a dash and a dodge need to come back, in every style. Works from the next one on", "test dodgerest " + stretch.word(),
            () -> SorceryConfig.dodgeRestStretch().filter(stretch::equals).isPresent());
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
        return SorceryConfig.HINTS_ENABLED.get() ? noCommands() : "Hints are off in the config (hints.enabled), so nobody says a line";
    }

    private static void run(String line) {
        PacketDistributor.sendToServer(new MenuCommandPayload(line));
    }

    private static SorceryView view() {
        return SorceryPlayers.view(Minecraft.getInstance().player);
    }
}
