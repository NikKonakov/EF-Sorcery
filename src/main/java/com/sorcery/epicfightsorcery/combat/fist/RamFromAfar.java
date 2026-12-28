package com.sorcery.epicfightsorcery.combat.fist;

import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.testui.Testers;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import net.minecraft.server.level.ServerPlayer;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Powerhouse's ram closes a distance and is no attack for up close (the author, Dec 27: it is a gap closer, "and not simply to attack"). With
 * somebody near, its clip begins so late that the elbow was there sooner than the fist of his first ordinary hit. So there the key gives him
 * the ordinary hit, also out of a run, and the ram only from further away. The other styles strike sooner standing than out of a run and need no such rule.
 */
public final class RamFromAfar {
    private RamFromAfar() {}

    /** Testers who ram from every distance. */
    private static final Testers OFF_FOR_TEST = new Testers();

    /** For {@code dev/testui/TestSwitch}. */
    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.has(player);
    }

    public static void toggleForTest(ServerPlayer player) {
        OFF_FOR_TEST.toggle(player);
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
