package com.sorcery.epicfightsorcery.progress.book.network;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: "I said yes to this fighting style in the book".
 * It is only a request. The server checks it and may refuse.
 */
public record ChooseStylePayload(FightingStyle style) implements CustomPacketPayload {

    public static final Type<ChooseStylePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "choose_style"));

    public static final StreamCodec<FriendlyByteBuf, ChooseStylePayload> STREAM_CODEC =
            CustomPacketPayload.codec(ChooseStylePayload::write, ChooseStylePayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeEnum(this.style);
    }

    private static ChooseStylePayload read(FriendlyByteBuf buf) {
        return new ChooseStylePayload(buf.readEnum(FightingStyle.class));
    }

    @Override
    public Type<ChooseStylePayload> type() {
        return TYPE;
    }
}
