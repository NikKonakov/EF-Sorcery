package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: the jump key went down out of the crouch, or came up again ({@link CrouchJump}). Whether a move
 * begins, and whether letting go still stops it, the server decides ({@link SpecialMoves#jumpKey}).
 */
public record CrouchJumpPayload(boolean held) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:crouch_jump}. */
    public static final Type<CrouchJumpPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "crouch_jump"));

    public static final StreamCodec<FriendlyByteBuf, CrouchJumpPayload> STREAM_CODEC =
        CustomPacketPayload.codec(CrouchJumpPayload::write, CrouchJumpPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(held);
    }

    private static CrouchJumpPayload read(FriendlyByteBuf buffer) {
        return new CrouchJumpPayload(buffer.readBoolean());
    }

    @Override
    public Type<CrouchJumpPayload> type() {
        return TYPE;
    }
}
