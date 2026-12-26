package com.sorcery.epicfightsorcery.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class KeyToldTest {

    @Test
    void theServerIsToldOnceForEveryChange() {
        KeyTold told = new KeyTold();
        Object player = new Object();
        assertTrue(told.changes(player, false), "a new player entity is told even that the key is up");
        assertFalse(told.changes(player, false));
        assertTrue(told.changes(player, true));
        assertFalse(told.changes(player, true), "a key that stays down is told once");
        assertTrue(told.changes(player, false));
    }

    @Test
    void aNewPlayerEntityIsToldAgainWhatTheOldOneWasTold() {
        KeyTold told = new KeyTold();
        Object before = new Object();
        told.changes(before, true);
        assertTrue(told.changes(new Object(), true), "after a respawn the server may have forgotten the held key");
        told.forget();
        assertTrue(told.changes(before, false), "after leaving the world everybody is new");
    }
}
