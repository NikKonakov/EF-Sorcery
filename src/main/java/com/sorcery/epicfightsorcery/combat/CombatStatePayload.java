package com.sorcery.epicfightsorcery.combat;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: "you are in a real fight now" or "your fight is over". The client shows the
 * combat indicator from it.
 * <p>
 * It is sent to the player it is about and to nobody else, and only when the answer changes,
 * so a whole fight costs two packets.
 *
 * @param inCombat true while the player is in a real fight
 */
public record CombatStatePayload(boolean inCombat) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:combat_state}. */
    public static final Type<CombatStatePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "combat_state"));

    public static final StreamCodec<FriendlyByteBuf, CombatStatePayload> STREAM_CODEC =
        CustomPacketPayload.codec(CombatStatePayload::write, CombatStatePayload::read);

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(inCombat);
    }

    private static CombatStatePayload read(FriendlyByteBuf buffer) {
        return new CombatStatePayload(buffer.readBoolean());
    }

    @Override
    public Type<CombatStatePayload> type() {
        return TYPE;
    }
}
