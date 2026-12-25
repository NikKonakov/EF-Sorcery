package com.sorcery.epicfightsorcery.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.special.CrouchJump.Tell;
import org.junit.jupiter.api.Test;

class CrouchJumpTest {

    private final CrouchJump key = new CrouchJump();

    @Test
    void aHeldKeyIsToldOnceAndSoIsLettingGo() {
        assertEquals(Tell.PRESSED, key.tick(true, true, true));
        assertEquals(Tell.NOTHING, key.tick(true, true, true));
        assertTrue(key.isOurs());
        assertEquals(Tell.LET_GO, key.tick(false, true, true));
        assertEquals(Tell.NOTHING, key.tick(false, true, true));
        assertFalse(key.isOurs());
    }

    /** Whoever does not crouch, or walks, jumps as always; crouching with the key already down changes nothing. */
    @Test
    void anOrdinaryJumpStaysOne() {
        assertEquals(Tell.NOTHING, key.tick(true, false, true));
        assertFalse(key.isOurs());
        assertEquals(Tell.NOTHING, key.tick(true, true, true));
        assertFalse(key.isOurs());
        assertEquals(Tell.NOTHING, key.tick(false, true, true));
    }

    /** During the leap he does not crouch any more. The key is still down when he lands, and must not make him jump. */
    @Test
    void theKeyStaysTheMovesUntilItIsLetGo() {
        key.tick(true, true, true);
        assertEquals(Tell.NOTHING, key.tick(true, false, false));
        assertTrue(key.isOurs());
        assertEquals(Tell.NOTHING, key.tick(true, true, true));
    }

    @Test
    void aKeyPressedDuringAnotherBlowWaits() {
        assertEquals(Tell.NOTHING, key.tick(true, true, false));
        assertTrue(key.isOurs());
        assertEquals(Tell.PRESSED, key.tick(true, true, true));
    }

    @Test
    void lettingGoOfAKeyThatWaitedSaysNothing() {
        key.tick(true, true, false);
        assertEquals(Tell.NOTHING, key.tick(false, true, true));
    }
}
