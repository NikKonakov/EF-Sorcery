package com.sorcery.epicfightsorcery.fist;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryItemPresets;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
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
 * What stays as it was:
 * <ul>
 *   <li>The weapon category is still "fist". So the Buffer's charged hit, the technique's second
 *       impact and the bare-hand guard, which all ask for a fist, work unchanged, and a weapon in
 *       the off hand still takes over as Epic Fight's own rule says.</li>
 *   <li>Damage and attack speed: the preset adds no numbers of its own.</li>
 *   <li>A Human, and anything held in the main hand that Epic Fight knows as a weapon or tool.</li>
 * </ul>
 * An item Epic Fight has no data for (a torch, bread) counts as an empty hand for Epic Fight, so
 * a Sorcerer swings the Divergent Fist moves with it too.
 * <p>
 * The built capability is kept and reused, because the question is asked every tick and every
 * frame. It is thrown away when the game's data is loaded again ({@code /reload}, joining a
 * world), so a datapack that changes the preset is picked up. If building fails, the hand falls
 * back to Epic Fight's own fist moves and the next try comes a second later; the game never
 * crashes over it.
 * <p>
 * The clips a player stands and runs in are sent by the server when the held item changes. The
 * path can change with nothing in the hand (the book, the awakening, a command), so the player
 * tick watches for that and asks Epic Fight to send the clips again.
 * <p>
 * Not done here: an innate skill for the fists. The Divergent Fist moveset has none yet; when it
 * gets one, Epic Fight's hook {@code CHANGE_INNATE_SKILL} has to register it, because the code
 * that switches innate skills reads the held item directly and sees an empty hand.
 */
public final class SorcererFist {
    private SorcererFist() {}

    private static final Logger LOGGER = LogUtils.getLogger();

    /** After a failed build, wait this long before the next try. */
    private static final long RETRY_AFTER_MILLIS = 1000L;

    /** Guards the build: in single player the server and the client ask from two threads. */
    private static final Object BUILD_LOCK = new Object();

    /** The built capability, or null when it has to be built. Volatile: read from two threads. */
    @Nullable
    private static volatile CapabilityItem built;

    /** Clock time before which no new build is tried. 0 = try at once. */
    private static volatile long noBuildBefore;

    /** Server: whether each player's clients were last sent the fists' clips. Server thread only. */
    private static final Map<ServerPlayer, Boolean> CLIPS_SENT_FOR = new WeakHashMap<>();

    /** Called once from the mod constructor. */
    public static void init() {
        NeoForge.EVENT_BUS.addListener(SorcererFist::onDataLoaded);
        NeoForge.EVENT_BUS.addListener(SorcererFist::onPlayerTick);
    }

    /**
     * True when this player's empty main hand uses the Divergent Fist moveset. Works on the
     * server and on clients; cheap enough for every tick and frame.
     */
    public static boolean isActive(Player player) {
        return SorceryPlayers.usesDivergentFist(player);
    }

    /**
     * The capability of this player's empty main hand, or null when Epic Fight's own answer
     * stands (a Human, or the preset could not be built).
     */
    @Nullable
    public static CapabilityItem capabilityFor(Player player) {
        if (!isActive(player)) {
            return null;
        }
        return capability();
    }

    /** The Divergent Fist capability itself, whoever asks. Null while it cannot be built. */
    @Nullable
    public static CapabilityItem capability() {
        CapabilityItem ready = built;
        if (ready != null) {
            return ready;
        }
        if (System.currentTimeMillis() < noBuildBefore) {
            return null;
        }
        synchronized (BUILD_LOCK) {
            if (built == null) {
                built = build();
            }
            return built;
        }
    }

    @Nullable
    private static CapabilityItem build() {
        try {
            // Null until Epic Fight has read its weapon presets, which happens when a world's data is loaded.
            CapabilityItem.Builder<?> preset = ItemPresetManager.get(SorceryItemPresets.DIVERGENT_FIST);
            if (preset == null) {
                return null;
            }
            // The same call Epic Fight makes when a datapack binds a preset to an item. It works on a
            // copy and adds what datapacks attached to the preset. "Air" is Minecraft's item for an empty hand.
            return WeaponCapabilityPresets.registerPreset(preset, Items.AIR).build();
        } catch (RuntimeException e) {
            noBuildBefore = System.currentTimeMillis() + RETRY_AFTER_MILLIS;
            LOGGER.error("Could not build the Divergent Fist bare-hand capability; bare hands keep Epic Fight's fist moves", e);
            return null;
        }
    }

    /** Fires on both sides when the game's data was loaded or received again. */
    private static void onDataLoaded(TagsUpdatedEvent event) {
        built = null;
        noBuildBefore = 0L;
    }

    /**
     * Server: when a player starts or stops using the fists' moveset, have Epic Fight work out
     * the standing and running clips again and send them to the clients.
     */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        boolean active = isActive(player);
        Boolean sentFor = CLIPS_SENT_FOR.get(player);
        if (sentFor != null && sentFor == active) {
            return;
        }
        if (sentFor == null && !active) {
            // A player seen for the first time who does not use the moveset: nothing to correct.
            CLIPS_SENT_FOR.put(player, false);
            return;
        }
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null || patch.getAnimator() == null) {
            // Epic Fight has not set this player up yet; the next tick tries again.
            return;
        }
        // "false" = send in any case, also when Epic Fight thinks nothing changed.
        patch.modifyLivingMotionByCurrentItem(false);
        CLIPS_SENT_FOR.put(player, active);
    }
}
