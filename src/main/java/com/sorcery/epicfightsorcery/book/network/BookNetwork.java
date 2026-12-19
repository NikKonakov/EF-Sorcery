package com.sorcery.epicfightsorcery.book.network;

import com.sorcery.epicfightsorcery.book.SorceryBook;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers the book's two packets with NeoForge. Both travel from the client
 * to the server: "I opened the book" and "I confirmed this path card".
 * <p>
 * Nothing travels the other way here. The book's content reaches the client
 * inside the player data's own packet ({@code SorceryStatePayload}).
 * <p>
 * NeoForge runs each handler on the game's main thread, so handlers may
 * touch game state directly.
 */
public final class BookNetwork {

    /** Both sides must use the same version, or the connection is refused. */
    private static final String PROTOCOL_VERSION = "1";

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);

        registrar.playToServer(ChoosePathPayload.TYPE, ChoosePathPayload.STREAM_CODEC, SorceryBook::onChoosePath);
        registrar.playToServer(BookOpenedPayload.TYPE, BookOpenedPayload.STREAM_CODEC, SorceryBook::onBookOpened);
    }

    private BookNetwork() {
    }
}
