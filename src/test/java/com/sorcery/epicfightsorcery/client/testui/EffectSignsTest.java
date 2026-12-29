package com.sorcery.epicfightsorcery.client.testui;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.fx.EffectSwitches;
import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.client.ui.GridButtons;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Which button of the test menu finds a sign: the tab it stands on decides, so a row that moves to another tab has to be known there. */
class EffectSignsTest {

    @Test
    void theSwitchOfASkillHasItsSignOnTheTabSkills() throws ReflectiveOperationException {
        for (String words : new String[] {"Outburst", "Thorns", "Redirect", "Cursed dash", "Ricochet", "Pierce", "Rubble", "Timed hit", "Break free", "Rebound", "Borrowed time"}) {
            assertHasSign("skills", words);
        }
    }

    /** The button must be on that tab of the menu: a sign for words that no button has is never seen. */
    private static void assertHasSign(String tab, String words) throws ReflectiveOperationException {
        assertTrue(GridButtons.words(TestTools.grid()).get(tab).contains(words), "no button \"" + words + "\" on the tab " + tab);
        assertNotNull(EffectSigns.of(tab, words), words);
    }

    @Test
    void theSecondSetOfSoundsHasItsSigns() throws ReflectiveOperationException {
        for (ClientSwitch sound : List.of(EffectSwitches.SOUND_SET, EffectSwitches.RINGS_SOUND, EffectSwitches.THROW_SOUND, EffectSwitches.ZONE_BEGINS_SOUND,
                EffectSwitches.ZONE_ENDS_SOUND, EffectSwitches.FOCUS_GOES_IN_SOUND, EffectSwitches.FOCUS_LANDS_SOUND)) {
            assertHasSign("effects", sound.shownName());
        }
    }

    @Test
    void theRulesOfTheFightHaveTheirSignsOnTheTabFight() throws ReflectiveOperationException {
        assertHasSign("fight", "Black Flash");
        assertHasSign("fight", "Perfect dodge");
    }

    @Test
    void aSkillHasOneSignOnBothOfItsButtons() {
        assertSame(EffectSigns.of("effects", EffectSwitches.OUTBURST.shownName()), EffectSigns.of("skills", "Outburst"), "its picture and the skill itself");
    }

    @Test
    void aButtonOfTheSameWordsOnAnotherTabKeepsItsWords() {
        assertNull(EffectSigns.of("set", "Black Flash"), "the step of the style, not the switch");
        assertNull(EffectSigns.of("more", "Outburst"));
        assertNull(EffectSigns.of("config", "Outburst"));
    }
}
