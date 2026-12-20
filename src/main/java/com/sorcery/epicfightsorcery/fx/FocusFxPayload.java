package com.sorcery.epicfightsorcery.fx;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: one change in what a Sorcerer is doing with the Focus, for the aura,
 * particles and sound. It carries no rule and changes no game state; a client that ignored it
 * would play the same game, only without the effects.
 * <p>
 * It is sent to the player it is about and to every player who sees them, and only when
 * something changes: a whole charge is two or three packets, a stance is two. A player who
 * comes into view in the middle gets the packets that describe what is going on, with their
 * original {@code tick}.
 *
 * @param entityId      which player it is about (the network id of the player entity)
 * @param sequence      this player's packet number: it only grows, so a client can drop a
 *                      packet that is not newer than the last one it took in
 * @param phase         what changed
 * @param tick          the server's game time at which the phase began ({@code level.getGameTime()};
 *                      a client reads the same clock from its own level)
 * @param durationTicks how long the phase is expected to last: the wind-up's length for
 *                      {@code STANCE_START}, an estimate of the time to a full Focus for
 *                      {@code CHARGE_START}, otherwise 0
 * @param focus         the Focus at that moment, 0 to 1
 */
public record FocusFxPayload(int entityId, int sequence, FocusFxPhase phase, long tick, int durationTicks, float focus)
        implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:focus_fx}. */
    public static final Type<FocusFxPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "focus_fx"));

    public static final StreamCodec<FriendlyByteBuf, FocusFxPayload> STREAM_CODEC =
        CustomPacketPayload.codec(FocusFxPayload::write, FocusFxPayload::read);

    // Reading must take the values in exactly the order they were written.

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeVarInt(sequence);
        buffer.writeEnum(phase);
        buffer.writeLong(tick);
        buffer.writeVarInt(durationTicks);
        buffer.writeFloat(focus);
    }

    private static FocusFxPayload read(FriendlyByteBuf buffer) {
        return new FocusFxPayload(buffer.readVarInt(), buffer.readVarInt(), buffer.readEnum(FocusFxPhase.class),
            buffer.readLong(), buffer.readVarInt(), buffer.readFloat());
    }

    @Override
    public Type<FocusFxPayload> type() {
        return TYPE;
    }
}
