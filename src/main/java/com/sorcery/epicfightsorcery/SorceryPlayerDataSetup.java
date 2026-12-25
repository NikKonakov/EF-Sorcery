package com.sorcery.epicfightsorcery;

import com.sorcery.epicfightsorcery.command.OldNames;
import com.sorcery.epicfightsorcery.command.SorceryCommand;
import com.sorcery.epicfightsorcery.config.OldConfigKeys;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryDataEvents;
import com.sorcery.epicfightsorcery.network.SorceryPayloads;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Switches on everything from roadmap milestone M1: the saved player data, its packet, the
 * config file, the events that keep the data correct, and the {@code /sorcery} command.
 * <p>
 * It is one call in the mod constructor, so the entry point stays short.
 * <p>
 * NeoForge has two event buses. The <b>mod bus</b> ({@code modEventBus}) carries start-up
 * events such as registration; it belongs to this mod. The <b>game bus</b>
 * ({@code NeoForge.EVENT_BUS}) carries what happens while the game runs: ticks, deaths, logins,
 * commands.
 */
final class SorceryPlayerDataSetup {
    private SorceryPlayerDataSetup() {}

    static void init(IEventBus modEventBus, ModContainer modContainer) {
        // The two data attachments (step 1.2).
        SorceryAttachments.REGISTRY.register(modEventBus);
        // The state packet (step 1.3).
        modEventBus.addListener(SorceryPayloads::register);
        // config/epicfight_sorcery-server.toml (step 1.5). SERVER means: the server's values
        // win and are sent to every client that joins.
        // Before NeoForge reads the file: what somebody has changed in an older one stays.
        OldConfigKeys.bringOver(FMLPaths.CONFIGDIR.get().resolve(SorceryConfig.FILE_NAME));
        modContainer.registerConfig(ModConfig.Type.SERVER, SorceryConfig.SPEC);
        // Death, login, respawn, tracking and the per-tick sync (steps 1.2 and 1.3).
        SorceryDataEvents.register(NeoForge.EVENT_BUS);
        // /sorcery (step 1.4).
        NeoForge.EVENT_BUS.addListener(SorceryCommand::register);
        NeoForge.EVENT_BUS.addListener(OldNames::onCommand);
    }
}
