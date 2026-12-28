package com.sorcery.epicfightsorcery.combat.fist;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Server to client: "this player's hits out of a sprint begin so much later in their clip", because somebody is near
 * ({@link RunUp.Later}), and "they go at this one" ({@link RunAim}). The server decides, and every computer plays the clip by itself.
 * A special sends that with its clip; Epic Fight's own attack key has no room for it. Sent before every such clip.
 *
 * @param entityId the player whose hit it is
 * @param leftOut  seconds at the beginning of the clip that are left out
 * @param aimsAt   the entity his body turns to, or {@link RunAim#NOBODY}
 */
public record SprintStartPayload(int entityId, float leftOut, int aimsAt) implements CustomPacketPayload {

    /** The packet's name on the wire: {@code epicfight_sorcery:sprint_start}. */
    public static final Type<SprintStartPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "sprint_start"));

    public static final StreamCodec<FriendlyByteBuf, SprintStartPayload> STREAM_CODEC =
        CustomPacketPayload.codec(SprintStartPayload::write, SprintStartPayload::read);

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToClient(TYPE, STREAM_CODEC, SprintStartPayload::onArrival);
    }

    /** Client. No client-only class is used, so a dedicated server may load this. */
    private static void onArrival(SprintStartPayload payload, IPayloadContext context) {
        Entity whose = context.player().level().getEntity(payload.entityId());
        if (whose instanceof Player) {
            whose.setData(SorceryAttachments.SPRINT_LEFT_OUT, payload.leftOut());
            whose.setData(SorceryAttachments.SPRINT_AIMS_AT, payload.aimsAt());
        }
    }

    /** Server, before the clip begins and when he stops aiming: for this side and for everybody who sees the player. */
    static void tell(ServerPlayer player, float leftOut, int aimsAt) {
        player.setData(SorceryAttachments.SPRINT_LEFT_OUT, leftOut);
        player.setData(SorceryAttachments.SPRINT_AIMS_AT, aimsAt);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SprintStartPayload(player.getId(), leftOut, aimsAt));
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeFloat(leftOut);
        buffer.writeInt(aimsAt);
    }

    private static SprintStartPayload read(FriendlyByteBuf buffer) {
        return new SprintStartPayload(buffer.readVarInt(), buffer.readFloat(), buffer.readInt());
    }

    @Override
    public Type<SprintStartPayload> type() {
        return TYPE;
    }
}
