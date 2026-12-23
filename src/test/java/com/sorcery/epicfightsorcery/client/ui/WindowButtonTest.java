package com.sorcery.epicfightsorcery.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** What the buttons of a window change, in memory only: {@code press} would also write the file. */
class WindowButtonTest {

    private static final String ID = "window_test";

    @AfterEach
    void forget() {
        HudPositions.reset();
    }

    @Test
    void minimizingKeepsTheViewForLater() {
        WindowButton.VIEW.change(ID);
        WindowButton.MINIMIZE.change(ID);
        assertTrue(HudPositions.isMinimized(ID));
        assertFalse(WindowButton.VIEW.enabled(ID), "the view cannot be seen now, so it cannot be changed");
        assertEquals(UiIcon.RESTORE, WindowButton.MINIMIZE.icon(ID));

        WindowButton.MINIMIZE.change(ID);
        assertFalse(HudPositions.isMinimized(ID));
        assertTrue(HudPositions.isShort(ID), "it opens again as it was");
        assertTrue(WindowButton.VIEW.enabled(ID));
        assertEquals(UiIcon.UNFOLD, WindowButton.VIEW.icon(ID));
    }

    @Test
    void aHiddenWindowComesBackAsItWasAndAResetForgetsEverything() {
        WindowButton.MINIMIZE.change(ID);
        WindowButton.HIDE.change(ID);
        assertTrue(HudPositions.isHidden(ID));
        HudPositions.setHidden(ID, false);
        assertTrue(HudPositions.isMinimized(ID));
        assertTrue(HudPositions.isChanged(ID));

        HudPositions.reset(ID);
        assertFalse(HudPositions.isMinimized(ID));
        assertFalse(HudPositions.isChanged(ID));
    }
}
