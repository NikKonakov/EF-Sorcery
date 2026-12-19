package com.sorcery.epicfightsorcery.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.sorcery.epicfightsorcery.awakening.AwakeningStore;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Temporary test command for the awakening, for operators only:
 * <ul>
 *   <li>{@code /sorcery awakening status} prints the two stored values</li>
 *   <li>{@code /sorcery awakening reset} makes you a Human who never ate a relic</li>
 *   <li>{@code /sorcery awakening sorcerer} makes you a Sorcerer at once</li>
 * </ul>
 * It exists because the real {@code /sorcery inspect} and
 * {@code /sorcery set path} arrive with step 1.4. Delete this class then.
 * <p>
 * Minecraft's command system merges commands that share a first word, so
 * this can sit next to another {@code /sorcery} command without a clash.
 */
public final class AwakeningCommand {

    /** Vanilla's "game master" level, the same level {@code /give} needs. */
    private static final int OPERATOR_LEVEL = 2;

    private AwakeningCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("sorcery").then(
                        Commands.literal("awakening")
                                .requires(source -> source.hasPermission(OPERATOR_LEVEL))
                                .then(Commands.literal("status").executes(context -> status(context.getSource())))
                                .then(Commands.literal("reset").executes(context -> reset(context.getSource())))
                                .then(Commands.literal("sorcerer").executes(context -> makeSorcerer(context.getSource())))));
    }

    private static int status(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        AwakeningStore store = AwakeningStore.get();
        boolean relicEaten = store.hasEatenRelic(player);
        boolean sorcerer = store.isSorcerer(player);
        source.sendSuccess(() -> Component.literal(
                "Path: " + (sorcerer ? "Sorcerer" : "Human") + ", relic eaten: " + (relicEaten ? "yes" : "no")), false);
        return 1;
    }

    private static int reset(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        AwakeningStore store = AwakeningStore.get();
        store.setRelicEaten(player, false);
        store.setSorcerer(player, false);
        source.sendSuccess(() -> Component.literal("Awakening reset: Human, no relic eaten."), false);
        return 1;
    }

    private static int makeSorcerer(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        AwakeningStore.get().setSorcerer(player, true);
        source.sendSuccess(() -> Component.literal("You are now a Sorcerer."), false);
        return 1;
    }
}
