package com.sorcery.epicfightsorcery.fx;

import com.sorcery.epicfightsorcery.ce.ChargeEffects;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Tells every client near what a move, mostly one with cursed energy, has just done, so that it can be drawn:
 * one method for each {@link FxMoment}. A rule calls it once, after it is done, with the values it
 * has used. What it looks like is decided in {@code client/fx/SpecialFxClient}.
 */
public final class SpecialFx {
    private SpecialFx() {}

    /** What a client draws for a moment. Set by the client-only code; on a dedicated server nobody sets it. */
    private static volatile Consumer<SpecialFxPayload> clientSide = payload -> {};

    /** The moment that was sent last, to anybody. Only GameTests read it: their players have no client that could answer. */
    @Nullable
    private static SpecialFxPayload lastSent;

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToClient(SpecialFxPayload.TYPE, SpecialFxPayload.STREAM_CODEC, SpecialFx::onPayload);
    }

    /** Runs on the client. It names no client-only class, so a dedicated server can load it. */
    private static void onPayload(SpecialFxPayload payload, IPayloadContext context) {
        clientSide.accept(payload);
    }

    /** Called once by the client-only code: how a moment is drawn. */
    public static void onClient(Consumer<SpecialFxPayload> handler) {
        clientSide = handler;
    }

    // =====================================================================
    // The moments
    // =====================================================================

    /**
     * Server. A parry has filled this player's Focus.
     *
     * @param clip   the recoil that plays, or empty when the weapon has none
     * @param filled how much the Focus grew, 0 to 1. Nothing is sent for 0
     */
    public static void focusFilled(ServerPlayer player, Optional<ResourceLocation> clip, float filled) {
        if (!(filled > 0.0F) || ChargeEffects.hidden(player)) {
            return;
        }
        Vec3 fists = ChargeEffects.fists(player);
        Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
        send(player, new SpecialFxPayload(FxMoment.FOCUS_FILLED, FxShape.NONE, player.getId(), clip, 0, List.of(),
            fists.x, fists.y, fists.z, (float) ahead.x, (float) ahead.y, (float) ahead.z, 0.0F, 0.0F, 0.0F, filled, 0,
            player.level().getGameTime(), player.getRandom().nextInt()));
    }

    /** Server. The stance is complete: the energy round this player runs into his fists. */
    public static void energyGathered(ServerPlayer player) {
        ofTheBody(player, FxMoment.ENERGY_GATHERED);
    }

    /** Server. Cursed energy bursts out of both his fists. */
    public static void energyBreaksOut(ServerPlayer player) {
        ofTheBody(player, FxMoment.ENERGY_BREAKS_OUT);
    }

    /** Server. This player has reached a new step. */
    public static void newStep(ServerPlayer player) {
        ofTheBody(player, FxMoment.NEW_STEP);
    }

    /** A moment that needs no number: it happens at his own body, and where his fists are each client knows better. */
    private static void ofTheBody(ServerPlayer player, FxMoment moment) {
        if (!ChargeEffects.hidden(player)) {
            send(player, new SpecialFxPayload(moment, FxShape.NONE, player.getId(), Optional.empty(), 0, List.of(),
                player.getX(), player.getY(), player.getZ(), 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0,
                player.level().getGameTime(), player.getRandom().nextInt()));
        }
    }

    /**
     * Server. The floor cracks under one foot. For anything bigger there is {@code combat/FloorWave.crack}: Epic Fight's own
     * cracks are never smaller than four or five blocks.
     *
     * @param inTheFloor a place inside the block under the foot
     * @param blocks     how many blocks crack, the nearest first. Nothing is sent for 0
     */
    public static void floorCracked(ServerPlayer player, Vec3 inTheFloor, int blocks) {
        if (blocks > 0) {
            send(player, new SpecialFxPayload(FxMoment.FLOOR_CRACKED, FxShape.NONE, player.getId(), Optional.empty(), 0, List.of(),
                inTheFloor.x, inTheFloor.y, inTheFloor.z, 0.0F, 0.0F, 0.0F, blocks, 0.0F, 0.0F, 0.0F, 0,
                player.level().getGameTime(), player.getRandom().nextInt()));
        }
    }

    /** "Tracking" = the players whose client knows this player, normally everyone who can see them. "AndSelf" adds the player. */
    private static void send(ServerPlayer player, SpecialFxPayload payload) {
        lastSent = payload;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, payload);
    }

    /** For tests. Null when nothing was sent since the game started. */
    @Nullable
    public static SpecialFxPayload lastSent() {
        return lastSent;
    }
}
