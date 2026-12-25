package com.sorcery.epicfightsorcery.hitstop;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: "hold the picture of these fighters for this long". It goes to every player
 * who sees the target, so everyone on a server sees the same hit-stop.
 *
 * @param attackerId   the network id of the attacker, or {@link #NOBODY} when only the target is held
 * @param targetId     the network id of the one who was hit
 * @param milliseconds how long both are held
 * @param heavy        the target folds over before he is held, and shudders ({@link HitKind#HEAVY})
 */
public record HitStopPayload(int attackerId, int targetId, int milliseconds, boolean heavy) implements CustomPacketPayload {

    /** In place of the attacker's id: the attacker is not held. */
    public static final int NOBODY = -1;

    /** The packet's name on the wire: {@code epicfight_sorcery:hit_stop}. */
    public static final Type<HitStopPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "hit_stop"));

    public static final StreamCodec<FriendlyByteBuf, HitStopPayload> STREAM_CODEC =
        CustomPacketPayload.codec(HitStopPayload::write, HitStopPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeInt(attackerId);
        buffer.writeInt(targetId);
        buffer.writeVarInt(milliseconds);
        buffer.writeBoolean(heavy);
    }

    private static HitStopPayload read(FriendlyByteBuf buffer) {
        return new HitStopPayload(buffer.readInt(), buffer.readInt(), buffer.readVarInt(), buffer.readBoolean());
    }

    /** The same length in seconds, never more than {@link HitStopRules#MAX_SECONDS}, whatever arrived. */
    public float seconds() {
        return Math.max(0.0F, Math.min(HitStopRules.MAX_SECONDS, milliseconds / 1000.0F));
    }

    @Override
    public Type<HitStopPayload> type() {
        return TYPE;
    }
}
