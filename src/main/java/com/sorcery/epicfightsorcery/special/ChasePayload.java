package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: "your hit has landed, the key gives this leap now", or "no leap any more".
 * Epic Fight asks the skill on the player's own client before it sends a press, so the client has
 * to know. Sent to that player only, and only when the answer changes.
 *
 * @param next the leap, or empty for none
 */
public record ChasePayload(Optional<SpecialMove> next) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:chase}. */
    public static final Type<ChasePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "chase"));

    public static final StreamCodec<FriendlyByteBuf, ChasePayload> STREAM_CODEC =
        CustomPacketPayload.codec(ChasePayload::write, ChasePayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeOptional(next, FriendlyByteBuf::writeEnum);
    }

    private static ChasePayload read(FriendlyByteBuf buffer) {
        return new ChasePayload(buffer.readOptional(in -> in.readEnum(SpecialMove.class)));
    }

    @Override
    public Type<ChasePayload> type() {
        return TYPE;
    }
}
