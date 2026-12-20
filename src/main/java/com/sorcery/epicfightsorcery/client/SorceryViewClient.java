package com.sorcery.epicfightsorcery.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.SorceryView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only debug command {@code /sorceryview [player]}: prints what <b>this client</b> was
 * told about a player. It is how the sync of step 1.3 is checked in game.
 * <p>
 * Compare its output with {@code /sorcery inspect}, which prints what the server has. For your
 * own player the two must agree on path, stage, cursed energy and Buffer. For another player
 * this client is told only the path, the stage and the two pose flags; the numbers are not
 * sent. Flow, Spark and combat time are missing here on purpose: the server never sends them.
 * <p>
 * {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client, so it may
 * use client-only classes such as {@link Minecraft}. A dedicated server never sees it. A client
 * command runs on the client alone and needs no permission.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class SorceryViewClient {

    public SorceryViewClient() {
        NeoForge.EVENT_BUS.addListener(SorceryViewClient::registerCommands);
    }

    private static void registerCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("sorceryview")
            .executes(context -> show(context.getSource(), null))
            .then(Commands.argument("player", StringArgumentType.word())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(visiblePlayerNames(), builder))
                .executes(context -> show(context.getSource(), StringArgumentType.getString(context, "player")))));
    }

    /** @param name the player to look up, or null for yourself */
    private static int show(CommandSourceStack source, String name) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return 0;
        }

        Player target = minecraft.player;
        if (name != null) {
            target = null;
            // The client only has the players it currently sees.
            for (Player candidate : minecraft.level.players()) {
                if (candidate.getGameProfile().getName().equalsIgnoreCase(name)) {
                    target = candidate;
                }
            }
            if (target == null) {
                source.sendFailure(Component.literal("This client does not see a player named " + name + "."));
                return 0;
            }
        }

        SorceryView view = SorceryPlayers.view(target);
        List<String> lines = new ArrayList<>();
        lines.add("What this client knows about " + target.getGameProfile().getName());
        lines.add("Path: " + view.path().id());
        lines.add("Technique stage: " + view.techniqueStage().id());
        lines.add("Divergent Fist hands: " + (view.divergentFist() ? "yes" : "no"));
        lines.add("In the battle-mode stance: " + (view.inStance() ? "yes" : "no"));
        if (view.own().isPresent()) {
            lines.add("Cursed energy: " + String.format(Locale.ROOT, "%.1f", view.cursedEnergy()));
            lines.add("Buffer: " + Math.round(view.buffer() * 100.0F) + "%");
            lines.add("In combat: " + (view.inCombat() ? "yes" : "no"));
        } else {
            lines.add("Cursed energy, Buffer, in combat: not sent. The server sends these only to the player they belong to.");
        }
        if (view.progress().isPresent()) {
            SorceryView.Progress progress = view.progress().get();
            List<String> stepIds = new ArrayList<>();
            for (CeStep step : progress.ceSteps()) {
                stepIds.add(step.id());
            }
            lines.add("CE steps: " + (stepIds.isEmpty() ? "none" : String.join(", ", stepIds)));
            lines.add("Feats: " + progress.feats().size());
            lines.add("Relic eaten: " + (progress.relicEaten() ? "yes" : "no"));
            lines.add("Path chosen in the book: " + (progress.pathChosen() ? "yes" : "no"));
            lines.add("Unseen progress (the book's \"!\"): " + (progress.unseenProgress() ? "yes" : "no"));
        } else {
            lines.add("Progress: not sent. The server sends CE steps and feats only to the player they belong to.");
        }

        String text = String.join("\n", lines);
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static List<String> visiblePlayerNames() {
        List<String> names = new ArrayList<>();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            for (Player player : minecraft.level.players()) {
                names.add(player.getGameProfile().getName());
            }
        }
        return names;
    }
}
