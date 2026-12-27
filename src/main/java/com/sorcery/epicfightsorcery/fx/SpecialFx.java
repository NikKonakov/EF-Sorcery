package com.sorcery.epicfightsorcery.fx;

import com.sorcery.epicfightsorcery.ce.ChargeEffects;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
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
        ofTheBody(player, FxMoment.ENERGY_GATHERED, 0);
    }

    /** Server. Cursed energy bursts out of both his fists. */
    public static void energyBreaksOut(ServerPlayer player) {
        ofTheBody(player, FxMoment.ENERGY_BREAKS_OUT, 0);
    }

    /** Server. This player has reached a new step. */
    public static void newStep(ServerPlayer player) {
        ofTheBody(player, FxMoment.NEW_STEP, 0);
    }

    /** Server. The hold of this player's Black Flash is over and the struck enemy flies far: black clots stay behind him. */
    public static void flashThrows(ServerPlayer player, Entity struck) {
        aboutAnother(player, struck, FxMoment.FLASH_THROWS, 0);
    }

    /**
     * Server. The hold is over and all the energy goes into the ground under the struck enemy, who is not thrown.
     *
     * @param floor  the place on the floor
     * @param blocks how far round it the ground breaks
     */
    public static void flashBreaksTheGround(ServerPlayer player, Vec3 floor, double blocks) {
        send(player, new SpecialFxPayload(FxMoment.FLASH_BREAKS_GROUND, FxShape.NONE, player.getId(), Optional.empty(), 0, List.of(),
            floor.x, floor.y, floor.z, 0.0F, 0.0F, 0.0F, (float) blocks, 0.0F, 0.0F, 0.0F, 0,
            player.level().getGameTime(), player.getRandom().nextInt()));
    }

    /** Server. The struck enemy carries the mark of the Black Flash for so many ticks; asked again, the longer one counts. 0 = he carries none. */
    public static void flashMarks(ServerPlayer player, Entity struck, int ticks) {
        aboutAnother(player, struck, FxMoment.FLASH_MARKS, ticks);
    }

    /** Server. This player has dodged a blow of this enemy at the last moment. */
    public static void dodgedInTime(ServerPlayer player, Entity striker) {
        if (!ChargeEffects.hidden(player)) {
            aboutAnother(player, striker, FxMoment.DODGED_IN_TIME, 0);
        }
    }

    /**
     * Server. The energy of this player's blow bursts out of somebody's back.
     *
     * @param place his middle
     * @param way   where it goes, level and one block long
     * @param reach how far, in blocks
     * @param wide  how wide it is there; at him it is one block wide
     */
    public static void burstsThrough(ServerPlayer player, Vec3 place, Vec3 way, double reach, double wide) {
        send(player, new SpecialFxPayload(FxMoment.BURSTS_THROUGH, FxShape.NONE, player.getId(), Optional.empty(), 0, List.of(),
            place.x, place.y, place.z, (float) way.x, (float) way.y, (float) way.z, (float) reach, 1.0F, (float) wide, 0.0F, 0,
            player.level().getGameTime(), player.getRandom().nextInt()));
    }

    /** Server. No light blow breaks this player off for so many ticks; 0 = that is over. */
    public static void isSteady(ServerPlayer player, int ticks) {
        ofTheBody(player, FxMoment.STEADY, ticks);
    }

    private static void aboutAnother(ServerPlayer player, Entity other, FxMoment moment, int ticks) {
        send(player, new SpecialFxPayload(moment, FxShape.NONE, player.getId(), Optional.empty(), 0, List.of(other.getId()),
            other.getX(), other.getY(), other.getZ(), 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, ticks,
            player.level().getGameTime(), player.getRandom().nextInt()));
    }

    /** A moment that needs no place: it happens at his own body, and where his fists are each client knows better. */
    private static void ofTheBody(ServerPlayer player, FxMoment moment, int ticks) {
        if (!ChargeEffects.hidden(player)) {
            send(player, new SpecialFxPayload(moment, FxShape.NONE, player.getId(), Optional.empty(), 0, List.of(),
                player.getX(), player.getY(), player.getZ(), 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, ticks,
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
