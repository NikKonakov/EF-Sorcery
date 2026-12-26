package com.sorcery.epicfightsorcery.client.ui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The windows of the test UI on the F7 screen, from the lowest to the one on top. A click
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
     * The part a press at this point takes hold of, or null. A window lies over everything that is none, so what the player sees
     * there is the window: a bar under it is reached when the window is dragged away. Beside the windows it is what is shown
     * before what is hidden, and the smallest, so a small part that lies on a large one can always be reached; also a hidden one,
     * when it lies wholly on one that is shown.
     */
    UiElement partAt(double pointX, double pointY, List<UiElement> parts, UiSize screen) {
        return partAt(this.at(pointX, pointY, screen), pointX, pointY, parts, screen);
    }

    /** The same without a game window, for the tests. @param window the one the player sees at this point, or null */
    static UiElement partAt(UiElement window, double pointX, double pointY, List<UiElement> parts, UiSize screen) {
        if (window != null) {
            return window;
        }
        UiElement best = null;
        HudBox bestBox = null;
        for (UiElement part : parts) {
            HudBox box = part.isWindow() ? null : part.box(screen);
            if (box != null && box.contains(pointX, pointY) && (best == null || goesFirst(part, box, best, bestBox))) {
                best = part;
                bestBox = box;
            }
        }
        return best;
    }

    private static boolean goesFirst(UiElement part, HudBox box, UiElement other, HudBox otherBox) {
        if (part.isHidden() == other.isHidden()) {
            return box.width() * box.height() < otherBox.width() * otherBox.height();
        }
        return part.isHidden() ? isUnder(box, otherBox) : !isUnder(otherBox, box);
    }

    /** A hidden part nobody could point at, because all of its place is under one that is shown. */
    private static boolean isUnder(HudBox hidden, HudBox shown) {
        return !shown.equals(hidden) && shown.equals(shown.around(hidden));
    }

    /**
     * Draws them with buttons that can be clicked. It leaves the drawing a step nearer to the
     * player than the last window, so what comes next lies over all of them.
     *
     * @param pointed the window the mouse is on, or null
     * @param hovered the button on it the mouse is on, or null
     */
    void draw(GuiGraphics graphics, UiElement pointed, PartButton hovered) {
        for (UiElement element : this.fromTheLowest()) {
            element.draw(graphics, true, element == pointed ? hovered : null);
            // Letters with a shadow stand a little in front of their ground, and would be
            // drawn over the window above them.
            graphics.pose().translate(0.0F, 0.0F, 1.0F);
        }
    }
}
