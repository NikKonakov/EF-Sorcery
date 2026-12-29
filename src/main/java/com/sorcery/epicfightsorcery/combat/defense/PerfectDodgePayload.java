package com.sorcery.epicfightsorcery.combat.defense;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: this player's dodge was a perfect one, and this is what came back ({@link PerfectDodges}). Sent to that player only,
 * at the moment the blow went past. His client keeps the rests of dash and dodge itself and has to end them too; the stamina comes with
 * Epic Fight's own packet.
 *
 * @param dodges the dodges are back
 * @param dash   the dash is back
 */
public record PerfectDodgePayload(boolean dodges, boolean dash) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:perfect_dodge}. */
    public static final Type<PerfectDodgePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "perfect_dodge"));

    public static final StreamCodec<FriendlyByteBuf, PerfectDodgePayload> STREAM_CODEC =
        CustomPacketPayload.codec(PerfectDodgePayload::write, PerfectDodgePayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(dodges);
        buffer.writeBoolean(dash);
    }

    private static PerfectDodgePayload read(FriendlyByteBuf buffer) {
        return new PerfectDodgePayload(buffer.readBoolean(), buffer.readBoolean());
    }

    @Override
    public Type<PerfectDodgePayload> type() {
        return TYPE;
    }
}
