package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.command.SorceryCommand;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/**
 * {@code /sorcery debug crack}: opens the book on its Style page and lets one black lightning after
 * the other strike, each in another way, until the book is closed. The next time the book is opened
 * they are rare again. Only in the development run, like every word under {@code debug}.
 * <p>
 * A client command, because only the client draws the book. NeoForge tries a typed command here
 * first and sends it to the server when the client does not know it (as in {@code client/dig/BattleDig}).
 */
final class CrackCommand {

    /** Set by the command, read by the next client tick: the chat screen would close the book with itself (as in {@code client/SorceryConfigClient}). */
    private static boolean openOnNextTick;

    static void register(RegisterClientCommandsEvent event) {
        if (!SorceryCommand.debugIsRegistered()) {
            return;
        }
        event.getDispatcher().register(Commands.literal("sorcery")
            .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("debug")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("crack").executes(context -> open(context.getSource())))));
    }

    static void onClientTick(ClientTickEvent.Post event) {
        if (openOnNextTick && Minecraft.getInstance().screen == null) {
            openOnNextTick = false;
            SorceryBookScreen.openToSeeCracks();
        }
    }

    private static int open(CommandSourceStack source) {
        if (!ClientBookState.get().isSorcerer()) {
            source.sendFailure(Component.literal("Only a Sorcerer has steps on the Style page. Type /sorcery path sorcerer first."));
            return 0;
        }
        if (!CrackView.allowed()) {
            source.sendFailure(Component.literal("The black lightning is switched off: by hints.enabled in the config, or by Minecraft's Hide Lightning Flashes."));
            return 0;
        }
        openOnNextTick = true;
        return 1;
    }

    private CrackCommand() {
    }
}
