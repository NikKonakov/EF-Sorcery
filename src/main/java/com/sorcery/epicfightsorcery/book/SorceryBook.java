package com.sorcery.epicfightsorcery.book;

import com.sorcery.epicfightsorcery.book.network.BookOpenedPayload;
import com.sorcery.epicfightsorcery.book.network.ChoosePathPayload;
import com.sorcery.epicfightsorcery.ce.CursedEnergy;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The server side of the Sorcery book: it answers the book's two packets.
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

    /**
     * Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. Both of the
     * book's packets travel from the client to the server; NeoForge runs each handler on the
     * game's main thread, so the handlers below may touch game state directly.
     */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToServer(ChoosePathPayload.TYPE, ChoosePathPayload.STREAM_CODEC, SorceryBook::onChoosePath);
        registrar.playToServer(BookOpenedPayload.TYPE, BookOpenedPayload.STREAM_CODEC, SorceryBook::onBookOpened);
    }

    /** A client asked to take a path. The client's word is never trusted: check, then store. */
    public static void onChoosePath(ChoosePathPayload payload, IPayloadContext context) {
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
            // same call the relic awakening and /sorcery set path sorcerer use.
            data.awaken();
            // A Sorcerer starts with the reserve of cursed energy, also one who never ate a relic (step 2.4).
            CursedEnergy.fillToReserve(player);
        }
        // Picking Human changes no path, but it still uses up the one-time choice.
        data.setPathChosen(true);
        // The player is looking at the book right now, so the new step is not "unseen".
        data.markBookSeen();
    }

    /** A client opened the book: whatever was new has now been seen, which hides the "!" icon. */
    public static void onBookOpened(BookOpenedPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            SorceryPlayers.get(player).markBookSeen();
        }
    }

    private SorceryBook() {
    }
}
