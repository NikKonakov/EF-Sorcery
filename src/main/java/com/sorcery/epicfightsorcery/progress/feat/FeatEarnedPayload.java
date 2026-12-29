package com.sorcery.epicfightsorcery.progress.feat;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: "you have just earned this feat". The client shows a toast for it.
 * <p>
 * It carries no progress. Which feats a player has travels in the player data's own packet; this
 * one only marks the moment.
 *
 * @param feat the id of the feat
 */
public record FeatEarnedPayload(ResourceLocation feat) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:feat_earned}. */
    public static final Type<FeatEarnedPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "feat_earned"));

    public static final StreamCodec<FriendlyByteBuf, FeatEarnedPayload> STREAM_CODEC =
        CustomPacketPayload.codec(FeatEarnedPayload::write, FeatEarnedPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(feat);
    }

    private static FeatEarnedPayload read(FriendlyByteBuf buffer) {
        return new FeatEarnedPayload(buffer.readResourceLocation());
    }

    @Override
    public Type<FeatEarnedPayload> type() {
        return TYPE;
    }
}
