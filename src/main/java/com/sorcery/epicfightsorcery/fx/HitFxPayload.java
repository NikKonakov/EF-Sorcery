package com.sorcery.epicfightsorcery.fx;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: a Sorcerer's melee hit has landed, for the contact effect. Like
 * {@link FocusFxPayload} it carries no rule: the damage was already dealt when it is sent.
 * <p>
 * It is sent once per hit that dealt damage, to the attacker and to every player who sees the
 * attacker. A Human's hits are not sent: they have no cursed energy to show.
 *
 * @param attackerId the network id of the attacking player
 * @param targetId   the network id of the entity that was hit
 * @param actionId   what the attack was: the registry name of Epic Fight's attack animation, or
 *                   {@code epicfight_sorcery:vanilla_melee} for a vanilla punch or swing made
 *                   outside battle mode, or {@code epicfight_sorcery:unknown_action} when Epic
 *                   Fight named no animation
 * @param hitOrdinal which hit of that attack this is, counted by the server from 1 (see
 *                   {@code FocusFxTracker.hitOrdinal}; it is a count of landed hits, not Epic
 *                   Fight's own phase number)
 * @param outcome    the kind of hit
 * @param focusSpent the Focus the hit spent, 0 to 1; 0 for a hit that was not charged
 * @param damage     the final damage, after the target's armor
 * @param killed     true when the hit killed the target
 * @param x          where the hit touched the target, in world coordinates. This is an estimate:
 *                   the point where the straight line from the attacker's chest to the middle
 *                   of the target enters the target's bounding box. The server does not know
 *                   where the fist of the animation was.
 * @param y          see {@code x}
 * @param z          see {@code x}
 * @param dirX       the direction of the hit, from the attacker toward the target, as a vector
 *                   of length 1
 * @param dirY       see {@code dirX}
 * @param dirZ       see {@code dirX}
 * @param tick       the server's game time of the hit
 * @param seed       a random number made once on the server, so that every client can draw the
 *                   same "random" variation of the effect
 */
public record HitFxPayload(int attackerId, int targetId, ResourceLocation actionId, int hitOrdinal, HitFxOutcome outcome,
                           float focusSpent, float damage, boolean killed, double x, double y, double z,
                           float dirX, float dirY, float dirZ, long tick, int seed)
        implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:hit_fx}. */
    public static final Type<HitFxPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "hit_fx"));

    public static final StreamCodec<FriendlyByteBuf, HitFxPayload> STREAM_CODEC =
        CustomPacketPayload.codec(HitFxPayload::write, HitFxPayload::read);

    // Reading must take the values in exactly the order they were written.

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(attackerId);
        buffer.writeVarInt(targetId);
        buffer.writeResourceLocation(actionId);
        buffer.writeVarInt(hitOrdinal);
        buffer.writeEnum(outcome);
        buffer.writeFloat(focusSpent);
        buffer.writeFloat(damage);
        buffer.writeBoolean(killed);
        buffer.writeDouble(x);
        buffer.writeDouble(y);
        buffer.writeDouble(z);
        buffer.writeFloat(dirX);
        buffer.writeFloat(dirY);
        buffer.writeFloat(dirZ);
        buffer.writeLong(tick);
        buffer.writeInt(seed);
    }

    private static HitFxPayload read(FriendlyByteBuf buffer) {
        return new HitFxPayload(buffer.readVarInt(), buffer.readVarInt(), buffer.readResourceLocation(), buffer.readVarInt(),
            buffer.readEnum(HitFxOutcome.class), buffer.readFloat(), buffer.readFloat(), buffer.readBoolean(),
            buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
            buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readLong(), buffer.readInt());
    }

    @Override
    public Type<HitFxPayload> type() {
        return TYPE;
    }
}
