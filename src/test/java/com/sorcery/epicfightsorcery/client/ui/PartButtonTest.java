package com.sorcery.epicfightsorcery.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** What the buttons of a part change, in memory only: {@code UiElement.press} would also write the file. */
class PartButtonTest {

    private static final String ID = "window_test";
    private static final UiSize SCREEN = new UiSize(640, 360);
    private static final UiElement WINDOW = UiBuilder.element(ID).name("a").size(200, 100)
        .place(UiPlace.topLeft(0, 0)).window().hasShortView().draw((graphics, size) -> { }).build();
    private static final UiElement PLAIN = UiBuilder.element(ID).name("a").size(100, 20)
        .place(UiPlace.topLeft(50, 50)).draw((graphics, size) -> { }).build();

    @AfterEach
    void forget() {
        HudPositions.reset();
    }

    @Test
    void minimizingKeepsTheViewForLater() {
        PartButton.VIEW.change(WINDOW, SCREEN);
        PartButton.MINIMIZE.change(WINDOW, SCREEN);
        assertTrue(HudPositions.isMinimized(ID));
        assertFalse(PartButton.VIEW.enabled(WINDOW, SCREEN), "the view cannot be seen now, so it cannot be changed");
        assertEquals(UiIcon.RESTORE, PartButton.MINIMIZE.icon(WINDOW));

        PartButton.MINIMIZE.change(WINDOW, SCREEN);
        assertFalse(HudPositions.isMinimized(ID));
        assertTrue(HudPositions.isShort(ID), "it opens again as it was");
        assertTrue(PartButton.VIEW.enabled(WINDOW, SCREEN));
        assertEquals(UiIcon.UNFOLD, PartButton.VIEW.icon(WINDOW));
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
    void theArrowsOfAWindowStayUnderTheMouseWhileItsViewsAreNotEquallyWide() {
        UiSize screen = new UiSize(640, 360);
        UiSize words = new UiSize(224, 150);
        UiSize both = new UiSize(248, 150);
        UiSize signs = new UiSize(181, 140);
        // From the usual place at the left edge: the wider view has no room to the left, so the corner moves once, then holds.
        HudPositions.holdTopRight(ID, new HudBox(0, 0, words.width(), words.height()), new HudBox(0, 0, both.width(), both.height()), screen);
        assertTrue(HudPositions.isMoved(ID));
        int right = at(screen, both).x() + both.width();
        UiSize now = both;
        for (UiSize next : List.of(signs, words, both, signs, words)) {
            HudPositions.holdTopRight(ID, at(screen, now), at(screen, next), screen);
            assertEquals(right, at(screen, next).x() + next.width(), "the right corner");
            assertEquals(0, at(screen, next).y(), "the top");
            now = next;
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
        PartButton.MINIMIZE.change(WINDOW, SCREEN);
        PartButton.HIDE.change(WINDOW, SCREEN);
        assertTrue(HudPositions.isHidden(ID));
        assertEquals(UiIcon.SHOWN, PartButton.HIDE.icon(WINDOW), "its ghost on F7 offers the way back");
        PartButton.HIDE.change(WINDOW, SCREEN);
        assertFalse(HudPositions.isHidden(ID));
        assertEquals(UiIcon.CLOSE, PartButton.HIDE.icon(WINDOW));
        assertTrue(HudPositions.isMinimized(ID));
        assertTrue(HudPositions.isChanged(ID));

        HudPositions.reset(ID);
        assertFalse(HudPositions.isMinimized(ID));
        assertFalse(HudPositions.isChanged(ID));
    }

    @Test
    void aWindowIsClosedWithItsLastButtonAndAPlainPartHasNoButtonsOfAWindow() {
        assertEquals(List.of(PartButton.SMALLER, PartButton.LARGER, PartButton.RESET, PartButton.VIEW, PartButton.MINIMIZE,
            PartButton.HIDE), WINDOW.buttons());
        assertEquals(List.of(PartButton.SMALLER, PartButton.LARGER, PartButton.HIDE, PartButton.RESET), PLAIN.buttons());
    }

    @Test
    void ofAHiddenPartOnlyTheEyeWorks() {
        HudPositions.setSize(ID, 0.8F);
        for (PartButton button : PLAIN.buttons()) {
            assertTrue(PLAIN.canPress(button, SCREEN), button.name());
        }
        HudPositions.setHidden(ID, true);
        for (PartButton button : PLAIN.buttons()) {
            assertEquals(button == PartButton.HIDE, PLAIN.canPress(button, SCREEN), button.name());
        }
    }

    @Test
    void sizeAndResetChangeThePartAndAreOffWhenTheyWouldChangeNothing() {
        assertFalse(PLAIN.canPress(PartButton.RESET, SCREEN), "it is as it usually is");
        PartButton.LARGER.change(PLAIN, SCREEN);
        assertEquals(1.1F, PLAIN.size(SCREEN), 0.001F);
        PartButton.SMALLER.change(PLAIN, SCREEN);
        PartButton.SMALLER.change(PLAIN, SCREEN);
        assertEquals(0.9F, PLAIN.size(SCREEN), 0.001F);
        assertTrue(PLAIN.canPress(PartButton.RESET, SCREEN));
        PartButton.RESET.change(PLAIN, SCREEN);
        assertEquals(1.0F, PLAIN.size(SCREEN), 0.001F);
        assertFalse(PLAIN.canPress(PartButton.RESET, SCREEN));
    }

    @Test
    void thePartThatCoversTheScreenIsSwitchedOnTheOneItNames() {
        UiElement edge = UiBuilder.element("button_test_edge").name("a").wholeScreen("button_test_icon").draw((graphics, size) -> { }).register();
        UiElement icon = UiBuilder.element("button_test_icon").name("a").size(20, 20).place(UiPlace.topLeft(0, 0))
            .draw((graphics, size) -> { }).build();
        assertEquals(PartButton.COMPANION, icon.buttons().getLast());
        PartButton.COMPANION.change(icon, SCREEN);
        assertTrue(edge.isHidden());
        assertFalse(icon.isHidden());
        HudPositions.setHidden("button_test_icon", true);
        assertTrue(icon.canPress(PartButton.COMPANION, SCREEN), "the edge can come back while the icon is hidden");
        PartButton.COMPANION.change(icon, SCREEN);
        assertFalse(edge.isHidden());
    }
}
