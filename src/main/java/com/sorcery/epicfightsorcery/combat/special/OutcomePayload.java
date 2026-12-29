package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: "this player's special has hit" (or was blocked, or begins anew). How long he stands open
 * after it depends on that, and only the server knows it, while every computer plays the clip by itself. Sent
 * to the player and to everybody who sees him, and only when it changes.
 *
 * @param entityId     the player whose special it is
 * @param milliseconds for so long his clip waits because the blow was a Black Flash ({@link BlackFlash}); 0 when it was not
 */
public record OutcomePayload(int entityId, BlowOutcome outcome, int milliseconds) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:special_outcome}. */
    public static final Type<OutcomePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "special_outcome"));

    public static final StreamCodec<FriendlyByteBuf, OutcomePayload> STREAM_CODEC =
        CustomPacketPayload.codec(OutcomePayload::write, OutcomePayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeEnum(outcome);
        buffer.writeVarInt(milliseconds);
    }

    private static OutcomePayload read(FriendlyByteBuf buffer) {
        return new OutcomePayload(buffer.readVarInt(), buffer.readEnum(BlowOutcome.class), buffer.readVarInt());
    }

    public float flashSeconds() {
        return milliseconds / 1000.0F;
    }

    @Override
    public Type<OutcomePayload> type() {
        return TYPE;
    }
}
