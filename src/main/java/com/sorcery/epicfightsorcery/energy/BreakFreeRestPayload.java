package com.sorcery.epicfightsorcery.energy;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to the player's own client: he broke free at this game time, and the skill rests from then on
 * ({@link BreakFree}). His client needs it to leave the dodge key to Epic Fight while the skill rests.
 *
 * @param usedAt the game time of the level in ticks
 */
public record BreakFreeRestPayload(long usedAt) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:break_free_rest}. */
    public static final Type<BreakFreeRestPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "break_free_rest"));

    public static final StreamCodec<FriendlyByteBuf, BreakFreeRestPayload> STREAM_CODEC =
        CustomPacketPayload.codec(BreakFreeRestPayload::write, BreakFreeRestPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeLong(usedAt);
    }

    private static BreakFreeRestPayload read(FriendlyByteBuf buffer) {
        return new BreakFreeRestPayload(buffer.readLong());
    }

    @Override
    public Type<BreakFreeRestPayload> type() {
        return TYPE;
    }
}
