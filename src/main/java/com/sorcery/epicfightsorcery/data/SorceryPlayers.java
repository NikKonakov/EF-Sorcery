package com.sorcery.epicfightsorcery.data;

import com.sorcery.epicfightsorcery.network.SorceryStatePayload;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The way in to a player's Sorcery state. Other features use these methods and never touch the
 * attachments or the payload directly.
 * <p>
 * On the server:
 * <pre>{@code
 * SorceryData data = SorceryPlayers.get(serverPlayer);
 * data.setCursedEnergy(data.getCursedEnergy() + 5);   // the player tick sends the change
 * }</pre>
 * On either side, for drawing and for checks that also run on clients:
 * <pre>{@code
 * SorceryView view = SorceryPlayers.view(player);
 * if (view.isSorcerer()) { ... }
 * }</pre>
 */
public final class SorceryPlayers {
    private SorceryPlayers() {}

    /**
     * The full, changeable data of a player. Server only: the parameter type is
     * {@link ServerPlayer} so that client code cannot call this by mistake.
     * <p>
     * {@code getData} creates the default (a Human with nothing) the first time it is asked, so
     * this never returns null.
     */
    public static SorceryData get(ServerPlayer player) {
        return player.getData(SorceryAttachments.PLAYER_DATA);
    }

    /**
     * The unsaved half of a player's state on the server: fights, the Charge key, the stance
     * wind-up, debug switches. {@code getData} creates an empty one the first time it is asked,
     * so this never returns null. It is gone when the player entity is: after a logout or a death.
     */
    public static SorceryTransient transientState(ServerPlayer player) {
        return player.getData(SorceryAttachments.TRANSIENT);
    }

    /**
     * What this side knows about a player. Works on the server and on clients.
     * <p>
     * On the server this is everything a client could be shown, built on the spot. On a client
     * it is the last copy the server sent: all three parts for your own player, only the shown
     * part for other players.
     */
    public static SorceryView view(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return new SorceryView(shownOf(serverPlayer), Optional.of(ownOf(serverPlayer)),
                Optional.of(get(serverPlayer).toProgress()));
        }
        return player.getData(SorceryAttachments.CLIENT_VIEW);
    }

    /** True for a Sorcerer, on either side. Cheap enough to call every tick. */
    public static boolean isSorcerer(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return get(serverPlayer).isSorcerer();
        }
        return player.getData(SorceryAttachments.CLIENT_VIEW).isSorcerer();
    }

    /**
     * True when the player's bare hands use the Divergent Fist moveset, on either side. Cheap
     * enough to call every tick and every frame; the bare-hand hook of step 3.1 reads it.
     */
    public static boolean usesDivergentFist(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return get(serverPlayer).usesDivergentFist();
        }
        return player.getData(SorceryAttachments.CLIENT_VIEW).divergentFist();
    }

    /**
     * Sends the player's whole state to their own client and the shown part to every player who
     * can see them, whether or not anything changed. Normally the player tick sends changes by
     * itself ({@link #syncIfChanged}); call this only when the client entity was replaced, as
     * after login, respawn or a portal.
     */
    public static void syncToAll(ServerPlayer player) {
        SorceryData data = get(player);
        SorceryView.Shown shown = shownOf(player);
        SorceryView.Own own = ownOf(player);
        PacketDistributor.sendToPlayer(player,
            new SorceryStatePayload(player.getId(), new SorceryView(shown, Optional.of(own), Optional.of(data.toProgress()))));
        PacketDistributor.sendToPlayersTrackingEntity(player,
            new SorceryStatePayload(player.getId(), SorceryView.forWatchers(shown)));
        transientState(player).rememberSent(shown, own);
        data.clearSyncFlags();
    }

    /**
     * Tells one watcher what {@code about} looks like right now. Used when the watcher starts to
     * see that player, so a flag that is already set, such as a stance half way through, is not missed.
     */
    public static void syncTo(ServerPlayer about, ServerPlayer watcher) {
        PacketDistributor.sendToPlayer(watcher, new SorceryStatePayload(about.getId(), SorceryView.forWatchers(shownOf(about))));
    }

    /**
     * The per-tick sync. It builds the two small parts of the view, compares them with the
     * copies that were sent last ({@link SyncPlan}) and sends only what differs:
     * <ul>
     *   <li>the player's own client gets an update when anything it draws changed; the progress
     *       part is left out unless that part changed;</li>
     *   <li>everyone who sees the player gets the shown part when that part changed.</li>
     * </ul>
     * A value that is worked out, not stored, such as "in a stance" or "in combat", is synced
     * the same way as a stored one. No feature keeps a "what did I last send" memory of its own.
     *
     * @return true when at least one packet was sent
     */
    public static boolean syncIfChanged(ServerPlayer player) {
        SorceryData data = get(player);
        SorceryTransient unsaved = transientState(player);
        SorceryView.Shown shown = shownOf(player);
        SorceryView.Own own = ownOf(player);
        SyncPlan plan = SyncPlan.of(unsaved.shownSent(), unsaved.ownSent(), shown, own, data.needsProgressSync());
        if (!plan.sendsAnything()) {
            // The usual case: nothing a client draws has changed.
            return false;
        }
        if (plan.toOwner()) {
            Optional<SorceryView.Progress> progress =
                data.needsProgressSync() ? Optional.of(data.toProgress()) : Optional.empty();
            PacketDistributor.sendToPlayer(player,
                new SorceryStatePayload(player.getId(), new SorceryView(shown, Optional.of(own), progress)));
        }
        if (plan.toWatchers()) {
            PacketDistributor.sendToPlayersTrackingEntity(player,
                new SorceryStatePayload(player.getId(), SorceryView.forWatchers(shown)));
        }
        unsaved.rememberSent(shown, own);
        data.clearSyncFlags();
        return true;
    }

    /** The shown part of a player's view, from the saved data plus the stance, which is not saved. */
    private static SorceryView.Shown shownOf(ServerPlayer player) {
        return get(player).toShown(transientState(player).stance().isActive());
    }

    /** The own part of a player's view, from the saved data plus the fight, which is not saved. */
    private static SorceryView.Own ownOf(ServerPlayer player) {
        return get(player).toOwn(transientState(player).combat().inCombat());
    }
}
