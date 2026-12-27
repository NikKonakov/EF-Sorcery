package com.sorcery.epicfightsorcery.client.testui;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.sorcery.epicfightsorcery.client.fx.EffectSwitches;
import org.junit.jupiter.api.Test;

/** Which button of the test menu finds a sign: the tab it stands on decides, so a row that moves to another tab has to be known there. */
class EffectSignsTest {

    @Test
    void theSwitchOfASkillHasItsSignOnTheTabSkills() {
        for (String words : new String[] {"Outburst", "Thorns", "Redirect", "Cursed dash", "Ricochet", "Pierce", "Rubble", "Timed hit", "Break free", "Rebound", "Borrowed time"}) {
            assertNotNull(EffectSigns.of("skills", words), words);
        }
    }

    @Test
    void theRulesOfTheFightHaveTheirSignsOnTheTabFight() {
        assertNotNull(EffectSigns.of("fight", "Black Flash"));
        assertNotNull(EffectSigns.of("fight", "Perfect dodge"));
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
