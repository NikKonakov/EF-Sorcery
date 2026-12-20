package com.sorcery.epicfightsorcery.network;

import com.sorcery.epicfightsorcery.book.SorceryBook;
import com.sorcery.epicfightsorcery.ce.BufferCharge;
import com.sorcery.epicfightsorcery.data.SorceryView;
import com.sorcery.epicfightsorcery.feat.FeatNetwork;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers every packet of the mod, in this one place and under one version, and says what
 * happens when the state packet arrives.
 * <p>
 * The mod's packets:
 * <ul>
 *   <li>server to client: {@code state}, a player's synced state ({@link SorceryStatePayload});
 *       {@code feat_earned}, the moment a feat is earned;</li>
 *   <li>client to server: {@code charge_key}, the Charge key went down or came up;
 *       {@code choose_path} and {@code book_opened}, the book's two.</li>
 * </ul>
 * State that clients must know does not get a packet of its own: it becomes a field of
 * {@code SorceryView}, which the state packet carries. A packet of its own is for a moment
 * (something that happens once, like earning a feat) or for input from a client. A feature that
 * needs one registers it from {@link #register}, as the classes below do; it never asks NeoForge
 * for a registrar of its own.
 */
public final class SorceryPayloads {
    private SorceryPayloads() {}

    /**
     * The version of the mod's packets, the only such number in the mod. A client and a server
     * with different versions refuse to connect instead of misreading each other, so raise it
     * whenever any payload's layout changes, and when an enum that a payload sends gains,
     * loses or reorders a value (enums travel as their position in the list).
     */
    private static final String PROTOCOL_VERSION = "2";

    /** Listener for the mod event bus. */
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        // playToClient: this packet only ever travels from the server to a client.
        registrar.playToClient(SorceryStatePayload.TYPE, SorceryStatePayload.STREAM_CODEC, SorceryPayloads::handleState);
        // Step 2.3: "you earned this feat", which shows the toast.
        FeatNetwork.register(registrar);
        // Step 2.6: "the Charge key went down or came up", from a client to the server.
        BufferCharge.registerPayloads(registrar);
        // Milestone M7: "I opened the book" and "I confirmed this path card", from a client to the server.
        SorceryBook.registerPayloads(registrar);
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
