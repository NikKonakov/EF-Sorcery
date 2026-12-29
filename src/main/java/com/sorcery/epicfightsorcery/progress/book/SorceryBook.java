package com.sorcery.epicfightsorcery.progress.book;

import com.sorcery.epicfightsorcery.combat.fist.StyleChoice;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.energy.focus.CursedEnergy;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.progress.book.network.BookOpenedPayload;
import com.sorcery.epicfightsorcery.progress.book.network.ChoosePathPayload;
import com.sorcery.epicfightsorcery.progress.book.network.ChooseStylePayload;
import com.sorcery.epicfightsorcery.progress.tree.SkillTreeChanges;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The server side of the Sorcery book: it answers the book's packets.
 * <p>
 * The book has no data of its own. Everything it shows is in the player data
 * ({@link SorceryData}), and the client learns about a change through the
 * player data's own packet, one tick later. So the handlers here only change
 * the data; they send nothing themselves.
 * <p>
 * The screen is client code in {@code client.book}. This class decides; the
 * screen only draws.
 */
public final class SorceryBook {

    /** Called once from the mod constructor. */
    public static void init() {
        // The "!" flag has its row in the panel's group "Player".
        TestPanelSources.register((player, panel) -> panel.section("Book")
                .row("Awakening not shown yet", SorceryPlayers.get(player).isAwakeningUnseen() ? "yes" : "no"));
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToServer(ChoosePathPayload.TYPE, ChoosePathPayload.STREAM_CODEC, SorceryBook::onChoosePath);
        registrar.playToServer(ChooseStylePayload.TYPE, ChooseStylePayload.STREAM_CODEC, SorceryBook::onChooseStyle);
        registrar.playToServer(BookOpenedPayload.TYPE, BookOpenedPayload.STREAM_CODEC, SorceryBook::onBookOpened);
        SkillTreeChanges.registerPayloads(registrar);
    }

    /** A client asked to take a path. The client's word is never trusted: check, then store. */
    private static void onChoosePath(ChoosePathPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        SorceryData data = SorceryPlayers.get(player);
        if (BookRules.checkChoice(data.getPath(), data.hasChosenPath(), payload.path()) != BookRules.ChoiceResult.OK) {
            // Nothing changes, so the client keeps showing what the server last sent.
            return;
        }
        if (payload.path() == SorceryPath.SORCERER) {
            // "Starts awakened": path Sorcerer plus Reinforcement, no technique stage yet. The
            // same call the relic awakening and /sorcery path sorcerer use.
            boolean becameOne = data.awaken();
            // A Sorcerer starts with the reserve of cursed energy, also one who never ate a relic (step 2.4).
            CursedEnergy.fillToReserve(player);
            if (becameOne) {
                // And with a full Focus that does not drain until it is used (the new rules of the Focus).
                FocusCharge.firstFocus(player);
            }
        }
        // Picking Human changes no path, but it still uses up the one-time choice.
        data.setPathChosen(true);
        // The player is looking at the book right now, so the new step is not "unseen".
        data.markBookSeen();
    }

    /** A client asked for a fighting style. The rules and what it costs are in {@code combat/fist/StyleChoice}. */
    private static void onChooseStyle(ChooseStylePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.isAlive()) {
            StyleChoice.choose(player, payload.style());
        }
    }

    /** A client opened the book: whatever was new has now been seen, which hides the "!" icon. */
    private static void onBookOpened(BookOpenedPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            SorceryPlayers.get(player).markBookSeen();
        }
    }

    private SorceryBook() {
    }
}
