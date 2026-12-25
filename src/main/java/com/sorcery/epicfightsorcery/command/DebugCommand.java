package com.sorcery.epicfightsorcery.command;

import static com.sorcery.epicfightsorcery.command.CommandAnswers.name;
import static com.sorcery.epicfightsorcery.command.CommandAnswers.say;
import static com.sorcery.epicfightsorcery.command.CommandAnswers.targeted;
import static com.sorcery.epicfightsorcery.command.CommandAnswers.tell;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.sorcery.epicfightsorcery.cemoves.GuardDebug;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.hint.LastWords;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.special.SpecialCharge;
import com.sorcery.epicfightsorcery.testui.TestUi;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/** {@code /sorcery debug}: debug mode and the switches for testing. Registered in the development run only. */
final class DebugCommand {
    private DebugCommand() {}

    static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("debug")
            .then(targeted(Commands.literal("on"), DebugCommand::debugOn))
            .then(targeted(Commands.literal("off"), DebugCommand::debugOff))
            .then(targeted(Commands.literal("guard"), DebugCommand::debugGuard))
            .then(DummyCommand.build())
            .then(targeted(Commands.literal("steps"), DebugCommand::debugSteps))
            .then(targeted(Commands.literal("voice"), DebugCommand::debugVoice))
            .then(targeted(Commands.literal("charged"), DebugCommand::debugCharged));
    }

    /**
     * Debug mode: the test panel with the mod's values on the HUD ({@code testui/TestUi}). It
     * starts on in the development run and off in a built jar; the switch is kept per player.
     */
    private static int debugOn(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        TestUi.setOn(target, true);
        say(context, "Debug mode is on for " + name(target) + ": the test panel shows the mod's values and the fight log shows every hit. "
            + "Progress counts in creative and on Peaceful too, with any mob, also one from a spawner or one that never attacked. "
            + "Each step still asks for its own goal, and the fight log says why a kill did not count. "
            + "The \"Arrange the interface\" key (F7 unless changed) frees the mouse for the buttons on both windows, "
            + "and arranges them, the bars and the combat icon. "
            + "/sorcery debug off hides the panel and the log and brings the limits of a real fight back.");
        return 1;
    }

    private static int debugOff(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        TestUi.setOn(target, false);
        say(context, "Debug mode is off for " + name(target) + ": no test panel and no fight log, and only a real fight counts for progress again (a mob that attacked you, not in creative). "
            + "Your arrangement of the screen is kept for when debug mode is on again.");
        return 1;
    }

    /**
     * The guard check: answers whether the player can block right now and whether CE Guard will
     * pay, line by line. Made for testing CE Guard, where little on screen shows that it ran;
     * the blocks themselves are lines of the fight log.
     */
    private static int debugGuard(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        List<String> lines = new ArrayList<>(GuardDebug.check(target));
        lines.add("Every block and who paid for it is in the fight log of " + name(target) + " while debug mode is on.");
        tell(context, String.join("\n", lines));
        return 1;
    }

    /**
     * Lets the book show the goal of every step of the style ladder for this player, or hides
     * them again (plan decision 4.8). A normal client is told the next goal only.
     */
    private static int debugSteps(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        boolean showAll = !target.getData(SorceryAttachments.SHOW_ALL_STYLE_GOALS);
        target.setData(SorceryAttachments.SHOW_ALL_STYLE_GOALS, showAll);
        // The book reads the flag from the player data's packet, so send that packet again.
        SorceryPlayers.syncToAll(target);
        say(context, showAll
            ? "The book of " + name(target) + " now shows the goal of every step of the style ladder. Type it again to hide them."
            : "The book of " + name(target) + " shows only the goal of the next step again.");
        return 1;
    }

    private static int debugVoice(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        boolean always = LastWords.toggleAlways(target);
        say(context, (always
            ? "Every Cursed mob " + name(target) + " kills now says a line above the hotbar, a second or two after it dies. Type it again to make it rare again; a death or a relog does that too."
            : "Cursed mobs speak rarely to " + name(target) + " again.")
            + (SorceryConfig.HINTS_ENABLED.get() ? "" : " Hints are off in the config (hints.enabled), so nothing is said."));
        return 1;
    }

    private static int debugCharged(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        say(context, SpecialCharge.toggleForTest(target)
            ? "Todo's blow on the ground and his elbow drop now count as charged for " + name(target) + ", at no price: a wider splash, "
                + "and a wave when an enemy is in its reach. Type it again to stop; a death or a relog does that too."
            : "The specials of " + name(target) + " are plain again.");
        return 1;
    }
}
