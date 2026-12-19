package com.sorcery.epicfightsorcery.book;

import com.sorcery.epicfightsorcery.book.network.BookNetwork;
import com.sorcery.epicfightsorcery.book.network.BookOpenedPayload;
import com.sorcery.epicfightsorcery.book.network.BookStatePayload;
import com.sorcery.epicfightsorcery.book.network.ChoosePathPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * The server side of the Sorcery book: it answers the book's packets and
 * keeps each client's copy of the book state up to date.
 * <p>
 * The screen itself is client code in {@code client.book}. This class decides;
 * the screen only draws.
 */
public final class SorceryBook {

    private static BookDataSource source = new StandInBookDataSource();

    /** Called once from the mod constructor. */
    public static void init(IEventBus modEventBus) {
        // Mod bus: events about setting the mod up.
        modEventBus.addListener(BookNetwork::register);

        // Game bus: events that happen while the game runs.
        NeoForge.EVENT_BUS.addListener(SorceryBook::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(SorceryBook::onServerStopped);
        NeoForge.EVENT_BUS.addListener(BookCommands::register);
    }

    public static BookDataSource source() {
        return source;
    }

    /** Swaps the stand-in for the real player data (roadmap step 1.2). */
    public static void setSource(BookDataSource newSource) {
        source = newSource;
    }

    /** Sends the player a fresh snapshot. Call it after any change the book shows. */
    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new BookStatePayload(source.read(player)));
    }

    /**
     * Marks "something new" for the player, which shows the "!" icon until
     * they open the book. Feat and stage code calls this when progress is made.
     */
    public static void markNew(ServerPlayer player) {
        source.setHasNew(player, true);
        sync(player);
    }

    /** A client asked to take a path. The client's word is never trusted: check, then store. */
    public static void onChoosePath(ChoosePathPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        BookState state = source.read(player);
        if (BookRules.checkChoice(state.path(), state.pathChosen(), payload.path()) == BookRules.ChoiceResult.OK) {
            source.choosePath(player, payload.path());
        }
        // Answer in both cases, so a client that asked for something it may not have is put right.
        sync(player);
    }

    /** A client opened the book: whatever was new has now been seen. */
    public static void onBookOpened(BookOpenedPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (source.read(player).hasNew()) {
            source.setHasNew(player, false);
        }
        sync(player);
    }

    private static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        // The stand-in lives in memory. Without this, a second single-player world
        // opened in the same game session would start with the first world's choice.
        if (source instanceof StandInBookDataSource standIn) {
            standIn.clear();
        }
    }

    private SorceryBook() {
    }
}
