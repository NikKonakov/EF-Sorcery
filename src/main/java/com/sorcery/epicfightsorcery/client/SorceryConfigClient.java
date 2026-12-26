package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The settings screen for the mod's numbers (the author's scheme of 2026-12-22: "mostly config
 * commands, in a config mode of their own").
 * <p>
 * The screen is NeoForge's own {@link ConfigurationScreen}, which builds itself from the
 * config: every section and every value with a name and a tooltip from the language file
 * ({@code epicfight_sorcery.configuration.*}). Nothing is drawn by this mod. It opens two ways:
 * <ul>
 *   <li>{@code /sorcery config}, typed in the game. This is a client command: NeoForge tries a
 *       typed command on the client first and sends it to the server only when the client does
 *       not know it. The client knows this one form, the test switch {@code /sorcery test
 *       blocks} ({@code client/dig/BattleDig}) and {@code /sorcery test lightning}
 *       ({@code client/book/CrackCommand}); every other {@code /sorcery} command, {@code
 *       /sorcery config profile} too, goes to the server as before.</li>
 *   <li>The Mods list: Epic Fight: Sorcery, Config.</li>
 * </ul>
 * The mod's config is a server config. NeoForge's screen lets it be edited only inside a
 * singleplayer world, where the player is the server; a change counts at once and is written
 * to the file when the screen closes. On somebody else's server the command says where the
 * file is instead.
 * <p>
 * {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client, so it may
 * use client-only classes such as {@link Minecraft}. A dedicated server never sees it.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class SorceryConfigClient {

    /** This mod as NeoForge knows it; the settings screen is built for it. Set once, in the constructor. */
    private static ModContainer mod;

    /**
     * Set by the command, read by the next client tick. The chat screen that sent the command
     * closes itself right after the command ran, and would close the settings screen with it,
     * so the screen is opened a moment later, once the chat is gone.
     */
    private static boolean openOnNextTick;

    public SorceryConfigClient(ModContainer modContainer) {
        mod = modContainer;
        // The "Config" button of the Mods list.
        modContainer.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        NeoForge.EVENT_BUS.addListener(SorceryConfigClient::registerCommands);
        NeoForge.EVENT_BUS.addListener(SorceryConfigClient::onClientTick);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (openOnNextTick && minecraft.screen == null) {
            openOnNextTick = false;
            if (minecraft.player != null) {
                minecraft.setScreen(new ConfigurationScreen(mod, null));
            }
        }
    }

    private static void registerCommands(RegisterClientCommandsEvent event) {
        // The same permission as the server's /sorcery: level 2. A player below it does not
        // have this command on the client either; their line goes to the server, which refuses it.
        event.getDispatcher().register(Commands.literal("sorcery")
            .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("config")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(context -> open(context.getSource()))));
    }

    private static int open(CommandSourceStack source) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getSingleplayerServer() == null) {
            // Somebody else's server: its values are its own to change.
            source.sendSuccess(() -> Component.literal("The mod's numbers belong to the server you are on. They are in its file config/"
                + SorceryConfig.FILE_NAME + "; the balance profile can be switched there with /sorcery config profile balanced|canon."), false);
            return 1;
        }
        openOnNextTick = true;
        return 1;
    }
}
