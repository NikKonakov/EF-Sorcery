package com.sorcery.epicfightsorcery.dev.testui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The yes-or-no rules of the test UI, without a running game. */
class TestUiRulesTest {

    @Test
    void debugModeStartsOnInTheDevelopmentRunAndOffInABuiltJar() {
        assertTrue(TestUiRules.startsOn(false), "the author must see the panel in runClient without typing anything");
        assertFalse(TestUiRules.startsOn(true), "a player of the released jar must not get the test panel by default");
    }

    @Test
    void inABuiltJarTheTestUiNeverShows() {
        // The debug word is not registered there, so a switch saved "on" in a world from the
        // development run could never be switched off again; it must not count.
        assertFalse(TestUiRules.shows(true, true));
        assertFalse(TestUiRules.shows(false, true));
    }

    @Test
    void inTheDevelopmentRunThePanelNeedsOnlyDebugMode() {
        // A world made with cheats off has no commands: the author must still see the panel there.
        assertTrue(TestUiRules.shows(true, false));
        assertFalse(TestUiRules.shows(false, false), "debug off hides the panel in the development run too");
    }

    @Test
    void theRowsGoOutAtOnceForANewClientAndThenAFewTimesASecond() {
        // A client that has nothing yet gets the rows whatever the tick.
        assertTrue(TestUiRules.sendsNow(1, false));
        assertTrue(TestUiRules.sendsNow(3, false));
        // After that, every SEND_EVERY_TICKS ticks.
        int sent = 0;
        for (long tick = 1; tick <= 20; tick++) {
            if (TestUiRules.sendsNow(tick, true)) {
                sent++;
            }
        }
        assertTrue(sent == 20 / TestUiRules.SEND_EVERY_TICKS, "expected " + (20 / TestUiRules.SEND_EVERY_TICKS) + " packets a second, got " + sent);
    }

    @Test
    void whoComesBackGetsTheSwitchesHeLeftWithAndNoneIsPressedTwice() {
        // Left with three switched; the server's memory is new, so all are as usual and all are pressed again.
        assertEquals(List.of("zone", "gauge", "flash"), TestUiRules.toSwitchAgain(List.of("zone", "gauge", "flash"), List.of()));
        // The endless meters come through a death by themselves: a second press would switch them off.
        assertEquals(List.of("zone"), TestUiRules.toSwitchAgain(List.of("zone", "gauge"), List.of("gauge", "enemy")));
        assertEquals(List.of("zone"), TestUiRules.toSwitchAgain(List.of("zone", "zone"), List.of()));
        assertEquals(List.of(), TestUiRules.toSwitchAgain(List.of(), List.of("zone")));
    }
}
