package com.sorcery.epicfightsorcery.energy.focus;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to the player's own client: what the display of the Focus cannot see from the number alone
 * ({@link FocusSigns}). Sent when the energy key goes on or off for what he does now or next, with every gain, and when something did not come for want of Focus.
 * Nobody else is told: whether somebody's key is on is his own business.
 *
 * @param keyOn        the energy key is on for what he does now or next ({@link FocusSigns#showsKeyOn})
 * @param mixTicksLeft how long the mix of attack and defence still runs, in game ticks; 0 when it does not
 * @param gain         what the Focus has just grown by, 0 to 1; 0 when the packet is only about the key
 * @param doubled      that gain was doubled by the mix
 * @param needed       what the Focus would have had to hold for the part that has just not come, 0 to 1; 0 when the packet is not about that
 * @param held         what it holds of that. The number of the Focus itself may arrive a moment later
 */
public record FocusSignsPayload(boolean keyOn, int mixTicksLeft, float gain, boolean doubled, float needed, float held) implements CustomPacketPayload {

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
        buffer.writeFloat(needed);
        buffer.writeFloat(held);
    }

    private static FocusSignsPayload read(FriendlyByteBuf buffer) {
        return new FocusSignsPayload(buffer.readBoolean(), buffer.readVarInt(), buffer.readFloat(), buffer.readBoolean(), buffer.readFloat(), buffer.readFloat());
    }

    @Override
    public Type<FocusSignsPayload> type() {
        return TYPE;
    }
}
