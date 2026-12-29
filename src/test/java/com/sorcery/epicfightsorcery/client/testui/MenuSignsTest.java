package com.sorcery.epicfightsorcery.client.testui;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.sorcery.epicfightsorcery.client.fx.EffectSwitches;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import org.junit.jupiter.api.Test;

/** Which button of the test menu finds a sign outside the effects: by its tab and its words, as the menu's grid asks. */
class MenuSignsTest {

    @Test
    void theRowsOverTheTabsHaveTheirSignsUnderNoTab() {
        for (String words : new String[] {"On", "Signs + words", "Words", "Signs"}) {
            assertNotNull(MenuSigns.of("", words), words);
        }
    }

    @Test
    void everyStyleHasASignUnderTheNameAPlayerSees() {
        for (FightingStyle style : FightingStyle.values()) {
            assertNotNull(MenuSigns.of("set", style.shownName()), style.shownName());
        }
    }

    @Test
    void theButtonsThatSwitchARuleHaveASign() {
        String[] onSkills = {"Started goes on", "Off the wall", "Cursed dodges", "Cursed sprint", "Cursed jump", "Soft landing", "Air pushes", "Push stops fall", "Jump at enemy", "Big chunk"};
        for (String words : onSkills) {
            assertNotNull(MenuSigns.of("skills", words), words);
        }
        String[] onFight = {"Tear tiny", "Fight stance", "Series anew", "Second hook", "Focus specials", "Leaps go on", "Late Focus", "By the move", "Knee blows", "Voices", "Dig blocks", "Run hit aims",
            "Ram from afar", "Run endings", "Weapon styles", "Answer stance", "Side dodges", "Energy block", "Still in stances", "Stance entries",
            "Full gauge", "Needs Focus", "Series end", "First flash", "At a shooter", "Zone", "Zone rest", "New moves", "Zone specials", "Zone waits",
            "Flash check", "Zone music", "Attack zone now", "Endless Zone"};
        for (String words : onFight) {
            assertNotNull(MenuSigns.of("fight", words), words);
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
    void theSameWordsOnAnotherTabAreAnotherThing() {
        assertNotSame(MenuSigns.of("fight", "Black Flash"), MenuSigns.of("set", "Black Flash"), "the rule, and the step of the style");
        assertNotSame(MenuSigns.of("", "On"), MenuSigns.of("view", "On"), "test mode, and the camera");
        assertNotNull(MenuSigns.of("config", "Reset all"));
        assertNotNull(MenuSigns.of("more", "Reset all"));
        assertNull(MenuSigns.of("more", "Outburst"));
        assertNull(MenuSigns.of("fight", "A button nobody drew yet"));
    }
}
