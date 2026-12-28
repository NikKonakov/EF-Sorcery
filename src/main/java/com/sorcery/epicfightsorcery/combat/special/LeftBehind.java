package com.sorcery.epicfightsorcery.combat.special;

import net.minecraft.server.level.ServerPlayer;

/**
 * Something a special has left at a place: it goes on by itself when the clip is over, and through the next special too. {@link SpecialCast} keeps
 * them, {@link SpecialMoves} asks each one once a tick. Server only.
 */
interface LeftBehind {
    /** One tick. @return false once it is over, or when the player died or went to another world */
    boolean runsOn(ServerPlayer player);
}
