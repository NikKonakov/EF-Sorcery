package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: the block key was pressed in a wind-up that it breaks off ({@link SpecialMoves#feints}). The server looks whether there is
 * still time.
 */
public record FeintPayload() implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:feint}. */
    public static final Type<FeintPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "feint"));

    public static final StreamCodec<FriendlyByteBuf, FeintPayload> STREAM_CODEC = StreamCodec.unit(new FeintPayload());

    @Override
    public Type<FeintPayload> type() {
        return TYPE;
    }
}
