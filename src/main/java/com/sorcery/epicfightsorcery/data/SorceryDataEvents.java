package com.sorcery.epicfightsorcery.data;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The game events that keep {@link SorceryData} correct and clients up to date: death, login,
 * respawn, dimension change, a player coming into view, and the player tick.
 * <p>
 * Every handler checks for {@link ServerPlayer}. These events also fire on clients, and the
 * server is the only side that owns the data.
 */
public final class SorceryDataEvents {
    private SorceryDataEvents() {}

    /** Call once from the mod constructor with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        // LOW priority matters here. NeoForge copies attachments to the new player in its own
        // listener for this same event, at normal priority. LOW makes sure ours runs after the
        // copy, so the meters we clear are not overwritten by it.
        gameBus.addListener(EventPriority.LOW, SorceryDataEvents::onClone);
        gameBus.addListener(SorceryDataEvents::onLoggedIn);
        gameBus.addListener(SorceryDataEvents::onRespawn);
        gameBus.addListener(SorceryDataEvents::onChangedDimension);
        gameBus.addListener(SorceryDataEvents::onStartTracking);
        // LOWEST: after every feature's own player tick. The fight rules change cursed energy,
        // the Buffer, the stance and the combat state in their tick listeners; running the sync
        // last sends those changes in the same tick instead of the next one.
        gameBus.addListener(EventPriority.LOWEST, SorceryDataEvents::onPlayerTick);
    }

    /**
     * Clone fires when the server replaces a player entity with a new one: after death, and
     * when leaving the End. Only death clears the meters; progress was already copied over.
     */
    private static void onClone(PlayerEvent.Clone event) {
        if (event.isWasDeath() && event.getEntity() instanceof ServerPlayer player) {
            SorceryPlayers.get(player).clearOnDeath();
        }
    }

    private static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SorceryPlayers.syncToAll(player);
        }
    }

    /** After a respawn the client has a brand new player entity with no state, so send it again. */
    private static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SorceryPlayers.syncToAll(player);
        }
    }

    /** Changing dimension also gives the client a new player entity. */
    private static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SorceryPlayers.syncToAll(player);
        }
    }

    /**
     * StartTracking fires when a player comes into another player's view. Here
     * {@code getEntity()} is the watcher and {@code getTarget()} is the one being seen. The
     * watcher's client has just created that player, so it needs their state.
     */
    private static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer watcher && event.getTarget() instanceof ServerPlayer about) {
            SorceryPlayers.syncTo(about, watcher);
        }
    }

    /**
     * Once per tick per player: if what clients are shown changed, send it. This is the player
     * tick and not the level tick, which runs once for every loaded dimension.
     */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SorceryPlayers.syncIfChanged(player);
        }
    }
}
