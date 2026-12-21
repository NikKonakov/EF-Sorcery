package com.sorcery.epicfightsorcery.dummy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** What the training dummy tells the player who hits it: the damage, the delay of the second impact, the stun. */
class TrainingDummyLogTest {

    @Test
    void aHitIsReportedWithItsDamageKindAndMove() {
        TrainingDummyLog log = new TrainingDummyLog();
        assertEquals("[dummy] Hit: 3.8 damage (player_attack), move divergent_fist_auto_2.",
            log.hit(3.75F, "player_attack", "divergent_fist_auto_2"));
    }

    @Test
    void aHitWithNoKnownMoveNamesNone() {
        // A vanilla punch outside battle mode plays no attack clip.
        TrainingDummyLog log = new TrainingDummyLog();
        assertEquals("[dummy] Hit: 1.0 damage (player_attack).", log.hit(1.0F, "player_attack", ""));
        assertEquals("[dummy] Hit: 1.0 damage (player_attack).", log.hit(1.0F, "player_attack", null));
    }

    @Test
    void theSecondImpactSaysHowLongAfterItsOwnPunchItCame() {
        // Counted from the punch that fired it, not from the latest punch: in the middle of a combo
        // the latest punch can be a few ticks old while the impact still waited its full second.
        TrainingDummyLog log = new TrainingDummyLog();
        assertEquals("[dummy] Second impact: 4.0 damage, 20 ticks (1.0 s) after the punch that fired it.",
            log.secondImpact(4.0F, 20L));
    }

    @Test
    void aSecondImpactWithNoPunchBehindItHasNoDelayToTell() {
        TrainingDummyLog log = new TrainingDummyLog();
        assertEquals("[dummy] Second impact: 4.0 damage.", log.secondImpact(4.0F, -1L));
    }

    @Test
    void aStunIsReportedOnceWhenItEndsWithItsLength() {
        TrainingDummyLog log = new TrainingDummyLog();
        assertFalse(log.tick(false).isPresent(), "nothing to tell while nothing happens");
        for (int tick = 0; tick < 18; tick++) {
            assertFalse(log.tick(true).isPresent(), "a stun is told when it ends, not while it lasts");
        }
        assertEquals(Optional.of("[dummy] Stunned for 18 ticks (0.9 s). It can act again."), log.tick(false));
        assertFalse(log.tick(false).isPresent(), "one stun, one line");
    }

    @Test
    void twoStunsWithAGapAreTwoLines() {
        TrainingDummyLog log = new TrainingDummyLog();
        log.tick(true);
        log.tick(true);
        assertTrue(log.tick(false).orElseThrow().contains("2 ticks (0.1 s)"));
        log.tick(true);
        assertTrue(log.tick(false).orElseThrow().contains("1 tick (0.1 s)"));
    }
}
