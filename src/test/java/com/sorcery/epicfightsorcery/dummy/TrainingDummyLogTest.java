package com.sorcery.epicfightsorcery.dummy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** What the training dummy tells the player who hits it: the damage, the delay of the second impact, the stun. */
class TrainingDummyLogTest {

    @Test
    void aPunchIsReportedWithItsDamageAndKind() {
        TrainingDummyLog log = new TrainingDummyLog();
        assertEquals("[dummy] Hit: 3.8 damage (player_attack).", log.hit(100L, 3.75F, "player_attack", false));
    }

    @Test
    void theSecondImpactSaysHowLongAfterThePunchItCame() {
        TrainingDummyLog log = new TrainingDummyLog();
        log.hit(100L, 3.75F, "player_attack", false);
        assertEquals("[dummy] Second impact: 4.0 damage, 20 ticks (1.0 s) after the latest punch.",
            log.hit(120L, 4.0F, "divergent_fist", true));
    }

    @Test
    void theDelayIsCountedFromTheLatestPunch() {
        TrainingDummyLog log = new TrainingDummyLog();
        log.hit(100L, 3.75F, "player_attack", false);
        log.hit(108L, 3.75F, "player_attack", false);
        // The impact of the first punch arrives 12 ticks after the second punch.
        String line = log.hit(120L, 4.0F, "divergent_fist", true);
        assertTrue(line.contains("12 ticks (0.6 s) after the latest punch"), line);
    }

    @Test
    void aSecondImpactWithNoPunchBeforeItHasNoDelayToTell() {
        TrainingDummyLog log = new TrainingDummyLog();
        assertEquals("[dummy] Second impact: 4.0 damage.", log.hit(120L, 4.0F, "divergent_fist", true));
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
