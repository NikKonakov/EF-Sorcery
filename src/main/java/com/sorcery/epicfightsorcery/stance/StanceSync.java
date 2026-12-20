package com.sorcery.epicfightsorcery.stance;

import com.sorcery.epicfightsorcery.ce.BufferCharge;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Tells clients who is taking the battle-mode stance, so they can draw the pose.
 * <p>
 * The stance itself (the timer, the slow-down, the Buffer charge) is milestone M2's and lives on
 * the server in {@code ce/BufferCharge}. This class only watches
 * {@link BufferCharge#isInStanceWindup} once a tick and sends a packet when the answer changes.
 * It changes nothing in the stance.
 * <p>
 * Two lists are kept, one for each side, because in single player the server and the client run
 * in the same program and would otherwise share one. Both are thread-safe sets for that reason.
 * Neither is saved: a stance lasts a second or two.
 */
public final class StanceSync {
    private StanceSync() {}

    /** Server side: the players whose clients were last told "in the stance". */
    private static final Set<UUID> TOLD_AS_SHOWN = ConcurrentHashMap.newKeySet();

    /** Client side: the network ids of the players the server last reported as in the stance. */
    private static final Set<Integer> SHOWN = ConcurrentHashMap.newKeySet();

    /** A set of packets of its own, so its version can change without touching the others. */
    private static final String PROTOCOL_VERSION = "1";

    /** Called once from the mod constructor with the mod's event bus. */
    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(StanceSync::registerPayloads);
        NeoForge.EVENT_BUS.addListener(StanceSync::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(StanceSync::onLogout);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        // playToClient: this packet only ever travels from the server to a client.
        event.registrar(PROTOCOL_VERSION)
            .playToClient(StancePosePayload.TYPE, StancePosePayload.STREAM_CODEC, StanceSync::onStancePose);
    }

    /** Server: after every tick of a player, compare the stance with what the clients know. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        boolean windingUp = BufferCharge.isInStanceWindup(player);
        boolean toldAsShown = TOLD_AS_SHOWN.contains(player.getUUID());
        if (!StanceRules.mustTellClients(windingUp, toldAsShown)) {
            return;
        }
        if (windingUp) {
            TOLD_AS_SHOWN.add(player.getUUID());
        } else {
            TOLD_AS_SHOWN.remove(player.getUUID());
        }
        StancePosePayload payload = new StancePosePayload(player.getId(), windingUp);
        // The player's own client, then the clients of everyone who sees the player.
        PacketDistributor.sendToPlayer(player, payload);
        PacketDistributor.sendToPlayersTrackingEntity(player, payload);
    }

    /** Server: a player who leaves is forgotten, so the list does not grow. */
    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TOLD_AS_SHOWN.remove(event.getEntity().getUUID());
    }

    /**
     * Runs on the client when the server sends a stance packet. It uses no client-only class, so
     * it is safe to load on a dedicated server, where it is registered but never called.
     */
    private static void onStancePose(StancePosePayload payload, IPayloadContext context) {
        if (payload.shown()) {
            SHOWN.add(payload.entityId());
        } else {
            SHOWN.remove(payload.entityId());
        }
    }

    /** On a client: did the server last say that the player with this network id is in the stance? */
    public static boolean isShown(int entityId) {
        return SHOWN.contains(entityId);
    }

    /** On a client: forget everything, when the player leaves a world. Network ids start over in the next one. */
    public static void clearShown() {
        SHOWN.clear();
    }
}
