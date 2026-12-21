package com.sorcery.epicfightsorcery.testui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The yes-or-no rules of the test UI, without a running game. */
class TestUiRulesTest {

    @Test
    void debugModeStartsOnInTheDevelopmentRunAndOffInABuiltJar() {
        assertTrue(TestUiRules.startsOn(false), "the author must see the panel in runClient without typing anything");
        assertFalse(TestUiRules.startsOn(true), "a player of the released jar must not get the test panel by default");
    }

    @Test
    void inABuiltJarThePanelNeedsDebugModeAndTheRightToUseDebugCommands() {
        assertTrue(TestUiRules.shows(true, true, true));
        // The panel shows hidden meters, so an ordinary player on a server never gets it.
        assertFalse(TestUiRules.shows(true, false, true));
        assertFalse(TestUiRules.shows(false, true, true));
        assertFalse(TestUiRules.shows(false, false, true));
    }

    @Test
    void inTheDevelopmentRunThePanelNeedsOnlyDebugMode() {
        // A world made with cheats off has no commands: the author must still see the panel there.
        assertTrue(TestUiRules.shows(true, false, false));
        assertTrue(TestUiRules.shows(true, true, false));
        assertFalse(TestUiRules.shows(false, true, false), "debug off hides the panel in the development run too");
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
}
