package com.sorcery.epicfightsorcery.fx;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.ce.CeModel;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * The line between the fight rules and the effects (added after the author asked on 2026-12-20
 * for real aura and particles made by the presentation side).
 * <p>
 * The rules call the methods of this class at the moments worth showing: a charge starts,
 * becomes full, ends; the stance begins and ends; a hit lands. This class turns each moment
 * into a packet for the clients that can see it ({@link FocusFxPayload}, {@link HitFxPayload}).
 * What a client draws from a packet is decided on the client, behind
 * {@code client/fx/SorceryFxHandler}. So the effects can be replaced without touching a rule,
 * and a rule can change without touching an effect.
 * <p>
 * Nothing here changes the game: no damage, no Focus, no timer. The contract with the
 * presentation side is written down in {@code docs/agent-coordination.md}.
 */
public final class SorceryFx {
    private SorceryFx() {}

    /**
     * The version of the two effect packets. A client and a server with different versions
     * refuse to connect, so raise it whenever a field or a list of phases or outcomes changes.
     */
    public static final String PROTOCOL_VERSION = "1";

    /** The action id of a vanilla punch or swing, made outside Epic Fight's battle mode. */
    public static final ResourceLocation ACTION_VANILLA_MELEE =
        ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "vanilla_melee");

    /** The action id of an Epic Fight hit whose damage named no animation. */
    public static final ResourceLocation ACTION_UNKNOWN =
        ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "unknown_action");

    /** Tunes where on the attacker the hit is taken to start: this share of their height above the feet. */
    private static final double CHEST_HEIGHT = 0.7;

    // What the client does with a packet. Common code must not name a client class, so the
    // client-only set-up fills these slots; on a dedicated server they keep doing nothing.
    private static Consumer<FocusFxPayload> clientFocus = payload -> {};
    private static Consumer<HitFxPayload> clientHit = payload -> {};

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(SorceryFx::onStartTracking);
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        // A set of packets of its own, so its version can change without touching the others.
        // playToClient: these packets only ever travel from the server to a client.
        event.registrar(PROTOCOL_VERSION)
            .playToClient(FocusFxPayload.TYPE, FocusFxPayload.STREAM_CODEC, SorceryFx::onFocusFx)
            .playToClient(HitFxPayload.TYPE, HitFxPayload.STREAM_CODEC, SorceryFx::onHitFx);
    }

    /** Client set-up only: what to do when one of the two packets arrives. */
    public static void setClientHandlers(Consumer<FocusFxPayload> focus, Consumer<HitFxPayload> hit) {
        clientFocus = focus;
        clientHit = hit;
    }

    /** Runs on the client's main thread (NeoForge's default for handlers). */
    private static void onFocusFx(FocusFxPayload payload, IPayloadContext context) {
        clientFocus.accept(payload);
    }

    private static void onHitFx(HitFxPayload payload, IPayloadContext context) {
        clientHit.accept(payload);
    }

    // =====================================================================
    // Called by the rules, on the server
    // =====================================================================

    /**
     * Called every tick with what the Charge key did to the player's Focus in that tick;
     * {@code NONE} when the key is up or nothing could be charged. A packet goes out only when
     * that differs from what clients were last told.
     */
    public static void chargeLook(ServerPlayer player, CeModel.ChargeLook look) {
        FocusFxTracker tracker = tracker(player);
        if (hidden(player)) {
            // An invisible player must not be given away by an aura, and a spectator shows nothing.
            look = CeModel.ChargeLook.NONE;
        }
        int ticksToFull = 0;
        if (look == CeModel.ChargeLook.CHARGING && tracker.charge() != FocusFxTracker.Charge.CHARGING) {
            // Only worked out for the one tick on which a charge starts.
            ticksToFull = CeModel.ticksToFull(
                SorceryPlayers.get(player).getFocus(), CombatTracker.isInCombat(player), SorceryConfig.ceTuning());
        }
        send(player, tracker.charge(look, player.level().getGameTime(), ticksToFull));
    }

    /** The stance's wind-up began and will take {@code windupTicks}. */
    public static void stanceStarted(ServerPlayer player, int windupTicks) {
        if (hidden(player)) {
            return;
        }
        send(player, tracker(player).stanceStarted(player.level().getGameTime(), windupTicks));
    }

    /**
     * The stance's wind-up is over. Calling it when no start was sent does nothing.
     *
     * @param done true when it ran to its end and charged the Focus, false when it was cancelled
     */
    public static void stanceEnded(ServerPlayer player, boolean done) {
        send(player, tracker(player).stanceEnded(done, player.level().getGameTime()));
    }

    /**
     * A melee hit of a Sorcerer has landed and dealt {@code damage}.
     *
     * @param actionId   what the attack was; null when Epic Fight named no animation
     * @param focusSpent the Focus the hit spent, 0 when it was not charged
     */
    public static void hitLanded(ServerPlayer attacker, LivingEntity target, ResourceLocation actionId,
                                 float damage, float focusSpent) {
        ResourceLocation action = actionId != null ? actionId : ACTION_UNKNOWN;
        int ordinal = tracker(attacker).hitOrdinal(action.toString(), attacker.level().getGameTime());
        HitFxPayload payload = describeHit(attacker, target, action, ordinal, damage, focusSpent, attacker.getRandom().nextInt());
        PacketDistributor.sendToPlayer(attacker, payload);
        PacketDistributor.sendToPlayersTrackingEntity(attacker, payload);
    }

    /**
     * Builds the packet for one hit. It is its own method so that a test can look at the result.
     * <p>
     * The contact point is an estimate, see {@link HitFxPayload}: the server knows two boxes
     * and no arms.
     */
    public static HitFxPayload describeHit(ServerPlayer attacker, LivingEntity target, ResourceLocation actionId,
                                           int hitOrdinal, float damage, float focusSpent, int seed) {
        Vec3 from = attacker.position().add(0.0, attacker.getBbHeight() * CHEST_HEIGHT, 0.0);
        Vec3 middle = target.getBoundingBox().getCenter();
        // clip answers where the line from..middle enters the box; it answers nothing when the
        // line starts inside the box, which happens when attacker and target overlap.
        Optional<Vec3> entry = target.getBoundingBox().clip(from, middle);
        Vec3 contact = entry.orElse(middle);
        Vec3 line = middle.subtract(from);
        // Two entities on the very same spot have no direction between them: use where the attacker looks.
        Vec3 direction = line.lengthSqr() > 1.0E-6 ? line.normalize() : attacker.getLookAngle();
        float spent = Math.max(0.0F, Math.min(1.0F, focusSpent));
        return new HitFxPayload(attacker.getId(), target.getId(), actionId, hitOrdinal,
            spent > 0.0F ? HitFxOutcome.CHARGED_HIT : HitFxOutcome.HIT, spent, damage, !target.isAlive(),
            contact.x, contact.y, contact.z, (float) direction.x, (float) direction.y, (float) direction.z,
            attacker.level().getGameTime(), seed);
    }

    // =====================================================================
    // Sending
    // =====================================================================

    /**
     * StartTracking fires when a player comes into another player's view. Here
     * {@code getEntity()} is the watcher and {@code getTarget()} is the one being seen. The
     * watcher missed the packet that said "started charging", so it is sent again.
     */
    private static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer watcher && event.getTarget() instanceof ServerPlayer about) {
            for (FocusFxTracker.Event current : tracker(about).current()) {
                PacketDistributor.sendToPlayer(watcher, payload(about, current));
            }
        }
    }

    private static void send(ServerPlayer player, FocusFxTracker.Event event) {
        if (event == null) {
            // The usual case: nothing changed this tick.
            return;
        }
        FocusFxPayload payload = payload(player, event);
        // The player's own client, then the clients of everyone who sees the player.
        PacketDistributor.sendToPlayer(player, payload);
        PacketDistributor.sendToPlayersTrackingEntity(player, payload);
    }

    private static FocusFxPayload payload(ServerPlayer player, FocusFxTracker.Event event) {
        return new FocusFxPayload(player.getId(), event.sequence(), event.phase(), event.tick(), event.durationTicks(),
            SorceryPlayers.get(player).getFocus());
    }

    private static FocusFxTracker tracker(ServerPlayer player) {
        // getData creates an empty one the first time it is asked, so this is never null.
        return player.getData(SorceryAttachments.FOCUS_FX);
    }

    private static boolean hidden(ServerPlayer player) {
        return player.isInvisible() || player.isSpectator();
    }
}
