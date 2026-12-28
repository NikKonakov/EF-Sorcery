package com.sorcery.epicfightsorcery.core.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Who is told when something about a player changes. */
class SyncPlanTest {

    private static final SyncPlan NOBODY = new SyncPlan(false, false);
    private static final SyncPlan OWNER_ONLY = new SyncPlan(true, false);
    private static final SyncPlan EVERYBODY = new SyncPlan(true, true);

    private final SorceryData data = new SorceryData();
    private final SorceryView sent = data.toUpdate();

    private SyncPlan plan() {
        return SyncPlan.of(sent, data.toUpdate(), false);
    }

    @Test
    void aPlayerAtRestCostsNoPackets() {
        assertEquals(NOBODY, plan());
    }

    @Test
    void theFirstSyncTellsEverybody() {
        assertEquals(EVERYBODY, SyncPlan.of(null, sent, false));
    }

    @Test
    void energyAndFocusAreForThePlayersOwnClient() {
        data.setCursedEnergy(3.0F);
        assertEquals(OWNER_ONLY, plan());
        data.setCursedEnergy(0.0F);
        data.setFocus(0.5F);
        assertEquals(OWNER_ONLY, plan());
    }

    @Test
    void aFightIsForThePlayersOwnClientAndAStanceForEverybody() {
        assertEquals(OWNER_ONLY, SyncPlan.of(sent, sent.withUnsaved(0, EnergyShown.NONE, true, false, false, JumpShown.NONE), false));
        assertEquals(EVERYBODY, SyncPlan.of(sent, sent.withUnsaved(1, EnergyShown.NONE, false, false, false, JumpShown.NONE), false));
        assertEquals(EVERYBODY, SyncPlan.of(sent, sent.withUnsaved(0, EnergyShown.NONE, false, true, false, JumpShown.NONE), false), "the violet forearms");
        assertEquals(EVERYBODY, SyncPlan.of(sent, sent.withUnsaved(0, EnergyShown.NONE, false, false, true, JumpShown.NONE), false), "the wall before his guard");
        assertEquals(EVERYBODY, SyncPlan.of(sent, sent.withUnsaved(0, EnergyShown.NONE, false, false, false, new JumpShown(2, JumpShown.NOBODY, 0.0F)), false), "the pushes off the air");
        assertEquals(EVERYBODY, SyncPlan.of(sent.withUnsaved(1, EnergyShown.NONE, false, false, false, JumpShown.NONE), sent, false));
    }

    @Test
    void whatOthersCanSeeIsForEverybody() {
        data.setFightingStyle(FightingStyle.STEP_IN);
        assertEquals(EVERYBODY, plan());
        data.setFightingStyle(FightingStyle.DEFAULT);
        data.setPath(SorceryPath.SORCERER);
        assertEquals(EVERYBODY, plan());
    }

    @Test
    void changedProgressIsForThePlayersOwnClient() {
        assertEquals(OWNER_ONLY, SyncPlan.of(sent, sent, true));
    }
}
