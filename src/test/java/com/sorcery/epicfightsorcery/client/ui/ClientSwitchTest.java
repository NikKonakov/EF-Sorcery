package com.sorcery.epicfightsorcery.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** What a tester switched off counts only while test mode is on: without it everybody sees the mod as a player does. */
class ClientSwitchTest {

    private static final ClientSwitch SIGN = ClientSwitch.of("switch_test_sign", "Sign", "A sign");
    private static final ClientSwitch REACH = ClientSwitch.offUntilAsked("switch_test_reach", "Reach", "The reach");

    /** Test mode as the test UI tells it: a press starts it. */
    private static final class Mode implements ClientSwitch.TestMode {

        private boolean on;

        @Override
        public boolean counts() {
            return this.on;
        }

        @Override
        public String problem() {
            return null;
        }

        @Override
        public void start() {
            this.on = true;
        }
    }

    @AfterEach
    void forget() {
        ClientSwitch.testModeIs(null);
        HudPositions.reset();
    }

    @Test
    void withoutTestModeEverySwitchIsAsAPlayerHasIt() {
        assertTrue(SIGN.isOn());
        assertFalse(REACH.isOn());

        Mode mode = new Mode();
        ClientSwitch.testModeIs(mode);
        SIGN.flip();
        REACH.flip();
        assertTrue(mode.on, "a press starts test mode");
        assertFalse(SIGN.isOn());
        assertTrue(REACH.isOn());

        mode.on = false;
        assertTrue(SIGN.isOn());
        assertFalse(REACH.isOn());
        mode.on = true;
        assertFalse(SIGN.isOn(), "the choice is kept for the next time");
        assertTrue(REACH.isOn());
    }

    @Test
    void aPressTurnsWhatIsSeenAndNotWhatIsSaved() {
        Mode mode = new Mode();
        mode.on = true;
        ClientSwitch.testModeIs(mode);
        SIGN.flip();
        mode.on = false;
        assertTrue(SIGN.isOn());

        SIGN.flip();
        assertFalse(SIGN.isOn(), "it was seen, so the press takes it away, although it was saved as taken away");
        SIGN.flip();
        assertTrue(SIGN.isOn());
    }

    @Test
    void aSwitchIsFoundByTheWordThatIsTyped() {
        assertEquals(SIGN, ClientSwitch.named("switch_test_sign"));
        assertTrue(ClientSwitch.words().contains("switch_test_reach"));
    }
}
