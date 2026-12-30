package com.sorcery.epicfightsorcery.energy.vow;

import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.progress.vow.AncientVows;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * The Ancient Vow of the Still Core. He begins every fight with much, because his reserve is deep and his Focus waits for him between two fights,
 * and fills little in it: a vow for whoever plans a fight and not for whoever wants a long one.
 */
public final class StillCore {
    private StillCore() {}

    private static boolean isKept(Player player) {
        return AncientVows.keeps(player, AncientVow.STILL_CORE);
    }

    /** Both sides, on a client for its own player. The share of the full pool that comes back to him by itself. */
    public static float reserveShare(Player player) {
        return (isKept(player) ? SorceryConfig.VOWS.stillCoreReserve : SorceryConfig.ENERGY.reserveShare).get().floatValue();
    }

    /** Server. How many times as much cursed energy a hit gives him, one of his or one he takes. */
    public static float gains(ServerPlayer player) {
        return isKept(player) ? SorceryConfig.VOWS.stillCoreGain.get().floatValue() : 1.0F;
    }

    /** Server. Does his Focus keep its level now, however long it waits? */
    public static boolean keepsTheFocus(ServerPlayer player) {
        return isKept(player) && !CombatTracker.isInCombat(player);
    }
}
