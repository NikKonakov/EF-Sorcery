package com.sorcery.epicfightsorcery.energy.vow;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.sorcery.epicfightsorcery.energy.vow.OvertimeClock.Phase;
import org.junit.jupiter.api.Test;

/** When the vow of Overtime holds its owner back and when it lets go. */
class OvertimeClockTest {
    private static final int SEALED = 300;
    private static final int LATE = 900;

    private static OvertimeClock after(int ticks, int opponents) {
        OvertimeClock clock = new OvertimeClock();
        for (int tick = 0; tick < ticks; tick++) {
            clock.tick(true, opponents);
        }
        return clock;
    }

    @Test
    void everyFightBeginsHeldBack() {
        assertEquals(Phase.SEALED, new OvertimeClock().phase(SEALED, LATE), "the blow that begins the fight");
        assertEquals(Phase.SEALED, after(SEALED - 1, 1).phase(SEALED, LATE));
    }

    @Test
    void againstOneAloneHeIsFreeAsSoonAsTheBeginningIsOver() {
        assertEquals(Phase.OPEN, after(SEALED, 1).phase(SEALED, LATE));
    }

    @Test
    void amongSeveralHeWaitsUntilTheFightIsLong() {
        assertEquals(Phase.PLAIN, after(SEALED, 2).phase(SEALED, LATE));
        assertEquals(Phase.PLAIN, after(LATE - 1, 2).phase(SEALED, LATE));
        assertEquals(Phase.OPEN, after(LATE, 2).phase(SEALED, LATE));
    }

    @Test
    void whoeverHasSlainAllButOneIsNotInADuel() {
        OvertimeClock clock = after(SEALED, 2);
        clock.tick(true, 1);
        assertEquals(Phase.PLAIN, clock.phase(SEALED, LATE));
    }

    @Test
    void aFightThatIsOverIsForgotten() {
        OvertimeClock clock = after(LATE, 3);
        clock.tick(false, 0);
        assertEquals(0, clock.ticks());
        assertEquals(Phase.SEALED, clock.phase(SEALED, LATE));
        for (int tick = 0; tick < SEALED; tick++) {
            clock.tick(true, 1);
        }
        assertEquals(Phase.OPEN, clock.phase(SEALED, LATE), "the many of the fight before do not count");
    }
}
