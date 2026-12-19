package com.sorcery.epicfightsorcery.book.network;

import com.sorcery.epicfightsorcery.book.SorceryBook;
import com.sorcery.epicfightsorcery.client.book.ClientBookState;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers the book's three packets with NeoForge.
 * <p>
 * NeoForge runs each handler on the game's main thread, so handlers may
 * touch game state directly.
 */
public final class BookNetwork {

    /** Both sides must use the same version, or the connection is refused. */
    private static final String PROTOCOL_VERSION = "1";

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);

        registrar.playToClient(BookStatePayload.TYPE, BookStatePayload.STREAM_CODEC, BookNetwork::onBookState);
        registrar.playToServer(ChoosePathPayload.TYPE, ChoosePathPayload.STREAM_CODEC, SorceryBook::onChoosePath);
        registrar.playToServer(BookOpenedPayload.TYPE, BookOpenedPayload.STREAM_CODEC, SorceryBook::onBookOpened);
    }

    /**
     * Runs on the client only. ClientBookState is a plain holder with no
     * Minecraft client classes in it, and Java loads it the first time this
     * method runs, so a dedicated server never loads it.
     */
    private static void onBookState(BookStatePayload payload, IPayloadContext context) {
        ClientBookState.set(payload.state());
    }

    private BookNetwork() {
    }
}
