package com.sorcery.epicfightsorcery.combat.hotbar;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * In both directions: is the empty slot chosen now? From a client it is the player's choice. From the
 * server it says that the choice ended, or, after a change of the dimension, that it still stands.
 * <p>
 * With it goes who chose: battle mode or the player himself. The server only keeps that, for a client
 * whose player is made anew in another dimension.
 * <p>
 * It belongs to the slot that is selected when it arrives, so Minecraft's own packet for that one has
 * to go out first ({@code client/EmptySlotClient}).
 */
public record EmptySlotPayload(boolean chosen, boolean forBattle) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:empty_slot}. */
    public static final Type<EmptySlotPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "empty_slot"));

    public static final StreamCodec<FriendlyByteBuf, EmptySlotPayload> STREAM_CODEC =
        CustomPacketPayload.codec(EmptySlotPayload::write, EmptySlotPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(chosen);
        buffer.writeBoolean(forBattle);
    }

    private static EmptySlotPayload read(FriendlyByteBuf buffer) {
        return new EmptySlotPayload(buffer.readBoolean(), buffer.readBoolean());
    }

    @Override
    public Type<EmptySlotPayload> type() {
        return TYPE;
    }
}
