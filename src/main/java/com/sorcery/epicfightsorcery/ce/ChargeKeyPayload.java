package com.sorcery.epicfightsorcery.ce;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client to server: "the Charge key went down" or "the Charge key came up" (roadmap step 2.6).
 * <p>
 * The client sends only these two moments, never an amount. The server does the charging tick
 * by tick, so a modified client cannot fill its Buffer faster or for free.
 *
 * @param held true when the key is now held down
 */
public record ChargeKeyPayload(boolean held) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:charge_key}. */
    public static final Type<ChargeKeyPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "charge_key"));

    public static final StreamCodec<FriendlyByteBuf, ChargeKeyPayload> STREAM_CODEC =
        CustomPacketPayload.codec(ChargeKeyPayload::write, ChargeKeyPayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(held);
    }

    private static ChargeKeyPayload read(FriendlyByteBuf buffer) {
        return new ChargeKeyPayload(buffer.readBoolean());
    }

    @Override
    public Type<ChargeKeyPayload> type() {
        return TYPE;
    }
}
