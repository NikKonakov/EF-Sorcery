package com.sorcery.epicfightsorcery.fist;

import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.player.ModifyComboCounter;

/**
 * Server. Epic Fight forgets how far a series is about 0.8 seconds after the next hit could have started.
 * That is longer than {@link BlowPause the pause} of half a second, and stays as it is. Only when somebody sets
 * the pause longer than that, the series is kept until it ends: the pause never promises a hit that would
 * start the series anew.
 */
public final class SeriesMemory {
    private SeriesMemory() {}

    /** Called once from the mod constructor. */
    public static void init() {
        EpicFightEventHooks.Player.MODIFY_COMBO_COUNTER.registerEvent(SeriesMemory::keep);
    }

    private static void keep(ModifyComboCounter event) {
        if (event.getCausal() == ModifyComboCounter.Causal.TIME_EXPIRED && BlowPause.isStandingFree(event.getPlayerPatch())) {
            event.setNextValue(event.getPrevValue());
        }
    }
}
