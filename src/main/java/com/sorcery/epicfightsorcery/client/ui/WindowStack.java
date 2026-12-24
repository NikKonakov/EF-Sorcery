package com.sorcery.epicfightsorcery.client.ui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The windows of the test UI on the arranging screen, from the lowest to the one on top. A click
 * brings a window to the front, as in Windows, for as long as the screen is open. Of a hidden
 * window only the title bar is there, under all that are shown.
 */
final class WindowStack {

    private final List<UiElement> order = new ArrayList<>();

    /** Takes the windows among these elements, new ones on top. The others keep their order. */
    void update(List<UiElement> elements) {
        this.order.retainAll(elements);
        for (UiElement element : elements) {
            if (element.isWindow() && !this.order.contains(element)) {
                this.order.add(element);
            }
        }
    }

    void raise(UiElement window) {
        if (this.order.remove(window)) {
            this.order.add(window);
        }
    }

    private List<UiElement> fromTheLowest() {
        return this.order.stream().sorted(Comparator.comparing(element -> !HudPositions.isHidden(element.id()))).toList();
    }

    /** Where they are, from the lowest to the one on top. One that has nothing to draw is left out. */
    List<WindowFrame> frames(UiSize screen) {
        return this.fromTheLowest().stream().map(element -> element.window(screen)).filter(Objects::nonNull).toList();
    }

    /** The window the player sees at this point, or null. */
    UiElement at(double pointX, double pointY, UiSize screen) {
        for (UiElement element : this.fromTheLowest().reversed()) {
            WindowFrame frame = element.window(screen);
            if (frame != null && frame.box().contains(pointX, pointY)) {
                return element;
            }
        }
        return null;
    }

    /**
     * Draws them with buttons that can be clicked. It leaves the drawing a step nearer to the
     * player than the last window, so what comes next lies over all of them.
     *
     * @param pointed the window the mouse is on, or null
     * @param hovered the button on it the mouse is on, or null
     */
    void draw(GuiGraphics graphics, UiElement pointed, WindowButton hovered) {
        for (UiElement element : this.fromTheLowest()) {
            element.draw(graphics, true, element == pointed ? hovered : null);
            // Letters with a shadow stand a little in front of their ground, and would be
            // drawn over the window above them.
            graphics.pose().translate(0.0F, 0.0F, 1.0F);
        }
    }
}
