package com.sorcery.epicfightsorcery.ce;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: "the energy key went down" or "the energy key came up". Until Dec 25 it was the Charge key
 * (roadmap step 2.6), and the packet keeps its name.
 * <p>
 * The client sends only these two moments. What a press means is decided by the server
 * ({@link EnergyKey}), so a modified client cannot give itself energy it has not earned.
 *
 * @param held      true when the key is now held down
 * @param crouching the player was crouching at that moment. Nothing reads it yet: crouching and the key will
 *                  switch the strengthened body, a later step of the new rules of the Focus. Until then a
 *                  press while crouching is a press like any other
 */
public record ChargeKeyPayload(boolean held, boolean crouching) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:charge_key}. */
    public static final Type<ChargeKeyPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "charge_key"));

    public static final StreamCodec<FriendlyByteBuf, ChargeKeyPayload> STREAM_CODEC =
        CustomPacketPayload.codec(ChargeKeyPayload::write, ChargeKeyPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(held);
        buffer.writeBoolean(crouching);
    }

    private static ChargeKeyPayload read(FriendlyByteBuf buffer) {
        return new ChargeKeyPayload(buffer.readBoolean(), buffer.readBoolean());
    }

    @Override
    public Type<ChargeKeyPayload> type() {
        return TYPE;
    }
}
