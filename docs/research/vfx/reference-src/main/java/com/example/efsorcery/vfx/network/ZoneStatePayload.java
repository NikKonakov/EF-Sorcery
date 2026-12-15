package com.example.efsorcery.vfx.network;

import com.example.efsorcery.vfx.SorceryVfx;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> client: entity entered or left Zone. Clients then draw the aura on their own every tick. */
public record ZoneStatePayload(int entityId, boolean active) implements CustomPacketPayload {

    public static final Type<ZoneStatePayload> TYPE = new Type<>(SorceryVfx.id("zone_state"));

    public static final StreamCodec<ByteBuf, ZoneStatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ZoneStatePayload::entityId,
            ByteBufCodecs.BOOL, ZoneStatePayload::active,
            ZoneStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
