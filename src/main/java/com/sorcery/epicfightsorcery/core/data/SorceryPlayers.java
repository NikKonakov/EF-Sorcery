package com.sorcery.epicfightsorcery.core.data;

import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.combat.fist.SpecialKills;
import com.sorcery.epicfightsorcery.combat.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.combat.guard.CeGuard;
import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.network.SorceryStatePayload;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusSignals;
import com.sorcery.epicfightsorcery.energy.skills.CursedJump;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import com.sorcery.epicfightsorcery.progress.tree.SkillTree;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.List;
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
 * data.setCursedEnergy(data.getCursedEnergy() + 5);   // the player tick tells the clients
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
     * numbers and the progress; for other players only what they show.
     */
    public static SorceryView view(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return fullView(serverPlayer);
        }
        return player.getData(SorceryAttachments.CLIENT_VIEW);
    }

    /**
     * Everything the player's own client may know. The numbers of the style ladder's next goal come
     * from the config: what the next step asks for, the combat minutes that also open it, and
     * whether {@code /sorcery test goals} lets the book show every goal. Only the next goal's
     * numbers are put in (plan decision 4.9).
     */
    private static SorceryView fullView(ServerPlayer player) {
        SorceryData data = get(player);
        StyleLadderRules.Tuning ladder = SorceryConfig.DIVERGENT.styleLadderTuning();
        StyleStep step = data.getStyleStep();
        // Rhythm asks for kills with each special of the style; the book shows them one by one.
        List<SpecialKills.Row> specials = SpecialKills.rows(SpecialRules.all(data.getFightingStyle()), data.getSpecialKills(),
            StyleLadderRules.killsPerSpecial(ladder));
        List<SorceryView.SpecialCount> shown = step != StyleStep.ECHO ? List.of()
            : specials.stream().map(row -> new SorceryView.SpecialCount(row.move().id(), row.done(), row.goal())).toList();
        return withUnsaved(player, data.toView(StyleLadderRules.goal(step, ladder, specials.size()),
            StyleLadderRules.combatMinutesGoal(step, ladder), player.getData(SorceryAttachments.SHOW_ALL_STYLE_GOALS), shown));
    }

    /** The view without progress, as it is right now: what the per-tick sync compares. */
    private static SorceryView currentView(ServerPlayer player) {
        return withUnsaved(player, get(player).toUpdate());
    }

    /** Adds what is worked out and not saved: the stance, the energy that is seen, the fight, the skill key, who pays for a block, the cursed jump, and the gauge of Black Flash with its lock. */
    private static SorceryView withUnsaved(ServerPlayer player, SorceryView view) {
        return view.withUnsaved(FocusCharge.stanceEntry(player), FocusSignals.shown(player), CombatTracker.isInCombat(player), SkillKey.isShown(player), CeGuard.showsThatEnergyPays(player), CursedJump.shown(player))
            .withOpponents(CombatTracker.opponents(player)).withFlash(FlashGauge.view(player), FlashGauge.shown(player), Zone.shown(player));
    }

    /** Both sides; on a client only its own player's is known, everybody else's is empty. Cheap enough to call every tick. */
    public static SkillTree skillTree(Player player) {
        return player instanceof ServerPlayer serverPlayer ? get(serverPlayer).getSkillTree()
            : player.getData(SorceryAttachments.CLIENT_VIEW).progress().map(SorceryView.Progress::skillTree).orElse(SkillTree.EMPTY);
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
     * Sends the whole state to the player's own client and the shown part to every player who can
     * see them, whether or not anything changed. Normally the player tick sends changes by itself
     * ({@link #syncIfChanged}); call this only when the client entity was replaced, as after login,
     * respawn or a portal, or when a debug switch changed the progress part. A goal of the style
     * ladder that is changed in the config reaches the book with the next such update.
     */
    public static void syncToAll(ServerPlayer player) {
        SorceryView view = fullView(player);
        PacketDistributor.sendToPlayer(player, new SorceryStatePayload(player.getId(), view));
        PacketDistributor.sendToPlayersTrackingEntity(player, new SorceryStatePayload(player.getId(), view.forWatchers()));
        remember(player, view);
    }

    /**
     * Tells one watcher what {@code about} looks like right now. Used when the watcher starts to see
     * that player, so a flag that is set already, such as a stance half way through, is not missed.
     */
    public static void syncTo(ServerPlayer about, ServerPlayer watcher) {
        PacketDistributor.sendToPlayer(watcher, new SorceryStatePayload(about.getId(), currentView(about).forWatchers()));
    }

    /**
     * The per-tick sync: compares the view with the one that was sent last ({@link SyncPlan}) and
     * sends only what differs. The player's own client gets an update when anything it draws
     * changed, with the progress part only when that part changed; watchers get one only when
     * something they can see changed.
     *
     * @return true when a packet was sent
     */
    public static boolean syncIfChanged(ServerPlayer player) {
        SorceryView now = currentView(player);
        boolean progressChanged = get(player).needsProgressSync();
        SyncPlan plan = SyncPlan.of(player.getData(SorceryAttachments.VIEW_SENT).orElse(null), now, progressChanged);
        if (!plan.toOwner()) {
            return false;
        }
        PacketDistributor.sendToPlayer(player,
            new SorceryStatePayload(player.getId(), progressChanged ? fullView(player) : now));
        if (plan.toWatchers()) {
            PacketDistributor.sendToPlayersTrackingEntity(player, new SorceryStatePayload(player.getId(), now.forWatchers()));
        }
        remember(player, now);
        return true;
    }

    /** Clients know this now. The progress part is not kept: the data itself marks when that changes. */
    private static void remember(ServerPlayer player, SorceryView sent) {
        player.setData(SorceryAttachments.VIEW_SENT, Optional.of(sent.withProgress(Optional.empty())));
        get(player).clearSyncFlags();
    }
}
