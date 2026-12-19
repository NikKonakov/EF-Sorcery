package com.sorcery.epicfightsorcery.awakening;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * The two facts the awakening needs to remember about a player: "has eaten a
 * Cursed Relic" and "is a Sorcerer".
 * <p>
 * It exists so that the world and awakening code (milestone M5) does not care
 * where those facts are stored. Today they sit in a stand-in
 * ({@link PersistentDataAwakeningStore}); once step 1.2 adds the mod's real
 * player data, only {@link #get()} has to change.
 * <p>
 * Reads are correct on the server only. Nothing here is sent to clients yet;
 * that is the job of the sync payload from step 1.3.
 */
public interface AwakeningStore {

    /** The store every caller uses. Swap the stand-in here when step 1.2 lands. */
    static AwakeningStore get() {
        return PersistentDataAwakeningStore.INSTANCE;
    }

    /** True once the player has eaten a Cursed Relic (step 2 of the awakening). */
    boolean hasEatenRelic(Player player);

    void setRelicEaten(ServerPlayer player, boolean eaten);

    /** True once the player walks the Sorcerer path. */
    boolean isSorcerer(Player player);

    void setSorcerer(ServerPlayer player, boolean sorcerer);
}
