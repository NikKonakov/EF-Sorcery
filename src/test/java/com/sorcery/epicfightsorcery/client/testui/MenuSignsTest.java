package com.sorcery.epicfightsorcery.client.testui;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.fx.EffectSwitches;
import com.sorcery.epicfightsorcery.client.ui.GridButtons;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import org.junit.jupiter.api.Test;

/** Which button of the test menu finds a sign outside the effects: by its tab and its words, as the menu's grid asks. */
class MenuSignsTest {

    @Test
    void theRowsOverTheTabsHaveTheirSignsUnderNoTab() throws ReflectiveOperationException {
        for (String words : new String[] {"On", "Signs + words", "Words", "Signs"}) {
            assertHasSign("", words);
        }
    }

    /** The button must be on that tab of the menu: a sign for words that no button has is never seen. */
    private static void assertHasSign(String tab, String words) throws ReflectiveOperationException {
        assertTrue(GridButtons.words(TestTools.grid()).get(tab).contains(words), "no button \"" + words + "\" on the tab \"" + tab + "\"");
        assertNotNull(MenuSigns.of(tab, words), words);
    }

    @Test
    void everyStyleHasASignUnderTheNameAPlayerSees() throws ReflectiveOperationException {
        for (FightingStyle style : FightingStyle.values()) {
            assertHasSign("set", style.shownName());
        }
    }

    @Test
    void theButtonsThatSwitchARuleHaveASign() throws ReflectiveOperationException {
        String[] onSkills = {"Started goes on", "Off the wall", "Cursed dodges", "Cursed sprint", "Cursed jump", "Soft landing", "Air pushes", "Push stops fall", "Jump at enemy", "Big chunk"};
        for (String words : onSkills) {
            assertHasSign("skills", words);
        }
        String[] onFight = {"Tear tiny", "Fight stance", "Series anew", "Second hook", "Focus specials", "Leaps go on", "Late Focus", "By the move", "Knee blows", "Voices", "Dig blocks", "Run hit aims",
            "Ram from afar", "Run endings", "Weapon styles", "Answer stance", "Side dodges", "Energy block", "Still in stances", "Stance entries",
            "Full gauge", "Needs Focus", "Series end", "First flash", "At a shooter", "Zone", "Zone rest", "New moves", "Zone specials", "Zone waits",
            "Flash check", "Zone music", "Attack zone now", "Endless Zone"};
        for (String words : onFight) {
            assertHasSign("fight", words);
        }
    }

    @Test
    void theSignOfAnEffectOrASkillIsTheOneOfTheEffectsEverywhere() {
        assertSame(EffectSigns.of("effects", EffectSwitches.OUTBURST.shownName()), MenuSigns.of("skills", "Outburst"));
        assertSame(EffectSigns.of("fight", "Black Flash"), MenuSigns.of("fight", "Black Flash"));
        assertNotNull(MenuSigns.of("effects", EffectSwitches.BRIGHT_LINE.shownName()));
        assertNotNull(MenuSigns.of("effects", EffectSwitches.SPECIAL_FRAMES.shownName()));
    }

    @Test
    void theSameWordsOnAnotherTabAreAnotherThing() throws ReflectiveOperationException {
        assertNotSame(MenuSigns.of("fight", "Black Flash"), MenuSigns.of("set", "Black Flash"), "the rule, and the step of the style");
        assertNotSame(MenuSigns.of("", "On"), MenuSigns.of("view", "On"), "test mode, and the camera");
        assertHasSign("config", "Reset all");
        assertHasSign("more", "Reset all");
        assertNull(MenuSigns.of("more", "Outburst"));
        assertNull(MenuSigns.of("fight", "A button nobody drew yet"));
    }
}
