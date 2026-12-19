package com.sorcery.epicfightsorcery.book;

import net.minecraft.server.level.ServerPlayer;

/**
 * The one place where the book touches player data, on the server.
 * <p>
 * The book was built before the mod's saved player data (roadmap step 1.2),
 * so it reads and writes through this small interface. Today
 * {@link StandInBookDataSource} sits behind it. When step 1.2 is merged, write
 * a second implementation over the data attachment and pass it to
 * {@link SorceryBook#setSource}; nothing else in the book has to change.
 */
public interface BookDataSource {

    /** Builds the snapshot the book shows for this player. */
    BookState read(ServerPlayer player);

    /**
     * Stores the one-time path choice. {@link SorceryBook} calls it only after
     * {@link BookRules#checkChoice} said OK. Picking Sorcerer here means
     * "starts awakened": Reinforcement open, no technique stage yet.
     */
    void choosePath(ServerPlayer player, SorceryPath path);

    /** Sets or clears the "something new" flag behind the "!" icon. */
    void setHasNew(ServerPlayer player, boolean hasNew);
}
