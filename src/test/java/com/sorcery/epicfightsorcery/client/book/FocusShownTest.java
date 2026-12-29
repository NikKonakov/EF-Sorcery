package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The energy key on the Moves page: what is shown while it is held, and how the names turn. */
class FocusShownTest {
    private static void ticks(FocusShown focus, int ticks) {
        for (int i = 0; i < ticks; i++) {
            focus.tick();
        }
    }

    @Test
    void itIsShownWhileTheKeyIsHeld() {
        FocusShown focus = new FocusShown();
        focus.press(false);
        assertTrue(focus.isShown(true), "with little motion at once");
        assertFalse(focus.isShown(false), "else the old name breaks up first");
        ticks(focus, BurningWord.CHANGE);
        assertTrue(focus.isShown(false));
        focus.letGo(false);
        assertFalse(focus.isShown(true));
        ticks(focus, BurningWord.CHANGE);
        assertFalse(focus.isShown(false));
        assertEquals(0, focus.change());
    }

    /** The keyboard repeats a held key, and with a switch that must not count as a new press. */
    @Test
    void asASwitchOnlyANewPressTurnsItOff() {
        FocusShown focus = new FocusShown();
        focus.press(true);
        focus.press(true);
        focus.letGo(true);
        assertTrue(focus.isShown(true));
        focus.press(true);
        assertFalse(focus.isShown(true));
    }

    /** A key let go half way turns the change round where it is, and the fire goes round and round. */
    @Test
    void theWayBackIsTheSameWay() {
        FocusShown focus = new FocusShown();
        focus.press(false);
        ticks(focus, 5);
        focus.letGo(false);
        focus.tick();
        assertEquals(4, focus.change());
        focus.press(false);
        ticks(focus, BurningWord.CHANGE + BurningWord.ROUND);
        assertEquals(BurningWord.CHANGE, focus.change());
        assertTrue(focus.burns() >= 0 && focus.burns() < BurningWord.ROUND);
        focus.stop();
        assertEquals(0, focus.change());
    }

    /** Held, then another page and back: the key is still down, so the page shows it. A switch stays off until it is pressed again. */
    @Test
    void aKeyThatIsStillHeldCountsWhenThePageIsBack() {
        for (boolean isASwitch : new boolean[] {false, true}) {
            FocusShown shown = new FocusShown();
            shown.press(isASwitch);
            shown.stop();
            shown.isBack(isASwitch);
            assertEquals(!isASwitch, shown.isShown(true));
        }
    }
}
