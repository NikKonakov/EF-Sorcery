package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: what the special key may follow right now. "Your hit has landed, the key gives
 * this leap", "you have just parried", or neither of the two any more. Epic Fight asks the skill on
 * the player's own client before it sends a press, so the client has to know. Sent to that player
 * only, and only when the answer changes.
 * <p>
 * This is the one packet for that question. Something new that opens the way for a special gets a
 * value here and no packet of its own.
 *
 * @param next       the leap of Mahito's chase, or empty for none
 * @param parryClip  the registry name of the recoil clip of a parry, or empty for none. A special
 *                   may follow while the player is in this clip. The name travels and not a plain
 *                   yes, so that the client itself sees when the clip is over
 */
public record ChasePayload(Optional<SpecialMove> next, Optional<String> parryClip) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:chase}. */
    public static final Type<ChasePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "chase"));

    public static final StreamCodec<FriendlyByteBuf, ChasePayload> STREAM_CODEC =
        CustomPacketPayload.codec(ChasePayload::write, ChasePayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeOptional(next, FriendlyByteBuf::writeEnum);
        buffer.writeOptional(parryClip, FriendlyByteBuf::writeUtf);
    }

    private static ChasePayload read(FriendlyByteBuf buffer) {
        return new ChasePayload(buffer.readOptional(in -> in.readEnum(SpecialMove.class)),
            buffer.readOptional(FriendlyByteBuf::readUtf));
    }

    @Override
    public Type<ChasePayload> type() {
        return TYPE;
    }
}
