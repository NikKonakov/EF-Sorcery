package com.sorcery.epicfightsorcery.progress.vow.network;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client to server: "this is the Ancient Vow I want to keep", or none. A request: the server asks its own rules and takes the price. */
public record ChooseVowPayload(Optional<AncientVow> vow) implements CustomPacketPayload {

    public static final Type<ChooseVowPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "choose_vow"));

    private static final int LONGEST_ID = 64;

    /** An id nobody knows reads as none, and giving a vow up costs nothing. */
    public static final StreamCodec<FriendlyByteBuf, ChooseVowPayload> STREAM_CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> buffer.writeUtf(payload.vow().map(AncientVow::id).orElse(""), LONGEST_ID),
        buffer -> new ChooseVowPayload(AncientVow.byId(buffer.readUtf(LONGEST_ID))));

    @Override
    public Type<ChooseVowPayload> type() {
        return TYPE;
    }
}
