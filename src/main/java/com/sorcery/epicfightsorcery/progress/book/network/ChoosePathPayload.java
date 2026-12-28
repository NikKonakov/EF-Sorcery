package com.sorcery.epicfightsorcery.progress.book.network;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: "I confirmed this card on the Path tab".
 * It is only a request. The server checks it and may refuse.
 */
public record ChoosePathPayload(SorceryPath path) implements CustomPacketPayload {

    public static final Type<ChoosePathPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "choose_path"));

    public static final StreamCodec<FriendlyByteBuf, ChoosePathPayload> STREAM_CODEC =
            CustomPacketPayload.codec(ChoosePathPayload::write, ChoosePathPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeEnum(this.path);
    }

    private static ChoosePathPayload read(FriendlyByteBuf buf) {
        return new ChoosePathPayload(buf.readEnum(SorceryPath.class));
    }

    @Override
    public Type<ChoosePathPayload> type() {
        return TYPE;
    }
}
