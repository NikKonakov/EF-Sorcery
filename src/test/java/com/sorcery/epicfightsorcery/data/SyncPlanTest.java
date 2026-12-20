package com.sorcery.epicfightsorcery.data;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Who is sent a player's state in a tick, one rule per test. The server keeps the two small
 * parts of the view as it last sent them and compares; these tests play that comparison
 * without a game.
 */
class SyncPlanTest {

    private static final SorceryView.Shown AT_REST =
        new SorceryView.Shown(SorceryPath.SORCERER, TechniqueStage.NONE, true, false);
    private static final SorceryView.Shown IN_STANCE =
        new SorceryView.Shown(SorceryPath.SORCERER, TechniqueStage.NONE, true, true);
    private static final SorceryView.Own CALM = new SorceryView.Own(30.0F, 0.0F, false);

    @Test
    void aPlayerAtRestCostsNoPackets() {
        SyncPlan plan = SyncPlan.of(AT_REST, CALM, AT_REST, CALM, false);

        assertFalse(plan.sendsAnything());
        assertFalse(plan.toOwner());
        assertFalse(plan.toWatchers());
    }

    @Test
    void aChangedNumberGoesToThePlayerAlone() {
        // Charging moves the Buffer every tick. Nobody else is told, so watching a player
        // charge costs their clients nothing.
        SorceryView.Own charging = new SorceryView.Own(29.0F, 0.05F, false);

        SyncPlan plan = SyncPlan.of(AT_REST, CALM, AT_REST, charging, false);

        assertTrue(plan.toOwner());
        assertFalse(plan.toWatchers());
    }

    @Test
    void theStartOfAFightGoesToThePlayerAlone() {
        SorceryView.Own fighting = new SorceryView.Own(30.0F, 0.0F, true);

        SyncPlan plan = SyncPlan.of(AT_REST, CALM, AT_REST, fighting, false);

        assertTrue(plan.toOwner());
        assertFalse(plan.toWatchers());
    }

    @Test
    void theStartOfAStanceGoesToEveryone() {
        SyncPlan plan = SyncPlan.of(AT_REST, CALM, IN_STANCE, CALM, false);

        assertTrue(plan.toOwner(), "the player's own client draws the pose too");
        assertTrue(plan.toWatchers());
    }

    @Test
    void theEndOfAStanceGoesToEveryoneToo() {
        // The bug this replaces: watchers heard of the start and, if they looked away, never
        // of the end. The end is a change like any other.
        SyncPlan plan = SyncPlan.of(IN_STANCE, CALM, AT_REST, CALM, false);

        assertTrue(plan.toOwner());
        assertTrue(plan.toWatchers());
    }

    @Test
    void newProgressGoesToThePlayerAlone() {
        SyncPlan plan = SyncPlan.of(AT_REST, CALM, AT_REST, CALM, true);

        assertTrue(plan.toOwner());
        assertFalse(plan.toWatchers(), "other players do not get CE steps or feats");
    }

    @Test
    void aPlayerWhoWasNeverSyncedGetsEverything() {
        // A new player entity, after a respawn for example: nothing was sent for it yet.
        SyncPlan plan = SyncPlan.of(null, null, AT_REST, CALM, false);

        assertTrue(plan.toOwner());
        assertTrue(plan.toWatchers());
    }
}
