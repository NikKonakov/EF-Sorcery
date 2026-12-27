package com.sorcery.epicfightsorcery.energy;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * From a client to the server: he holds the jump key with the skill key, or he has let one of the two go ({@link CursedJump}). The server counts how long itself.
 *
 * @param charges true when he begins to charge
 */
public record CursedJumpPayload(boolean charges) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:cursed_jump}. */
    public static final Type<CursedJumpPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "cursed_jump"));

    public static final StreamCodec<FriendlyByteBuf, CursedJumpPayload> STREAM_CODEC =
        CustomPacketPayload.codec(CursedJumpPayload::write, CursedJumpPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(this.charges);
    }

    private static CursedJumpPayload read(FriendlyByteBuf buffer) {
        return new CursedJumpPayload(buffer.readBoolean());
    }

    @Override
    public Type<CursedJumpPayload> type() {
        return TYPE;
    }
}
