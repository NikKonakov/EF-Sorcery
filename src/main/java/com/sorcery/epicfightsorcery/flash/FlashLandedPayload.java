package com.sorcery.epicfightsorcery.flash;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: "a Black Flash has landed". It goes to everybody who sees the enemy. Whatever is seen or heard of the blow begins
 * with it; how the picture is held comes in a message of its own ({@code hitstop/HitStopPayload}), as for every hit.
 *
 * @param attackerId   the network id of the fighter
 * @param targetId     the network id of whom he struck
 * @param move         which delivering move it was; its type says what happens to the enemy
 * @param milliseconds how long the picture of the two stands
 */
public record FlashLandedPayload(int attackerId, int targetId, FlashMove move, int milliseconds) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:flash_landed}. */
    public static final Type<FlashLandedPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "flash_landed"));

    public static final StreamCodec<FriendlyByteBuf, FlashLandedPayload> STREAM_CODEC =
        CustomPacketPayload.codec(FlashLandedPayload::write, FlashLandedPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(attackerId);
        buffer.writeVarInt(targetId);
        buffer.writeEnum(move);
        buffer.writeVarInt(milliseconds);
    }

    private static FlashLandedPayload read(FriendlyByteBuf buffer) {
        return new FlashLandedPayload(buffer.readVarInt(), buffer.readVarInt(), buffer.readEnum(FlashMove.class), buffer.readVarInt());
    }

    public float seconds() {
        return milliseconds / 1000.0F;
    }

    @Override
    public Type<FlashLandedPayload> type() {
        return TYPE;
    }
}
