package com.sorcery.epicfightsorcery.cooldown;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.defense.DefenseState.Rest;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: which skills of this player rest now, and from when until when ({@link Cooldowns}). Sent to that player only, and only when
 * something has changed; the client counts by itself, by the same clock of the level.
 *
 * @param rests all that rest, also those that were known already; what is not in it is ready
 */
public record CooldownsPayload(Map<Cooldown, Rest> rests) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:cooldowns}. */
    public static final Type<CooldownsPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "cooldowns"));

    public static final StreamCodec<FriendlyByteBuf, CooldownsPayload> STREAM_CODEC =
        CustomPacketPayload.codec(CooldownsPayload::write, CooldownsPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeMap(this.rests, FriendlyByteBuf::writeEnum, (out, rest) -> {
            out.writeLong(rest.from());
            out.writeLong(rest.until());
        });
    }

    private static CooldownsPayload read(FriendlyByteBuf buffer) {
        return new CooldownsPayload(Map.copyOf(buffer.readMap(in -> in.readEnum(Cooldown.class), in -> new Rest(in.readLong(), in.readLong()))));
    }

    @Override
    public Type<CooldownsPayload> type() {
        return TYPE;
    }
}
