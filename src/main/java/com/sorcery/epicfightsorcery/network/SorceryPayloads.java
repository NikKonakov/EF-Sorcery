package com.sorcery.epicfightsorcery.network;

import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.data.SorceryView;
import com.sorcery.epicfightsorcery.feat.FeatNetwork;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.special.Chasing;
import com.sorcery.epicfightsorcery.testui.TestUi;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers the mod's packets for player state and says what happens when one arrives. Packets
 * of the fight rules (milestone M2) are registered from here too, each by its own class.
 */
public final class SorceryPayloads {
    private SorceryPayloads() {}

    /**
     * The version of this packet set. A client and a server with different versions refuse to
     * connect instead of misreading each other, so raise it whenever a payload's layout changes.
     * <p>
     * "3": the test panel's packet came into main as "2" while the Divergent Fist work, which
     * had also taken "2", was still open. Two different packet sets must not share a number.
     * "4": a row of the test panel says whether it belongs to the short view.
     * "5": the fight log's packet is new.
     * "6": the state packet carries the step of the style ladder and the numbers of its next goal.
     * "7": the state packet says that the book has not shown the awakening yet.
     * "8": Mahito's chase tells the client which leap the key gives.
     */
    private static final String PROTOCOL_VERSION = "8";

    /** Listener for the mod event bus. */
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        // playToClient: this packet only ever travels from the server to a client.
        registrar.playToClient(SorceryStatePayload.TYPE, SorceryStatePayload.STREAM_CODEC, SorceryPayloads::handleState);
        // Step 2.3: "you earned this feat", which shows the toast.
        FeatNetwork.register(registrar);
        // Step 2.6: "the Charge key went down or came up", from a client to the server.
        FocusCharge.registerPayloads(registrar);
        // After the author's review of M2: "you are in a fight" or "you are not", for the combat indicator.
        CombatTracker.registerPayloads(registrar);
        // The test UI: the rows of the test panel, for a player with debug mode on.
        TestUi.registerPayloads(registrar);
        // The fight log: one line at a time, for a player with debug mode on.
        FightLog.registerPayloads(registrar);
        // Mahito's chase: which leap may follow the hit that has just landed.
        Chasing.registerPayloads(registrar);
    }

    /**
     * Runs on the client, on the main thread (NeoForge's default for handlers), when the server
     * sends a player's state. It stores the view on that player's client entity.
     * <p>
     * This method uses no client-only class: {@code context.player()} is the local player, and
     * every entity has a level. That keeps it safe to load on a dedicated server, where it is
     * registered but never called.
     */
    private static void handleState(SorceryStatePayload payload, IPayloadContext context) {
        Player localPlayer = context.player();
        Entity entity = localPlayer.getId() == payload.entityId()
            ? localPlayer
            : localPlayer.level().getEntity(payload.entityId());
        if (entity instanceof Player target) {
            SorceryView previous = target.getData(SorceryAttachments.CLIENT_VIEW);
            target.setData(SorceryAttachments.CLIENT_VIEW, payload.view().keepProgressFrom(previous));
        }
    }
}
