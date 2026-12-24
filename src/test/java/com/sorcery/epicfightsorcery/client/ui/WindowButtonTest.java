package com.sorcery.epicfightsorcery.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** What the buttons of a window change, in memory only: {@code UiElement.press} would also write the file. */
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
    void theTitleBarOfAMovedWindowStaysWhereItIsWhenTheWindowIsMinimizedAndOpened() {
        UiSize screen = new UiSize(640, 360);
        UiSize open = new UiSize(200, 218);
        UiSize bar = new UiSize(200, 10);
        // Every height, also the ones where the window's middle is in the lower half.
        for (int top = 0; top <= 360 - open.height(); top += 7) {
            HudPositions.moveTo(ID, 30, top, 640, 360, open.width(), open.height());
            HudBox start = at(screen, open);
            HudPositions.keepTopRight(ID, start, at(screen, bar), screen);
            assertEquals(top, at(screen, bar).y(), "minimized");
            HudPositions.keepTopRight(ID, at(screen, bar), at(screen, open), screen);
            assertEquals(start, at(screen, open), "opened again");
        }
        // A bar left at the very bottom opens as far down as the whole window fits.
        HudPositions.moveTo(ID, 30, 350, 640, 360, bar.width(), bar.height());
        HudPositions.keepTopRight(ID, at(screen, bar), at(screen, open), screen);
        assertEquals(360 - open.height(), at(screen, open).y());
    }

    @Test
    void theButtonsStayUnderTheMouseWhenTheShortViewIsNarrower() {
        UiSize screen = new UiSize(427, 240);
        UiSize full = new UiSize(139, 160);
        UiSize narrow = new UiSize(132, 40);
        for (int left = 0; left <= 427 - full.width(); left += 9) {
            HudPositions.moveTo(ID, left, 20, 427, 240, full.width(), full.height());
            HudPositions.keepTopRight(ID, at(screen, full), at(screen, narrow), screen);
            assertEquals(left + full.width(), at(screen, narrow).x() + narrow.width(), "short");
            HudPositions.keepTopRight(ID, at(screen, narrow), at(screen, full), screen);
            assertEquals(new HudBox(left, 20, full.width(), full.height()), at(screen, full), "everything again");
        }
    }

    @Test
    void aWindowAtItsUsualPlaceDoesNotCountAsMoved() {
        HudPositions.keepTopRight(ID, new HudBox(0, 300, 50, 50), new HudBox(0, 340, 50, 10), new UiSize(640, 360));
        assertFalse(HudPositions.isMoved(ID));
    }

    private static HudBox at(UiSize screen, UiSize size) {
        return new HudBox(HudPositions.x(ID, 0, screen.width(), size.width()), HudPositions.y(ID, 0, screen.height(), size.height()),
            size.width(), size.height());
    }

    @Test
    void aHiddenWindowComesBackAsItWasAndAResetForgetsEverything() {
        WindowButton.MINIMIZE.change(ID);
        WindowButton.HIDE.change(ID);
        assertTrue(HudPositions.isHidden(ID));
        assertEquals("show", WindowButton.HIDE.words(ID), "the bar on the arranging screen offers the way back");
        WindowButton.HIDE.change(ID);
        assertFalse(HudPositions.isHidden(ID));
        assertEquals("hide", WindowButton.HIDE.words(ID));
        assertTrue(HudPositions.isMinimized(ID));
        assertTrue(HudPositions.isChanged(ID));

        HudPositions.reset(ID);
        assertFalse(HudPositions.isMinimized(ID));
        assertFalse(HudPositions.isChanged(ID));
    }
}
