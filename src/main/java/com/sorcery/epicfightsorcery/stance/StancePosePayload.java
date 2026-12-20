package com.sorcery.epicfightsorcery.stance;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: "this player is taking the battle-mode stance now" or "this player's stance
 * is over". The client shows or drops the stance pose from it.
 * <p>
 * It is sent to the player it is about and to every player who sees them, and only when the
 * answer changes, so one stance costs two packets per watcher.
 *
 * @param entityId which player it is about (the network id of the player entity)
 * @param shown    true while the stance is winding up
 */
public record StancePosePayload(int entityId, boolean shown) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:stance_pose}. */
    public static final Type<StancePosePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "stance_pose"));

    public static final StreamCodec<FriendlyByteBuf, StancePosePayload> STREAM_CODEC =
        CustomPacketPayload.codec(StancePosePayload::write, StancePosePayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeBoolean(shown);
    }

    private static StancePosePayload read(FriendlyByteBuf buffer) {
        return new StancePosePayload(buffer.readVarInt(), buffer.readBoolean());
    }

    @Override
    public Type<StancePosePayload> type() {
        return TYPE;
    }
}
