package com.sorcery.epicfightsorcery.combat.flash;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: "this blow is about to be a Black Flash", or that it does not come after all. It goes to the two fighters only. Whatever is
 * seen or heard before the blow begins with it and has to be over when the blow lands. What the client keeps of it is {@link FlashComing}.
 *
 * @param attackerId the network id of the fighter
 * @param targetId   the network id of whoever stood in front of him
 * @param ticks      until the blow can land; 0 = it does not come: it was broken off, or it has gone past
 * @param heldFor    for so many ticks the feet of the enemy stand; 0 = nothing holds him
 */
public record FlashComingPayload(int attackerId, int targetId, int ticks, int heldFor) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:flash_coming}. */
    public static final Type<FlashComingPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "flash_coming"));

    public static final StreamCodec<FriendlyByteBuf, FlashComingPayload> STREAM_CODEC =
        CustomPacketPayload.codec(FlashComingPayload::write, FlashComingPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(attackerId);
        buffer.writeVarInt(targetId);
        buffer.writeVarInt(ticks);
        buffer.writeVarInt(heldFor);
    }

    private static FlashComingPayload read(FriendlyByteBuf buffer) {
        return new FlashComingPayload(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
    }

    @Override
    public Type<FlashComingPayload> type() {
        return TYPE;
    }
}
