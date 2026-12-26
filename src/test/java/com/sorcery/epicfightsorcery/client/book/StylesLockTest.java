package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The chain of the button that changes the style moves when something changed since the player last looked, and only then. */
class StylesLockTest {

    @Test
    void whatWasClosedBeforeTheFirstLookDoesNotMove() {
        ChainMotion motion = new StylesLock().motion(true, 1_000);
        assertTrue(motion.shut());
        assertEquals(1.0, motion.reach());
    }

    @Test
    void anOpenButtonHasNoChain() {
        assertNull(new StylesLock().motion(false, 1_000));
    }

    @Test
    void rightAfterTheChoiceTheChainRunsIn() {
        StylesLock lock = new StylesLock();
        lock.isAbsent();
        assertEquals(0.0, lock.motion(true, 1_000).reach());
        assertFalse(lock.motion(true, 1_000 + ChainMotion.SNAPS_SHUT - 1).shut());
        assertTrue(lock.motion(true, 1_000 + ChainMotion.SNAPS_SHUT).shut());
    }

    @Test
    void inAnotherWorldNothingMoves() {
        StylesLock lock = new StylesLock();
        lock.motion(false, 0);
        lock.forget();
        assertTrue(lock.motion(true, 1_000).shut());
    }

    @Test
    void aRelicBreaksTheChainOnceAndLosingItClosesItAgain() {
        StylesLock lock = new StylesLock();
        lock.motion(true, 0);
        assertNotNull(lock.motion(false, 1_000));
        assertNotNull(lock.motion(false, 1_000 + ChainMotion.BROKEN - 1));
        assertNull(lock.motion(false, 1_000 + ChainMotion.BROKEN));
        assertNull(lock.motion(false, 100_000));
        assertEquals(0.0, lock.motion(true, 200_000).reach());
    }
}
