package com.sorcery.epicfightsorcery.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.FightVerdict.Limit;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** What counts in ordinary play and what debug mode lifts (the author, 2026-12-25). */
class FightVerdictTest {

    @Test
    void withNoLimitItCountsForEverybodyAndNotBecauseOfDebugMode() {
        for (boolean debug : new boolean[] {false, true}) {
            FightVerdict verdict = FightVerdict.of(debug, Limit.NONE, Limit.NONE);
            assertTrue(verdict.counts());
            assertFalse(verdict.onlyByDebugMode());
        }
    }

    @Test
    void withoutDebugModeEveryLimitStops() {
        for (Limit limit : EnumSet.complementOf(EnumSet.of(Limit.NONE))) {
            assertEquals(new FightVerdict(false, limit), FightVerdict.of(false, Limit.NONE, limit));
        }
    }

    @Test
    void debugModeLiftsTheLimitsThatAreAboutFarmingAndSaysWhichOne() {
        Set<Limit> stay = EnumSet.of(Limit.DEAD, Limit.SPECTATOR, Limit.NOT_A_MOB);
        for (Limit limit : EnumSet.complementOf(EnumSet.of(Limit.NONE))) {
            FightVerdict verdict = FightVerdict.of(true, limit);
            assertEquals(!stay.contains(limit), verdict.counts(), limit.name());
            assertEquals(limit, verdict.limit());
            assertEquals(!stay.contains(limit), verdict.onlyByDebugMode(), limit.name());
        }
    }

    @Test
    void theFirstReasonIsNamedAndALimitThatStaysWins() {
        assertEquals(new FightVerdict(true, Limit.CREATIVE), FightVerdict.of(true, Limit.CREATIVE, Limit.NONE, Limit.NO_FIGHT));
        assertEquals(new FightVerdict(false, Limit.NOT_A_MOB), FightVerdict.of(true, Limit.CREATIVE, Limit.NOT_A_MOB, Limit.NO_FIGHT));
        assertEquals(new FightVerdict(false, Limit.CREATIVE), FightVerdict.of(false, Limit.CREATIVE, Limit.NOT_A_MOB));
    }
}
