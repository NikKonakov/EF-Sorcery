package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.book.BookState;

/**
 * The client's copy of the book state, as last sent by the server.
 * <p>
 * It is a plain holder on purpose: no Minecraft client classes, so the
 * packet handler in common code can name it safely. The screen and the "!"
 * icon read it every frame; nothing on the client ever changes it by itself.
 */
public final class ClientBookState {

    private static BookState state = BookState.EMPTY;

    public static BookState get() {
        return state;
    }

    public static void set(BookState newState) {
        state = newState;
    }

    /** Back to "nothing known", for when the player leaves a world. */
    public static void reset() {
        state = BookState.EMPTY;
    }

    private ClientBookState() {
    }
}
