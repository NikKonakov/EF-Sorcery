package com.sorcery.epicfightsorcery.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.sorcery.epicfightsorcery.text.NumberText;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * What every {@code /sorcery} command shares: how it takes a player's name, how it takes one of a few
 * names, and how it answers in chat.
 */
final class CommandAnswers {
    private CommandAnswers() {}

    /** What a command does once its target player is known. */
    @FunctionalInterface
    interface PlayerAction {
        int run(CommandContext<CommandSourceStack> context, ServerPlayer target) throws CommandSyntaxException;
    }

    /** What a command does with the value picked from a few names. */
    @FunctionalInterface
    interface Choice<T> {
        int run(CommandContext<CommandSourceStack> context, ServerPlayer target, T value);
    }

    /**
     * Makes a command node work both ways: ending right there (the target is whoever typed it)
     * and with a player name after it.
     * <p>
     * The odd-looking {@code <T extends ArgumentBuilder<CommandSourceStack, T>>} is how Brigadier
     * types its builders; it lets this method take a literal or an argument node and hand back
     * the same kind.
     */
    static <T extends ArgumentBuilder<CommandSourceStack, T>> T targeted(T node, PlayerAction action) {
        return node
            // getPlayerOrException fails with a clear message when the console types the command.
            .executes(context -> action.run(context, context.getSource().getPlayerOrException()))
            .then(Commands.argument("player", EntityArgument.player())
                .executes(context -> action.run(context, EntityArgument.getPlayer(context, "player"))));
    }

    /**
     * A word after which one of a few names is typed, such as {@code stage echo}. The names are offered
     * while typing, and any other word is answered with the list of them.
     *
     * @param values the names, in the order they are listed, with what each one means
     */
    static <T> LiteralArgumentBuilder<CommandSourceStack> choice(String word, Map<String, T> values, Choice<T> action) {
        return Commands.literal(word).then(targeted(
            Commands.argument("name", StringArgumentType.word())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(values.keySet(), builder)),
            (context, target) -> {
                String typed = StringArgumentType.getString(context, "name");
                T value = values.get(typed);
                return value == null
                    ? fail(context, "Unknown " + word + " \"" + typed + "\". Use " + String.join(", ", values.keySet()) + ".")
                    : action.run(context, target, value);
            }));
    }

    /**
     * Answers in chat after a change. The {@code true} also writes the line to the server log and
     * shows it to other operators, as vanilla does for commands that change something.
     */
    static void say(CommandContext<CommandSourceStack> context, String text) {
        context.getSource().sendSuccess(() -> Component.literal(text), true);
    }

    /** Answers only to whoever typed the command. For commands that just read, like stats. */
    static void tell(CommandContext<CommandSourceStack> context, String text) {
        context.getSource().sendSuccess(() -> Component.literal(text), false);
    }

    /** Answers with a red error line and returns 0, the "did nothing" result. */
    static int fail(CommandContext<CommandSourceStack> context, String text) {
        context.getSource().sendFailure(Component.literal(text));
        return 0;
    }

    static String name(ServerPlayer player) {
        return player.getGameProfile().getName();
    }

    static String percent(float fraction) {
        return NumberText.percent(fraction) + "%";
    }
}
