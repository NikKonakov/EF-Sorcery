package com.sorcery.epicfightsorcery.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.ZoneMusicCue.Cue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The music of the Zone begins with it, ends with it and is silent at once when it is not wanted. */
class ZoneMusicCueTest {

    private final ZoneMusicCue cue = new ZoneMusicCue();

    @BeforeEach
    void joinsTheWorld() {
        assertEquals(Cue.NOTHING, this.cue.tick(true, true, false));
    }

    private Cue inZone() {
        return this.cue.tick(true, false, true);
    }

    private Cue outOfZone() {
        return this.cue.tick(true, false, false);
    }

    private void aZoneOf(int ticks) {
        assertEquals(Cue.BEGINS, inZone());
        for (int tick = 1; tick < ticks; tick++) {
            assertEquals(Cue.NOTHING, inZone());
        }
        assertTrue(this.cue.plays());
    }

    @Test
    void aZoneBeginsOnceAndEndsInTheTickItIsOver() {
        // The first Zone after joining is no other than the ones after it.
        for (int zone = 0; zone < 2; zone++) {
            aZoneOf(140);
            assertEquals(Cue.ENDS, outOfZone());
            assertFalse(this.cue.plays());
            assertEquals(Cue.NOTHING, outOfZone());
        }
    }

    @Test
    void itPlaysOnThroughAPortal() {
        aZoneOf(140);
        assertEquals(Cue.NOTHING, this.cue.tick(true, true, false));
        for (int tick = 0; tick < 5; tick++) {
            assertEquals(Cue.NOTHING, outOfZone());
        }
        assertEquals(Cue.NOTHING, inZone(), "the same Zone began a second time");
    }

    @Test
    void aZoneThatIsOverBehindThePortalEndsALittleLater() {
        aZoneOf(140);
        this.cue.tick(true, true, false);
        for (int tick = 1; tick < ZoneMusicCue.NEW_PLAYER_TICKS; tick++) {
            assertEquals(Cue.NOTHING, outOfZone());
        }
        assertEquals(Cue.ENDS, outOfZone());
    }

    /** The switch, a death and leaving the world. */
    @Test
    void itIsCutAtOnceAndWithoutAnEndPiece() {
        aZoneOf(5);
        assertEquals(Cue.IS_CUT, this.cue.tick(false, false, true));
        assertFalse(this.cue.plays());
        assertEquals(Cue.NOTHING, this.cue.tick(false, false, true));
        assertEquals(Cue.BEGINS, inZone(), "switched on again in the same Zone");
    }

    @Test
    void theEndPieceIsCutToo() {
        aZoneOf(140);
        assertEquals(Cue.ENDS, outOfZone());
        assertEquals(Cue.IS_CUT, this.cue.tick(false, false, false));
        assertEquals(Cue.NOTHING, outOfZone());
    }

    @Test
    void nothingIsHeardWhileItIsNotWanted() {
        for (boolean isInZone : new boolean[] {false, true, true, false}) {
            assertEquals(Cue.NOTHING, this.cue.tick(false, false, isInZone));
        }
    }
}
