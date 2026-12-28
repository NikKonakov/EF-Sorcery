package com.sorcery.epicfightsorcery.combat.hitstop;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: "hold the picture of these fighters for this long". It goes to every player
 * who sees the target, so everyone on a server sees the same hit-stop. It is also how a client learns that a blow has
 * landed, for the picture of it: a hold of 0 milliseconds holds nobody and is drawn all the same.
 *
 * @param attackerId   the network id of the attacker
 * @param holdsHim     false = only the target is held
 * @param targetId     the network id of the one who was hit
 * @param milliseconds how long they are held
 * @param heavy        the target folds over before he is held, and shudders ({@code combat/special/HeavyImpact})
 * @param from         when the hold begins
 * @param look         what the picture of the blow is made of
 */
public record HitStopPayload(int attackerId, boolean holdsHim, int targetId, int milliseconds, boolean heavy, From from,
                             Look look) implements CustomPacketPayload {

    /**
     * The hold waits for a picture of the attacker's clip: the blow has touched, but the limb is still on its way
     * ({@code combat/fist/StruckPicture}).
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

    /**
     * What an effect at the place of the blow has to know ({@code client/fx/StyleHits}).
     *
     * @param style   of the hands that struck; empty for a mob, a weapon and a Human, whose blows the mod does not draw
     * @param kind    how heavy the blow is
     * @param charged it spent Focus
     * @param oneOfMany so many of these come in a second that each is drawn small
     */
    public record Look(Optional<FightingStyle> style, HitKind kind, boolean charged, boolean oneOfMany) {}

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
        buffer.writeOptional(look.style(), FriendlyByteBuf::writeEnum);
        buffer.writeEnum(look.kind());
        buffer.writeBoolean(look.charged());
        buffer.writeBoolean(look.oneOfMany());
    }

    private static HitStopPayload read(FriendlyByteBuf buffer) {
        return new HitStopPayload(buffer.readInt(), buffer.readBoolean(), buffer.readInt(), buffer.readVarInt(), buffer.readBoolean(),
            new From(buffer.readInt(), buffer.readVarInt()),
            new Look(buffer.readOptional(from -> from.readEnum(FightingStyle.class)), buffer.readEnum(HitKind.class), buffer.readBoolean(), buffer.readBoolean()));
    }

    /** The same length in seconds, never more than {@link HitStopRules#longest}, whatever arrived. */
    public float seconds() {
        return Math.max(0.0F, Math.min(HitStopRules.longest(look.kind()), milliseconds / 1000.0F));
    }

    @Override
    public Type<HitStopPayload> type() {
        return TYPE;
    }
}
