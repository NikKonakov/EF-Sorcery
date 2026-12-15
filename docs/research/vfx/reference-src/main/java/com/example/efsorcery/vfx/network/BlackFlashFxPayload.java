package com.example.efsorcery.vfx.network;

import com.example.efsorcery.vfx.SorceryVfx;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client: "play Black Flash here". One small packet replaces dozens of sendParticles calls.
 * The seed makes every client draw the same bolt shapes.
 */
public record BlackFlashFxPayload(int attackerId, int targetId, double x, double y, double z, long seed)
        implements CustomPacketPayload {

    public static final Type<BlackFlashFxPayload> TYPE = new Type<>(SorceryVfx.id("black_flash_fx"));

    public static final StreamCodec<ByteBuf, BlackFlashFxPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BlackFlashFxPayload::attackerId,
            ByteBufCodecs.VAR_INT, BlackFlashFxPayload::targetId,
            ByteBufCodecs.DOUBLE, BlackFlashFxPayload::x,
            ByteBufCodecs.DOUBLE, BlackFlashFxPayload::y,
            ByteBufCodecs.DOUBLE, BlackFlashFxPayload::z,
            ByteBufCodecs.VAR_LONG, BlackFlashFxPayload::seed,
            BlackFlashFxPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
