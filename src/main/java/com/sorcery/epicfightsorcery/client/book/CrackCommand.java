package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.command.SorceryCommand;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/**
 * {@code /sorcery debug crack}: the black crack comes at every opening of the Style page, so that a
 * tester need not wait for it. Typed again, it is rare again. Off at every start of the game, and
 * only in the development run, like every word under {@code debug}.
 * <p>
 * A client command, because only the client draws the book. NeoForge tries a typed command here
 * first and sends it to the server when the client does not know it (as in {@code client/dig/BattleDig}).
 */
final class CrackCommand {

    private static boolean always;

    /** True while the tester wants to see the crack at every opening. */
    static boolean always() {
        return always;
    }

    static void register(RegisterClientCommandsEvent event) {
        if (!SorceryCommand.debugIsRegistered()) {
            return;
        }
        event.getDispatcher().register(Commands.literal("sorcery")
            .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("debug")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("crack").executes(context -> toggle(context.getSource())))));
    }

    private static int toggle(CommandSourceStack source) {
        always = !always;
        source.sendSuccess(() -> Component.literal(always
            ? "The black crack comes at every opening of the book's Style page, for a Sorcerer. It stays away while hints are off in the config "
                + "or Minecraft's Hide Lightning Flashes is on. Type it again to make it rare again."
            : "The black crack is rare again: at most once in ten minutes."), false);
        return 1;
    }

    private CrackCommand() {
    }
}
