package com.sorcery.epicfightsorcery.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Draws the window around an element made with {@link UiBuilder#window}: the ground, the title
 * bar and the signs on its buttons. {@link WindowFrame} says where they are, {@link UiTheme}
 * how they look.
 */
final class UiWindow {
    private UiWindow() {}

    /**
     * @param live    true while F7 is open: only then the window has its buttons, because in play the
     *                mouse is not free to press them. The title stays.
     * @param hovered the button the mouse is on, or null
     */
    static void draw(GuiGraphics graphics, WindowFrame frame, UiElement element, boolean live, PartButton hovered) {
        Font font = Minecraft.getInstance().font;
        int width = frame.widthInBar();
        // A hidden window is seen only on the F7 screen, as a dim bar.
        boolean hidden = element.isHidden();
        boolean bright = live && !hidden;
        graphics.pose().pushPose();
        // Everything below is drawn from the window's own top left corner, in bar pixels.
        graphics.pose().translate((float) frame.box().x(), (float) frame.box().y(), 0.0F);
        graphics.pose().scale(frame.scale(), frame.scale(), 1.0F);
        // Rounding can make a minimized window a pixel higher than the bar: then the bar fills it.
        UiTheme.pane(graphics, width, frame.heightInBar(), frame.minimized() ? frame.heightInBar() : WindowFrame.BAR, bright);
        graphics.drawString(font, element.name(), WindowFrame.PAD, (WindowFrame.BAR - 8) / 2 + 1,
            bright ? UiTheme.GOLD : hidden ? UiTheme.TEXT_DIM : UiTheme.TEXT, false);
        if (live) {
            UiSize screen = new UiSize(graphics.guiWidth(), graphics.guiHeight());
            for (int i = 0; i < frame.buttons().size(); i++) {
                button(graphics, frame.buttons().get(i), frame.buttonLeft(i), element, screen, hovered);
            }
        }
        graphics.pose().popPose();
    }

    private static void button(GuiGraphics graphics, PartButton button, int left, UiElement element, UiSize screen, PartButton hovered) {
        boolean enabled = element.canPress(button, screen);
        if (enabled && button == hovered) {
            graphics.fill(left, 1, left + WindowFrame.BAR - 1, WindowFrame.BAR - 1,
                button == PartButton.HIDE && !element.isHidden() ? UiTheme.CLOSE_HOVER : UiTheme.BUTTON_HOVER);
        }
        button.icon(element).draw(graphics, left + (WindowFrame.BAR - UiIcon.SIZE) / 2, (WindowFrame.BAR - UiIcon.SIZE) / 2,
            enabled ? UiTheme.TEXT : UiTheme.TEXT_OFF);
    }
}
