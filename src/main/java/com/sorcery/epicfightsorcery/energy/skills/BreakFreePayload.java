package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: the dodge key was pressed in a stun. Whether that breaks him free, and what it costs, is decided
 * by the server ({@link BreakFree}). The three values are what Epic Fight's own request for a dodge carries.
 *
 * @param backward the dodge goes back
 * @param yaw      where the body turns to, in degrees
 * @param way      degrees from where he looks to where he goes ({@code combat/defense/StyleDodgeSkill})
 */
public record BreakFreePayload(boolean backward, float yaw, float way) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:break_free}. */
    public static final Type<BreakFreePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "break_free"));

    public static final StreamCodec<FriendlyByteBuf, BreakFreePayload> STREAM_CODEC =
        CustomPacketPayload.codec(BreakFreePayload::write, BreakFreePayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(backward);
        buffer.writeFloat(yaw);
        buffer.writeFloat(way);
    }

    private static BreakFreePayload read(FriendlyByteBuf buffer) {
        return new BreakFreePayload(buffer.readBoolean(), buffer.readFloat(), buffer.readFloat());
    }

    @Override
    public Type<BreakFreePayload> type() {
        return TYPE;
    }
}
