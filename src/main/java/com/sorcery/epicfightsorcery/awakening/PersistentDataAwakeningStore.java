package com.sorcery.epicfightsorcery.awakening;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Stand-in storage for {@link AwakeningStore} until step 1.2 adds the mod's
 * own player data.
 * <p>
 * It keeps two booleans in NeoForge's persistent player data. Everything
 * under {@link Player#PERSISTED_NBT_TAG} is saved with the player and copied
 * to the new player object on respawn by NeoForge itself, so the values
 * survive a relog and a death without any event handler here.
 */
final class PersistentDataAwakeningStore implements AwakeningStore {

    static final PersistentDataAwakeningStore INSTANCE = new PersistentDataAwakeningStore();

    // Each value is written and read through the same constant, so the save
    // key and the load key can never drift apart (a known trap in AGENTS.md).
    private static final String ROOT_KEY = EpicFightSorcery.MOD_ID + "_awakening";
    private static final String RELIC_EATEN_KEY = "relic_eaten";
    private static final String SORCERER_KEY = "sorcerer";

    private PersistentDataAwakeningStore() {
    }

    @Override
    public boolean hasEatenRelic(Player player) {
        return read(player).getBoolean(RELIC_EATEN_KEY);
    }

    @Override
    public void setRelicEaten(ServerPlayer player, boolean eaten) {
        write(player, RELIC_EATEN_KEY, eaten);
    }

    @Override
    public boolean isSorcerer(Player player) {
        return read(player).getBoolean(SORCERER_KEY);
    }

    @Override
    public void setSorcerer(ServerPlayer player, boolean sorcerer) {
        write(player, SORCERER_KEY, sorcerer);
    }

    private static CompoundTag read(Player player) {
        // getCompound returns an empty tag when the key is missing, so a
        // player who never touched a relic reads as false for both values.
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT_KEY);
    }

    private static void write(Player player, String key, boolean value) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = persisted.getCompound(ROOT_KEY);
        root.putBoolean(key, value);
        // The tags returned above are detached copies when they did not exist
        // yet, so both are put back to make sure the change is stored.
        persisted.put(ROOT_KEY, root);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }
}
