package com.sorcery.epicfightsorcery.fist;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.player.ModifyComboCounter;

/**
 * Server. Epic Fight forgets how far a series is 17 ticks after the next hit could have started. The mod's
 * own hits keep it as long as {@link StruckPose the struck pose} shows that the series goes on, so the pose
 * never promises a hit that would start the series anew.
 */
public final class SeriesMemory {
    private SeriesMemory() {}

    /** Called once from the mod constructor. */
    public static void init() {
        EpicFightEventHooks.Player.MODIFY_COMBO_COUNTER.registerEvent(SeriesMemory::keep);
    }

    private static void keep(ModifyComboCounter event) {
        if (event.getCausal() == ModifyComboCounter.Causal.TIME_EXPIRED
                && SpecialMoves.styleInHand(event.getPlayerPatch()).isPresent()
                && event.getPlayerPatch().getTickSinceLastAction()
                    <= StruckPoseRules.memoryTicks(SorceryConfig.STYLE_SERIES_POSE_SECONDS.get().floatValue())) {
            event.setNextValue(event.getPrevValue());
        }
    }
}
