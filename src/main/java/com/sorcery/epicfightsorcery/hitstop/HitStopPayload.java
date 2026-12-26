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
 * @param attackerId   the network id of the attacker
 * @param holdsHim     false = only the target is held
 * @param targetId     the network id of the one who was hit
 * @param milliseconds how long they are held
 * @param heavy        the target folds over before he is held, and shudders ({@code special/HeavyImpact})
 * @param from         when the hold begins
 */
public record HitStopPayload(int attackerId, boolean holdsHim, int targetId, int milliseconds, boolean heavy, From from) implements CustomPacketPayload {

    /**
     * The hold waits for a picture of the attacker's clip: the blow has touched, but the limb is still on its way
     * ({@code fist/StruckPicture}).
     *
     * @param clip         Epic Fight's number of the clip; {@link #AT_ONCE} has none
     * @param milliseconds of the picture on the clip's own timeline
     */
    public record From(int clip, int milliseconds) {
        /** The hold begins when the message arrives. */
        public static final From AT_ONCE = new From(-1, 0);

        public boolean isAtOnce() {
            return clip < 0;
        }

        public float seconds() {
            return milliseconds / 1000.0F;
        }
    }

    /** The packet's name on the wire: {@code epicfight_sorcery:hit_stop}. */
    public static final Type<HitStopPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "hit_stop"));

    public static final StreamCodec<FriendlyByteBuf, HitStopPayload> STREAM_CODEC =
        CustomPacketPayload.codec(HitStopPayload::write, HitStopPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeInt(attackerId);
        buffer.writeBoolean(holdsHim);
        buffer.writeInt(targetId);
        buffer.writeVarInt(milliseconds);
        buffer.writeBoolean(heavy);
        buffer.writeInt(from.clip());
        buffer.writeVarInt(from.milliseconds());
    }

    private static HitStopPayload read(FriendlyByteBuf buffer) {
        return new HitStopPayload(buffer.readInt(), buffer.readBoolean(), buffer.readInt(), buffer.readVarInt(), buffer.readBoolean(),
            new From(buffer.readInt(), buffer.readVarInt()));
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
