package com.sorcery.epicfightsorcery.fist;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.special.SpecialRules;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Powerhouse's ram closes a distance and is no attack for up close (the author, Dec 27: it is a gap closer, "and not simply to attack"). With
 * somebody near, its clip begins so late that the elbow was there sooner than the fist of his first ordinary hit. So there the key gives him
 * the ordinary hit, also out of a run, and the ram only from further away. The other styles strike sooner standing than out of a run and need no such rule.
 */
public final class RamFromAfar {
    private RamFromAfar() {}

    /** Testers who ram from every distance. By their ids, so that a death does not change it. */
    private static final Set<UUID> OFF_FOR_TEST = new HashSet<>();

    /** For {@code testui/TestSwitch}. */
    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.contains(player.getUUID());
    }

    public static void toggleForTest(ServerPlayer player) {
        if (!OFF_FOR_TEST.remove(player.getUUID())) {
            OFF_FOR_TEST.add(player.getUUID());
        }
    }

    /** Server, at the click of somebody who runs. Is the enemy so near that he strikes as if he stood? */
    public static boolean isTooNear(ServerPlayerPatch patch, FightingStyle style) {
        if (style != FightingStyle.BRACED || isOffForTest(patch.getOriginal())
            // Before that Epic Fight gives the ordinary hit anyway.
            || patch.getSprintTickCount() < SpecialRules.SPRINT_TICKS
            || !(SorceryStyleHits.of(style).sprint().get() instanceof SprintHit ram) || !ram.wouldBeginLatest(patch)) {
            return false;
        }
        FightLog.note(patch.getOriginal(), "Too near for the ram: an ordinary hit.");
        return true;
    }
}
