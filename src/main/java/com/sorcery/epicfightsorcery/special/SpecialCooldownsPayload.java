package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: every special of this player that has to wait ({@link SpecialCooldowns}). Sent to that player only, and only when the
 * list changes; the client counts down by itself, by the same clock of the level.
 *
 * @param waiting all of them, also those that were known already; empty = none has to wait
 */
public record SpecialCooldownsPayload(List<SpecialCooldown> waiting) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:special_cooldowns}. */
    public static final Type<SpecialCooldownsPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "special_cooldowns"));

    public static final StreamCodec<FriendlyByteBuf, SpecialCooldownsPayload> STREAM_CODEC =
        CustomPacketPayload.codec(SpecialCooldownsPayload::write, SpecialCooldownsPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeCollection(waiting, (out, one) -> {
            out.writeEnum(one.move());
            out.writeLong(one.begunAt());
            out.writeVarInt(one.ticks());
        });
    }

    private static SpecialCooldownsPayload read(FriendlyByteBuf buffer) {
        return new SpecialCooldownsPayload(List.copyOf(buffer.readCollection(ArrayList::new,
            in -> new SpecialCooldown(in.readEnum(SpecialMove.class), in.readLong(), in.readVarInt()))));
    }

    @Override
    public Type<SpecialCooldownsPayload> type() {
        return TYPE;
    }
}
