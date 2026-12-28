package com.sorcery.epicfightsorcery.progress.book.network;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: "the player opened the book". The server then clears
 * the "unseen progress" flag in the player data, which hides the "!" icon, and the
 * "awakening unseen" flag, so that the book shows an awakening only once.
 * It carries no data.
 */
public record BookOpenedPayload() implements CustomPacketPayload {

    public static final Type<BookOpenedPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "book_opened"));

    public static final StreamCodec<FriendlyByteBuf, BookOpenedPayload> STREAM_CODEC =
            CustomPacketPayload.codec(BookOpenedPayload::write, BookOpenedPayload::read);

    private void write(FriendlyByteBuf buf) {
        // Nothing to write: the packet's type is the whole message.
    }

    private static BookOpenedPayload read(FriendlyByteBuf buf) {
        return new BookOpenedPayload();
    }

    @Override
    public Type<BookOpenedPayload> type() {
        return TYPE;
    }
}
