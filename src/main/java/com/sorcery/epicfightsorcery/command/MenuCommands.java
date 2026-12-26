package com.sorcery.epicfightsorcery.command;

import net.minecraft.Util;
import net.minecraft.commands.CommandSource;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The buttons of the test menu on F7 ({@code client/testui/TestTools}) and the commands are one and the same
 * thing: a press runs the line {@code /sorcery ...} with the player's own rights. Only nothing is written
 * into the chat (the author, 2026-12-26): that it worked is seen on the button, and why it did not
 * comes back to the menu.
 */
public final class MenuCommands {
    private MenuCommands() {}

    /** Tunes how long the menu shows a problem, in milliseconds. */
    private static final long SHOWN_MILLIS = 8_000L;

    // Of the client this game runs, set and read on its main thread.
    private static String problem = "";
    private static long problemSince;

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToServer(MenuCommandPayload.TYPE, MenuCommandPayload.STREAM_CODEC, MenuCommands::onPressed);
        registrar.playToClient(MenuAnswerPayload.TYPE, MenuAnswerPayload.STREAM_CODEC, MenuCommands::onAnswer);
    }

    private static void onPressed(MenuCommandPayload payload, IPayloadContext context) {
        // A built jar has no test menu. The rights are asked by the command itself, as when it is typed.
        if (context.player() instanceof ServerPlayer player && SorceryCommand.debugIsRegistered()) {
            Listener listener = new Listener();
            player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withSource(listener),
                "sorcery " + payload.words());
            PacketDistributor.sendToPlayer(player, new MenuAnswerPayload(listener.problem));
        }
    }

    /** Stands where the chat stands for a typed command: it hears only that something went wrong. */
    private static final class Listener implements CommandSource {
        private String problem = "";

        @Override
        public void sendSystemMessage(Component message) {
            // For a line it cannot read the game sends a second message, with the place of the mistake.
            if (problem.isEmpty()) {
                problem = message.getString();
            }
        }

        @Override
        public boolean acceptsSuccess() {
            return false;
        }

        @Override
        public boolean acceptsFailure() {
            return true;
        }

        @Override
        public boolean shouldInformAdmins() {
            return false;
        }
    }

    /** Runs on the client. It uses no client-only class, so a dedicated server may load it. */
    private static void onAnswer(MenuAnswerPayload payload, IPayloadContext context) {
        problem = payload.problem();
        problemSince = Util.getMillis();
    }

    /** On a client: why the last press did nothing, or empty: when it worked, and after a few seconds. */
    public static String problem() {
        return Util.getMillis() - problemSince < SHOWN_MILLIS ? problem : "";
    }
}
