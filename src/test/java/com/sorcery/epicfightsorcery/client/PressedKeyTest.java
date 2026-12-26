package com.sorcery.epicfightsorcery.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PressedKeyTest {

    @Test
    void aHeldKeyCountsFromWhenItWentDown() {
        PressedKey key = new PressedKey();
        assertEquals(0, key.ticksAgo());
        key.tick(false);
        key.tick(true);
        assertEquals(0, key.ticksAgo());
        key.tick(true);
        key.tick(true);
        assertEquals(2, key.ticksAgo());
        key.tick(false);
        assertEquals(3, key.ticksAgo(), "a click is told from a held key when it comes up");
        key.tick(false);
        assertEquals(0, key.ticksAgo(), "that press is over");
        key.tick(true);
        assertEquals(0, key.ticksAgo(), "a new one");
    }

    @Test
    void aClickBetweenTwoTicksIsNow() {
        PressedKey key = new PressedKey();
        for (int tick = 0; tick < 5; tick++) {
            key.tick(false);
        }
        assertEquals(0, key.ticksAgo());
    }
}
