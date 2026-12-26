package com.sorcery.epicfightsorcery.ce;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to the player's own client: what the display of the Focus cannot see from the number alone
 * ({@link FocusSigns}). Sent when the energy key goes on or off for what he does now or next, and with every gain.
 * Nobody else is told: whether somebody's key is on is his own business.
 *
 * @param keyOn        the energy key is on for what he does now or next ({@link FocusSigns#showsKeyOn})
 * @param mixTicksLeft how long the mix of attack and defence still runs, in game ticks; 0 when it does not
 * @param gain         what the Focus has just grown by, 0 to 1; 0 when the packet is only about the key
 * @param doubled      that gain was doubled by the mix
 */
public record FocusSignsPayload(boolean keyOn, int mixTicksLeft, float gain, boolean doubled) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:focus_signs}. */
    public static final Type<FocusSignsPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "focus_signs"));

    public static final StreamCodec<FriendlyByteBuf, FocusSignsPayload> STREAM_CODEC =
        CustomPacketPayload.codec(FocusSignsPayload::write, FocusSignsPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(keyOn);
        buffer.writeVarInt(mixTicksLeft);
        buffer.writeFloat(gain);
        buffer.writeBoolean(doubled);
    }

    private static FocusSignsPayload read(FriendlyByteBuf buffer) {
        return new FocusSignsPayload(buffer.readBoolean(), buffer.readVarInt(), buffer.readFloat(), buffer.readBoolean());
    }

    @Override
    public Type<FocusSignsPayload> type() {
        return TYPE;
    }
}
