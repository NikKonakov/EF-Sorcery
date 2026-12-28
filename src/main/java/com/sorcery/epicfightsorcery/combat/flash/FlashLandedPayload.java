package com.sorcery.epicfightsorcery.combat.flash;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: "a Black Flash has landed". It goes to everybody who sees the enemy. Whatever is seen or heard of the blow begins
 * with it; how the picture is held comes in a message of its own ({@code combat/hitstop/HitStopPayload}), as for every hit.
 *
 * @param attackerId   the network id of the fighter
 * @param targetId     the network id of whom he struck
 * @param move         which delivering move it was; empty for the very first one when it came with an ordinary attack
 * @param milliseconds how long the two are held
 * @param inABlow      it came with an ordinary attack and he is still in it: the clip of that attack stands as long as the picture
 * @param standsAt     where on its timeline that clip stands, in milliseconds ({@link FlashHold#standsAt})
 */
public record FlashLandedPayload(int attackerId, int targetId, Optional<FlashMove> move, int milliseconds, boolean inABlow, int standsAt) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:flash_landed}. */
    public static final Type<FlashLandedPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "flash_landed"));

    public static final StreamCodec<FriendlyByteBuf, FlashLandedPayload> STREAM_CODEC =
        CustomPacketPayload.codec(FlashLandedPayload::write, FlashLandedPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(attackerId);
        buffer.writeVarInt(targetId);
        buffer.writeOptional(move, FriendlyByteBuf::writeEnum);
        buffer.writeVarInt(milliseconds);
        buffer.writeBoolean(inABlow);
        buffer.writeVarInt(standsAt);
    }

    private static FlashLandedPayload read(FriendlyByteBuf buffer) {
        return new FlashLandedPayload(buffer.readVarInt(), buffer.readVarInt(), buffer.readOptional(from -> from.readEnum(FlashMove.class)), buffer.readVarInt(),
            buffer.readBoolean(), buffer.readVarInt());
    }

    /** What happens to the enemy. After an ordinary attack he stays near, as after a move out of a series. */
    public FlashMove.Type kind() {
        return move.map(FlashMove::type).orElse(FlashMove.Type.EXTENDER);
    }

    public float seconds() {
        return milliseconds / 1000.0F;
    }

    @Override
    public Type<FlashLandedPayload> type() {
        return TYPE;
    }
}
