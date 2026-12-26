package com.sorcery.epicfightsorcery.client.ui;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Which part of the interface the mouse takes hold of on the F7 screen, where windows, bars and other parts lie on each other. */
class WindowStackTest {

    private static final UiSize SCREEN = new UiSize(640, 360);

    @AfterEach
    void forget() {
        HudPositions.reset();
    }

    private static UiBuilder at(String id, int x, int y, int width, int height) {
        return UiBuilder.element(id).name("a").size(width, height).place(UiPlace.topLeft(x, y)).draw((graphics, size) -> { });
    }

    private final UiElement window = at("window", 100, 100, 200, 150).window().build();
    private final UiElement bar = at("bar", 150, 180, 40, 10).build();
    private final UiElement large = at("large", 80, 170, 120, 40).build();
    private final List<UiElement> parts = List.of(this.bar, this.window, this.large);

    /** How large a window is depends on the letters of its title, so which one lies at a point is told, not asked. */
    private UiElement partAt(UiElement seen, int x, int y) {
        return WindowStack.partAt(seen, x, y, this.parts, SCREEN);
    }

    @Test
    void aBarUnderAWindowTakesNoClickOfTheWindow() {
        assertSame(this.window, this.partAt(this.window, 160, 185), "the small bar lies wholly under the window");
        assertSame(this.large, this.partAt(null, 85, 185), "beside the window the part sticks out");
        assertNull(this.partAt(null, 20, 20));
    }

    @Test
    void withNoWindowThereTheSmallestPartIsReached() {
        assertSame(this.bar, this.partAt(null, 160, 185));
        assertSame(this.large, this.partAt(null, 145, 185));
        HudPositions.setHidden("bar", true);
        assertSame(this.bar, this.partAt(null, 160, 185), "a hidden one that lies wholly on a shown one");
        HudPositions.setHidden("large", true);
        assertSame(this.bar, this.partAt(null, 160, 185), "of two hidden ones the smaller");
        HudPositions.setHidden("bar", false);
        assertSame(this.bar, this.partAt(null, 160, 185), "a shown one before a hidden one that is larger");
    }
}
