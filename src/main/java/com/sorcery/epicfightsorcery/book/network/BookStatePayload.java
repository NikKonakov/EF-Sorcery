package com.sorcery.epicfightsorcery.book.network;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.book.BookState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: "this is what your book shows now".
 * <p>
 * Stand-in for the sync payload of roadmap step 1.3. Once that payload
 * carries path, CE steps, stage and feats, the book can read the client copy
 * of the player data instead and this packet can go.
 */
public record BookStatePayload(BookState state) implements CustomPacketPayload {

    public static final Type<BookStatePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "book_state"));

    // A StreamCodec turns the record into bytes and back. codec(write, read) builds one from two methods.
    public static final StreamCodec<FriendlyByteBuf, BookStatePayload> STREAM_CODEC =
            CustomPacketPayload.codec(BookStatePayload::write, BookStatePayload::read);

    private void write(FriendlyByteBuf buf) {
        this.state.write(buf);
    }

    private static BookStatePayload read(FriendlyByteBuf buf) {
        return new BookStatePayload(BookState.read(buf));
    }

    @Override
    public Type<BookStatePayload> type() {
        return TYPE;
    }
}
