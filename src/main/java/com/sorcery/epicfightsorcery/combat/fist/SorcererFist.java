package com.sorcery.epicfightsorcery.combat.fist;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryFightingStyles;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.slf4j.Logger;
import yesman.epicfight.api.ex_cap.managers.ItemPresetManager;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.WeaponCapabilityPresets;

/**
 * A Sorcerer's bare hands as an Epic Fight weapon (roadmap step 3.1).
 * <p>
 * Epic Fight keeps a weapon's moves in a "capability": the combo clips, the standing and running
 * clips, the weapon category. An empty hand has none of its own. This class builds one from the
 * preset {@code epicfight_sorcery:divergent_fist} and hands it to
 * {@code mixin/LivingEntityPatchMixin}, which gives it to Epic Fight whenever it asks what a
 * Sorcerer holds in an empty main hand. From then on Epic Fight treats the fists like any weapon
 * with that moveset: the combo, the dash attack and the stance come from the Divergent Fist
 * clips.
 * <p>
 * A Sorcerer has a fighting style ({@code core/data/FightingStyle}), and each style has a preset of
 * its own ({@code registry/SorceryFightingStyles}). So there is one capability per style, and a
 * player gets the one of their style. What a style changes in numbers is in
 * {@link FightingStyleEffects}.
 * <p>
 * What stays as it was:
 * <ul>
 *   <li>The weapon category is still "fist". So the Focus's charged hit, the technique's second
 *       impact and the bare-hand guard, which all ask for a fist, work unchanged, and a weapon in
 *       the off hand still takes over as Epic Fight's own rule says.</li>
 *   <li>Damage and attack speed: the preset adds no numbers of its own.</li>
 *   <li>A Human, and anything held in the main hand that Epic Fight knows as a weapon or tool.</li>
 * </ul>
 * An item Epic Fight has no data for (a torch, bread) counts as an empty hand for Epic Fight, so
 * a Sorcerer swings the Divergent Fist moves with it too.
 * <p>
 * The built capabilities are kept and reused, because the question is asked every tick and every
 * frame. They are thrown away when the game's data is loaded again ({@code /reload}, joining a
 * world), so a datapack that changes the preset is picked up. If building fails, the hand falls
 * back to Epic Fight's own fist moves and the next try comes a second later; the game never
 * crashes over it.
 * <p>
 * The clips a player stands and runs in are sent by the server when the held item changes. The
 * path and the style can change with nothing in the hand (the book, the awakening, a command),
 * so the player tick watches for that and asks Epic Fight to send the clips again.
 * <p>
 * The skill in the slot of the held weapon is not the capability's business here: the code of
 * Epic Fight that switches it reads the held item directly, sees an empty hand and closes the
 * slot. {@code combat/special/SpecialSlot} opens it again with the special moves of the style.
 */
public final class SorcererFist {
    private SorcererFist() {}

    private static final Logger LOGGER = LogUtils.getLogger();

    /** After a failed build, wait this long before the next try. */
    private static final long RETRY_AFTER_MILLIS = 1000L;

    /** Guards the build: in single player the server and the client ask from two threads. */
    private static final Object BUILD_LOCK = new Object();

    /** The built capability of each style. A style is missing until it was built. Safe to read from two threads. */
    private static final Map<FightingStyle, CapabilityItem> BUILT = new ConcurrentHashMap<>();

    /** Clock time before which no new build is tried. 0 = try at once. */
    private static volatile long noBuildBefore;

    /**
     * Server: the style whose clips each player's clients were last sent; empty for "none, Epic
     * Fight's own". A player who was never looked at is not in the map. Server thread only.
     */
    private static final Map<ServerPlayer, Optional<FightingStyle>> CLIPS_SENT_FOR = new WeakHashMap<>();

    /** Called once from the mod constructor. */
    public static void init() {
        NeoForge.EVENT_BUS.addListener(SorcererFist::onDataLoaded);
        NeoForge.EVENT_BUS.addListener(SorcererFist::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(SorcererFist::onClone);
    }

    /**
     * The capability of this player's empty main hand, or null when Epic Fight's own answer
     * stands (a Human, or the preset could not be built). Works on the server and on clients;
     * cheap enough for every tick and frame.
     */
    @Nullable
    public static CapabilityItem capabilityFor(Player player) {
        Optional<FightingStyle> style = SorceryPlayers.fightingStyleInUse(player);
        return style.isPresent() ? capability(style.get()) : null;
    }

    /** The bare-hand capability of one style, whoever asks. Null while it cannot be built. */
    @Nullable
    public static CapabilityItem capability(FightingStyle style) {
        CapabilityItem ready = BUILT.get(style);
        if (ready != null) {
            return ready;
        }
        if (System.currentTimeMillis() < noBuildBefore) {
            return null;
        }
        synchronized (BUILD_LOCK) {
            ready = BUILT.get(style);
            if (ready == null) {
                ready = build(style);
                if (ready != null) {
                    BUILT.put(style, ready);
                }
            }
            return ready;
        }
    }

    /**
     * The style a capability belongs to, or empty when it is not one of the bare-hand
     * capabilities built here. Epic Fight hands its events the capability it works with; this
     * is how {@link FightingStyleEffects} recognises a Sorcerer's fists.
     */
    public static Optional<FightingStyle> styleOf(@Nullable CapabilityItem capability) {
        if (capability == null || capability.isEmpty()) {
            return Optional.empty();
        }
        for (Map.Entry<FightingStyle, CapabilityItem> entry : BUILT.entrySet()) {
            // "==" on purpose: the very object that was handed out, not one that looks the same.
            if (entry.getValue() == capability) {
                return Optional.of(entry.getKey());
            }
        }
        return Optional.empty();
    }

    @Nullable
    private static CapabilityItem build(FightingStyle style) {
        try {
            // Null until Epic Fight has read its weapon presets, which happens when a world's data is loaded.
            CapabilityItem.Builder<?> preset = ItemPresetManager.get(SorceryFightingStyles.presetOf(style));
            if (preset == null) {
                return null;
            }
            // The same call Epic Fight makes when a datapack binds a preset to an item. It works on a
            // copy and adds what datapacks attached to the preset. "Air" is Minecraft's item for an empty hand.
            return WeaponCapabilityPresets.registerPreset(preset, Items.AIR).build();
        } catch (RuntimeException e) {
            noBuildBefore = System.currentTimeMillis() + RETRY_AFTER_MILLIS;
            LOGGER.error("Could not build the bare-hand capability of the fighting style '{}'; "
                + "bare hands keep Epic Fight's fist moves", style.id(), e);
            return null;
        }
    }

    /** Fires on both sides when the game's data was loaded or received again. */
    private static void onDataLoaded(TagsUpdatedEvent event) {
        BUILT.clear();
        noBuildBefore = 0L;
    }

    /**
     * The game makes a new player object after a death and on the way back from the End, and the
     * client's copy of it starts with Epic Fight's own clips.
     */
    private static void onClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer old) {
            forgetSentClips(old);
        }
    }

    /**
     * Has the next tick send the stance, walk and run again. Without it a respawned player keeps
     * Epic Fight's own until the held item changes: the new player gets the id of the old one,
     * two entities with the same id are equal, and so the map answers "already sent". Public for
     * a GameTest.
     */
    public static void forgetSentClips(ServerPlayer player) {
        CLIPS_SENT_FOR.remove(player);
    }

    /**
     * Server: when a player starts or stops using the fists' moveset, or changes the style, have
     * Epic Fight work out the standing and running clips again and send them to the clients.
     */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Optional<FightingStyle> inUse = SorceryPlayers.fightingStyleInUse(player);
        Optional<FightingStyle> sentFor = CLIPS_SENT_FOR.get(player);
        if (inUse.equals(sentFor)) {
            return;
        }
        if (sentFor == null && inUse.isEmpty()) {
            // A player seen for the first time who does not use the moveset: nothing to correct.
            CLIPS_SENT_FOR.put(player, inUse);
            return;
        }
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null || patch.getAnimator() == null) {
            // Epic Fight has not set this player up yet; the next tick tries again.
            return;
        }
        // "false" = send in any case, also when Epic Fight thinks nothing changed.
        patch.modifyLivingMotionByCurrentItem(false);
        CLIPS_SENT_FOR.put(player, inUse);
    }
}
