package com.sorcery.epicfightsorcery.book;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Test commands for the book while it runs on the stand-in data:
 * <ul>
 *   <li>{@code /sorcery book demo}: become a Sorcerer with sample progress, and show the "!"</li>
 *   <li>{@code /sorcery book new}: show the "!" icon without changing anything else</li>
 *   <li>{@code /sorcery book reset}: back to a new player who has not chosen a path</li>
 * </ul>
 * They need operator level 2 (cheats on). Delete this class together with
 * {@link StandInBookDataSource}: step 1.4 brings the real {@code /sorcery} setters.
 */
public final class BookCommands {

    /** Vanilla's level for commands like /give: operators and cheat-enabled worlds. */
    private static final int OP_LEVEL = 2;

    public static void register(RegisterCommandsEvent event) {
        // If another class also registers "/sorcery", Brigadier merges the two trees. It keeps the
        // "requires" of whichever "/sorcery" was registered first, so the check sits on both levels.
        event.getDispatcher().register(Commands.literal("sorcery")
                .requires(stack -> stack.hasPermission(OP_LEVEL))
                .then(Commands.literal("book")
                        .requires(stack -> stack.hasPermission(OP_LEVEL))
                        .then(Commands.literal("demo").executes(context -> demo(context.getSource())))
                        .then(Commands.literal("new").executes(context -> markNew(context.getSource())))
                        .then(Commands.literal("reset").executes(context -> reset(context.getSource())))));
    }

    private static int demo(CommandSourceStack stack) throws CommandSyntaxException {
        ServerPlayer player = stack.getPlayerOrException();
        if (!(SorceryBook.source() instanceof StandInBookDataSource standIn)) {
            return notStandIn(stack);
        }
        standIn.fillDemo(player);
        SorceryBook.sync(player);
        stack.sendSuccess(() -> Component.literal("Sorcery book: sample Sorcerer progress set."), false);
        return 1;
    }

    private static int markNew(CommandSourceStack stack) throws CommandSyntaxException {
        ServerPlayer player = stack.getPlayerOrException();
        SorceryBook.markNew(player);
        stack.sendSuccess(() -> Component.literal("Sorcery book: marked as having something new."), false);
        return 1;
    }

    private static int reset(CommandSourceStack stack) throws CommandSyntaxException {
        ServerPlayer player = stack.getPlayerOrException();
        if (!(SorceryBook.source() instanceof StandInBookDataSource standIn)) {
            return notStandIn(stack);
        }
        standIn.reset(player);
        SorceryBook.sync(player);
        stack.sendSuccess(() -> Component.literal("Sorcery book: reset to a new player."), false);
        return 1;
    }

    private static int notStandIn(CommandSourceStack stack) {
        stack.sendFailure(Component.literal("Sorcery book: this test command only works with the stand-in data."));
        return 0;
    }

    private BookCommands() {
    }
}
