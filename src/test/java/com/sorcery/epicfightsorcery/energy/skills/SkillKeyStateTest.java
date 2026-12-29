package com.sorcery.epicfightsorcery.energy.skills;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SkillKeyStateTest {
    private static final boolean HOLD = false;
    private static final boolean SWITCH = true;

    @Test
    void upUntilItIsPressedAndOnOnlyWhileItIsHeld() {
        SkillKeyState key = new SkillKeyState();
        assertFalse(key.isOn(HOLD), "nobody has touched it");
        assertTrue(key.down(HOLD));
        assertTrue(key.isOn(HOLD) && key.isHeld());
        key.up();
        assertFalse(key.isOn(HOLD), "no press waits: a move after the key came up is plain");
        assertFalse(key.isHeld());
    }

    @Test
    void withTheSwitchAPressTurnsItOnAndTheNextPressOff() {
        SkillKeyState key = new SkillKeyState();
        assertTrue(key.down(SWITCH));
        key.up();
        assertTrue(key.isOn(SWITCH), "the switch stays on with the key up");
        assertFalse(key.down(SWITCH), "the second press turns it off");
        assertFalse(key.isOn(SWITCH), "off, though the finger is still on the key");
        key.up();
        assertTrue(key.down(SWITCH));
        assertTrue(key.isOn(SWITCH));
    }

    @Test
    void aSwitchThatWasOnMeansNothingOnceTheSettingIsOff() {
        SkillKeyState key = new SkillKeyState();
        key.down(SWITCH);
        key.up();
        assertFalse(key.isOn(HOLD), "the setting was changed: only a held key counts");
        assertTrue(key.down(HOLD));
        key.up();
        assertFalse(key.isOn(SWITCH), "a press without the setting leaves no switch on");
    }
}
