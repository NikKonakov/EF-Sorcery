package com.sorcery.epicfightsorcery.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class KeptClickTest {

    /** What Epic Fight gives every key that comes too early. */
    private static final int EPIC_FIGHT = 8;

    @Test
    void aClickAtTheStartOfASlowHitLastsUntilTheNextMayStart() {
        // Braced, the last hit: 0.08 s of blend and 0.75 s of clip at 0.85 speed are 0.98 s, 20 ticks.
        int kept = KeptClick.ticks(0.08F + 0.75F, 0.85F, EPIC_FIGHT);
        assertTrue(kept >= 20 && kept <= 24, "kept for " + kept + " ticks");
    }

    @Test
    void aFastHitKeepsEpicFightsTime() {
        assertEquals(EPIC_FIGHT, KeptClick.ticks(0.10F, 1.15F, EPIC_FIGHT));
        assertEquals(EPIC_FIGHT, KeptClick.ticks(0.0F, 1.0F, EPIC_FIGHT));
        assertEquals(EPIC_FIGHT, KeptClick.ticks(-0.2F, 1.0F, EPIC_FIGHT));
    }

    @Test
    void aNumberThatMakesNoSenseChangesNothingForLong() {
        assertEquals(EPIC_FIGHT, KeptClick.ticks(0.5F, 0.0F, EPIC_FIGHT));
        assertEquals(EPIC_FIGHT, KeptClick.ticks(Float.NaN, 1.0F, EPIC_FIGHT));
        assertEquals(40, KeptClick.ticks(0.75F, 0.01F, EPIC_FIGHT));
    }

    /** In a special in the middle of a series: as long as he is not free the note stays, and then Epic Fight's own time ends it. */
    @Test
    void aClickInASpecialOfTheSeriesWaitsUntilHeIsFree() {
        int left = EPIC_FIGHT;
        // A second and a half of held picture and landing: far longer than Epic Fight keeps it.
        for (int tick = 0; tick < 30; tick++) {
            left = KeptClick.waits(left) - 1;
            assertTrue(left > 0, "forgotten in tick " + tick);
        }
        for (int tick = 0; tick < 3; tick++) {
            left--;
        }
        assertTrue(left <= 0, "it stays when nothing keeps it any more");
        assertEquals(0, KeptClick.waits(0), "a note that is over comes back");
        assertEquals(-1, KeptClick.waits(-1), "Epic Fight's sign for a key that is held down");
    }

    /** The author, Dec 26: whom a blow has thrown up gets his special when he lands, however long he flies. */
    @Test
    void whoeverIsThrownUpGetsHisSpecialAtTheLanding() {
        int left = 1;
        for (int tick = 0; tick < 100; tick++) {
            left = KeptClick.untilHeLands(left) - 1;
        }
        assertEquals(EPIC_FIGHT - 1, left, "after the landing it has Epic Fight's own time");
        assertEquals(0, KeptClick.untilHeLands(0), "a note that is over comes back");
        assertEquals(-1, KeptClick.untilHeLands(-1), "Epic Fight's sign for a key that is held down");
    }

    @Test
    void aHeldPictureCostsNoClick() {
        // The shoulder shove at the longest picture: 0.45 s in place of 0.35.
        assertEquals(EPIC_FIGHT + 2, KeptClick.longerBy(0.45F - 0.35F, EPIC_FIGHT));
        assertEquals(EPIC_FIGHT, KeptClick.longerBy(0.0F, EPIC_FIGHT));
        assertEquals(EPIC_FIGHT, KeptClick.longerBy(-0.3F, EPIC_FIGHT));
    }
}
