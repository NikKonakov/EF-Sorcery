package com.sorcery.epicfightsorcery.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The title bar of a window: its buttons can be hit at every "GUI Scale", however small the content is drawn. */
class WindowFrameTest {

    private static final int TITLE = 50;
    /** Those of a window that can be shortened: no window has more. */
    private static final List<PartButton> BUTTONS = List.of(PartButton.SMALLER, PartButton.LARGER, PartButton.RESET,
        PartButton.VIEW, PartButton.MINIMIZE, PartButton.HIDE);

    private static WindowFrame frame(int guiScale, UiSize content, boolean minimized) {
        float scale = WindowFrame.scaleFor(guiScale);
        UiSize outer = WindowFrame.outer(content, scale, TITLE, BUTTONS.size(), minimized);
        return new WindowFrame(new HudBox(100, 30, outer.width(), outer.height()), scale, minimized, BUTTONS);
    }

    /** The middle of a button, as a point on the screen. */
    private static double middle(WindowFrame frame, int index) {
        return frame.box().x() + (frame.buttonLeft(index) + WindowFrame.BAR / 2.0) * frame.scale();
    }

    @Test
    void aButtonIsLargeEnoughAndItsLettersAreEvenAtEveryScale() {
        for (int guiScale = 1; guiScale <= 12; guiScale++) {
            float screenPixels = WindowFrame.scaleFor(guiScale) * guiScale;
            assertEquals(Math.round(screenPixels), screenPixels, 0.001F, "whole screen pixels at " + guiScale);
            assertTrue(WindowFrame.BAR * screenPixels >= 28, "a button is " + WindowFrame.BAR * screenPixels + " high at " + guiScale);
        }
        // Never a division by nothing.
        assertEquals(2.0F, WindowFrame.scaleFor(0), 0.001F);
    }

    @Test
    void everyButtonIsWhereItIsDrawnAndTheTitleIsFree() {
        for (int guiScale = 1; guiScale <= 8; guiScale++) {
            for (UiSize content : new UiSize[] {new UiSize(163, 40), new UiSize(10, 40), new UiSize(101, 7)}) {
                WindowFrame frame = frame(guiScale, content, false);
                double y = frame.box().y() + frame.bar().height() / 2.0;
                for (int i = 0; i < frame.buttons().size(); i++) {
                    assertEquals(frame.buttons().get(i), frame.buttonAt(middle(frame, i), y), "at scale " + guiScale);
                }
                // The very last pixel of the bar is the button that hides, as in Windows.
                assertEquals(PartButton.HIDE, frame.buttonAt(frame.box().x() + frame.box().width() - 0.01, y));
                double titleEnd = frame.box().x() + (WindowFrame.PAD + TITLE) * frame.scale();
                assertNull(frame.buttonAt(frame.box().x() + 0.5, y));
                assertNull(frame.buttonAt(titleEnd, y), "no button lies on the title at scale " + guiScale);
                // Under the bar is the content.
                assertNull(frame.buttonAt(middle(frame, 0), frame.box().y() + frame.bar().height() + 0.5));
            }
        }
    }

    @Test
    void aMinimizedWindowIsItsBarAndKeepsItsWidth() {
        WindowFrame open = frame(4, new UiSize(163, 40), false);
        WindowFrame minimized = frame(4, new UiSize(163, 40), true);
        assertEquals(7, open.bar().height());
        assertEquals(47, open.box().height());
        assertEquals(open.bar(), minimized.box());
        assertEquals(open.buttonLeft(1), minimized.buttonLeft(1), "the button to open it again is where the one to minimize was");
    }

    @Test
    void theButtonThatBringsAHiddenWindowBackIsWhereTheOneToHideItWas() {
        for (boolean minimized : new boolean[] {false, true}) {
            WindowFrame window = frame(4, new UiSize(163, 40), minimized);
            WindowFrame hidden = new WindowFrame(window.bar(), window.scale(), true, List.of(PartButton.HIDE));
            assertEquals(PartButton.HIDE, hidden.buttonAt(middle(window, window.buttons().size() - 1), hidden.box().y() + 1.0));
            assertNull(hidden.buttonAt(middle(window, 0), hidden.box().y() + 1.0), "the other buttons are gone");
        }
    }

    @Test
    void aNarrowContentGetsAWindowWithRoomForItsTitle() {
        // 50 for the title, 4 on each side of it and three buttons of 14, at half size.
        assertEquals(new UiSize(50, 27), WindowFrame.outer(new UiSize(10, 20), 0.5F, TITLE, 3, false));
    }
}
