package com.sorcery.epicfightsorcery.client.charge;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.focus.ChargeKeyPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Client-only entry point for the energy key (once the Charge key, roadmap step 2.6). It registers the
 * key and tells the server when the key goes down and when it comes up. Nothing else: what a press means is
 * decided by the server ({@code energy/focus/EnergyKey}).
 * <p>
 * {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class SorceryChargeClient {

    /** What the server was last told, and for which player entity it was told. */
    private static boolean sentHeld;
    private static LocalPlayer sentFor;

    public SorceryChargeClient(IEventBus modEventBus) {
        modEventBus.addListener(SorceryChargeClient::registerKeys);
        // Before Epic Fight sends the skills of this tick: of two keys pressed at once the server has to hear of this one first.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, SorceryChargeClient::onClientTick);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(ChargeKey.CHARGE);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            // Not in a world.
            sentHeld = false;
            sentFor = null;
            return;
        }
        // isDown() is false while a screen is open, so opening the inventory lets the key go.
        // A Human has no Focus to put into a blow, so their key presses are not sent at all.
        boolean held = ChargeKey.CHARGE.isDown() && SorceryPlayers.view(player).isSorcerer();

        // A new player entity appears after joining, respawning or changing dimension. The server
        // may remember the old state or may have forgotten it, so it is told again either way.
        boolean newPlayer = player != sentFor;
        if (newPlayer || held != sentHeld) {
            sentFor = player;
            sentHeld = held;
            PacketDistributor.sendToServer(new ChargeKeyPayload(held));
        }
    }
}
