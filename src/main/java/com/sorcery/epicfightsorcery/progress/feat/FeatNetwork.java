package com.sorcery.epicfightsorcery.progress.feat;

import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers the "feat earned" packet and hands it to whoever shows it.
 * <p>
 * The toast is client code, and common code like this class must not name a client class: a
 * dedicated server has no screen and would crash on loading it. So this class holds a slot
 * instead. On a game client the client-only set-up puts the toast into the slot
 * ({@link #setClientAnnouncer}); on a dedicated server the slot keeps its do-nothing default,
 * and the handler is never called there anyway.
 */
public final class FeatNetwork {
    private FeatNetwork() {}

    private static Consumer<ResourceLocation> clientAnnouncer = feat -> {};

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void register(PayloadRegistrar registrar) {
        // playToClient: this packet only ever travels from the server to a client.
        registrar.playToClient(FeatEarnedPayload.TYPE, FeatEarnedPayload.STREAM_CODEC, FeatNetwork::onFeatEarned);
    }

    /** Client set-up only: what to do when the server says "you earned this feat". */
    public static void setClientAnnouncer(Consumer<ResourceLocation> announcer) {
        clientAnnouncer = announcer;
    }

    /** Runs on the client's main thread (NeoForge's default for handlers). */
    private static void onFeatEarned(FeatEarnedPayload payload, IPayloadContext context) {
        clientAnnouncer.accept(payload.feat());
    }
}
