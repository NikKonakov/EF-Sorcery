package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryTransient;
import com.sorcery.epicfightsorcery.data.SorceryView;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Data attachments: extra data that NeoForge keeps on an entity for a mod. First use of this
 * API in the repo (roadmap step 1.2).
 * <p>
 * An attachment type says what is stored, what a fresh value looks like and whether it is saved.
 * Read one with {@code player.getData(TYPE)}; for Sorcery state use
 * {@link com.sorcery.epicfightsorcery.data.SorceryPlayers} instead of these fields.
 */
public final class SorceryAttachments {
    private SorceryAttachments() {}

    public static final DeferredRegister<AttachmentType<?>> REGISTRY =
        DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, EpicFightSorcery.MOD_ID);

    /**
     * {@code epicfight_sorcery:player_data}: the server's store of all Sorcery state.
     * <ul>
     *   <li>{@code serialize(CODEC)} saves it inside the player's own save file.</li>
     *   <li>{@code copyOnDeath()} carries it over to the new player entity after a death.
     *       Without it NeoForge drops attachments on death, which is how a Sorcerer once stopped
     *       being one. The meters that death should clear are reset afterwards in
     *       {@code SorceryDataEvents}.</li>
     * </ul>
     * The lambda is written out instead of {@code SorceryData::new} because {@code builder} has
     * two overloads and the short form does not tell the compiler which one is meant.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SorceryData>> PLAYER_DATA =
        REGISTRY.register("player_data", () -> AttachmentType.builder(() -> new SorceryData())
            .serialize(SorceryData.CODEC)
            .copyOnDeath()
            .build());

    /**
     * {@code epicfight_sorcery:client_view}: on a client, the last copy of a player's state that
     * the server sent. It has no serializer, so it is never saved; the server sends it again
     * whenever the client gets a new player entity. It sits on the player entity, so what a
     * client knows about a player is gone when that entity is.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SorceryView>> CLIENT_VIEW =
        REGISTRY.register("client_view", () -> AttachmentType.builder(() -> SorceryView.DEFAULT).build());

    /**
     * {@code epicfight_sorcery:transient}: on the server, everything about a player that is not
     * saved: the fights they are in, a held Charge key, the stance wind-up, the debug switches
     * and what their clients were last told. One object for all of it, see
     * {@link SorceryTransient}; reach it through {@code SorceryPlayers.transientState}.
     * <p>
     * It has no serializer and no {@code copyOnDeath()} on purpose: a player who logs out or
     * dies comes back with no open fight, a released key and the debug switches off.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SorceryTransient>> TRANSIENT =
        REGISTRY.register("transient", () -> AttachmentType.builder(() -> new SorceryTransient()).build());
}
