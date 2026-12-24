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
}
