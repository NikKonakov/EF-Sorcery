package com.sorcery.epicfightsorcery.data;

import com.sorcery.epicfightsorcery.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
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
 * data.setCursedEnergy(data.getCursedEnergy() + 5);   // clients are updated on the next tick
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
     * What this side knows about a player. Works on the server and on clients.
     * <p>
     * On a client this is the last copy the server sent. For your own player it includes the
     * progress part; for other players only what they show.
     */
    public static SorceryView view(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return viewOf(serverPlayer, true);
        }
        return player.getData(SorceryAttachments.CLIENT_VIEW);
    }

    /**
     * The copy of a player's data that is sent to clients. The player's own client also gets the
     * numbers of the style ladder's next goal, which come from the config: what the next step
     * asks for, the combat minutes that also open it, and whether {@code /sorcery debug steps}
     * lets the book show every goal. Only the next goal's numbers are put in (plan decision 4.9).
     */
    private static SorceryView viewOf(ServerPlayer player, boolean withProgress) {
        SorceryData data = get(player);
        if (!withProgress) {
            return data.toView(false);
        }
        StyleLadderRules.Tuning ladder = SorceryConfig.styleLadderTuning();
        StyleStep step = data.getStyleStep();
        return data.toView(true, StyleLadderRules.goal(step, ladder), StyleLadderRules.combatMinutesGoal(step, ladder),
            player.getData(SorceryAttachments.SHOW_ALL_STYLE_GOALS));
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
     * The fighting style this player's bare hands use right now, on either side, or empty when
     * no style applies (a Human). Cheap enough to call every tick and every frame.
     */
    public static Optional<FightingStyle> fightingStyleInUse(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            SorceryData data = get(serverPlayer);
            return FightingStyleRules.inUse(data.usesDivergentFist(), data.getFightingStyle());
        }
        SorceryView view = player.getData(SorceryAttachments.CLIENT_VIEW);
        return FightingStyleRules.inUse(view.divergentFist(), view.fightingStyle());
    }

    /**
     * Sends the player's state to their own client (with progress) and to every player who can
     * see them (without). Normally the player tick calls this when the data has changed; call it
     * yourself only when the client entity was replaced, as after login or respawn.
     */
    public static void syncToAll(ServerPlayer player) {
        SorceryData data = get(player);
        PacketDistributor.sendToPlayer(player, new SorceryStatePayload(player.getId(), viewOf(player, true)));
        PacketDistributor.sendToPlayersTrackingEntity(player, new SorceryStatePayload(player.getId(), viewOf(player, false)));
        data.clearSyncFlags();
    }

    /** Tells one watcher what {@code about} looks like. Used when the watcher starts to see that player. */
    public static void syncTo(ServerPlayer about, ServerPlayer watcher) {
        PacketDistributor.sendToPlayer(watcher, new SorceryStatePayload(about.getId(), viewOf(about, false)));
    }

    /**
     * The per-tick sync: sends only when something changed, and leaves the progress part out of
     * the player's own update unless that part changed.
     */
    static void syncIfChanged(ServerPlayer player) {
        SorceryData data = get(player);
        if (!data.needsSync()) {
            return;
        }
        PacketDistributor.sendToPlayer(player, new SorceryStatePayload(player.getId(), viewOf(player, data.needsProgressSync())));
        if (data.needsViewSync()) {
            PacketDistributor.sendToPlayersTrackingEntity(player, new SorceryStatePayload(player.getId(), viewOf(player, false)));
        }
        data.clearSyncFlags();
    }
}
