package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.book.BookState;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.SorceryView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * What the book shows right now, built from the client's copy of the player
 * data ({@link SorceryView}) of your own player.
 * <p>
 * The screen and the "!" icon ask every frame. Building a snapshot every
 * frame would be wasteful, so the last one is kept and looked at again only
 * when the server has sent a new view.
 * <p>
 * The screen rebuilds its buttons when it gets a different snapshot object.
 * A view also changes when only cursed energy or the Focus changes, which
 * are not in the snapshot: {@link ClientEnergy} reads them. So a new view that gives an equal snapshot keeps
 * the old object, and the open book is left alone.
 * <p>
 * Client only: it uses {@link Minecraft}. Nothing outside the {@code client}
 * package may name this class.
 */
public final class ClientBookState {

    /** The view the kept snapshot was built from, or null when there is none. */
    private static SorceryView lastView;
    private static BookState state = BookState.EMPTY;

    public static BookState get() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            // Not in a world: forget the last world's book.
            lastView = null;
            state = BookState.EMPTY;
            return state;
        }
        SorceryView view = SorceryPlayers.view(player);
        if (view != lastView) {
            lastView = view;
            BookState next = BookState.fromView(view);
            // BookState is a record, so equals compares what it holds, value by value.
            if (!next.equals(state)) {
                state = next;
            }
        }
        return state;
    }

    /** Builds the snapshot again at the next call. Only the stand-in needs it ({@code book/StandInStyle}). */
    static void refresh() {
        lastView = null;
    }

    private ClientBookState() {
    }
}
