package com.sorcery.epicfightsorcery.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Draws the window around an element made with {@link UiBuilder#window}: the ground, the title
 * bar and the signs on its buttons. {@link WindowFrame} says where they are, {@link UiTheme}
 * how they look.
 */
final class UiWindow {
    private UiWindow() {}

    /**
     * @param live    true while the mouse is free ({@link ArrangeScreen}): the buttons can be
     *                clicked and are lit. In play they are dim, and the bar says which key frees the mouse.
     * @param hovered the button the mouse is on, or null
     */
    static void draw(GuiGraphics graphics, WindowFrame frame, String id, Component title, boolean live, WindowButton hovered) {
        Font font = Minecraft.getInstance().font;
        int width = frame.widthInBar();
        // A hidden window is seen only on the arranging screen, as a dim bar.
        boolean hidden = HudPositions.isHidden(id);
        boolean bright = live && !hidden;
        Component whole = hidden ? Component.translatable("ui.epicfight_sorcery.arrange.name_hidden", title) : title;
        if (font.width(whole) + 2 * WindowFrame.PAD <= frame.buttonLeft(0)) {
            title = whole;
        }
        graphics.pose().pushPose();
        // Everything below is drawn from the window's own top left corner, in bar pixels.
        graphics.pose().translate((float) frame.box().x(), (float) frame.box().y(), 0.0F);
        graphics.pose().scale(frame.scale(), frame.scale(), 1.0F);
        // Rounding can make a minimized window a pixel higher than the bar: then the bar fills it.
        UiTheme.pane(graphics, width, frame.heightInBar(), frame.minimized() ? frame.heightInBar() : WindowFrame.BAR, bright);
        int textTop = (WindowFrame.BAR - 8) / 2 + 1;
        graphics.drawString(font, title, WindowFrame.PAD, textTop, bright ? UiTheme.GOLD : hidden ? UiTheme.TEXT_DIM : UiTheme.TEXT, false);
        for (int i = 0; i < frame.buttons().size(); i++) {
            WindowButton button = frame.buttons().get(i);
            int left = frame.buttonLeft(i);
            boolean lit = button == hovered && button.enabled(id);
            if (lit) {
                graphics.fill(left, 1, left + WindowFrame.BAR - 1, WindowFrame.BAR - 1,
                    button == WindowButton.HIDE && !hidden ? UiTheme.CLOSE_HOVER : UiTheme.BUTTON_HOVER);
            }
            int color = !button.enabled(id) ? UiTheme.TEXT_OFF : live ? UiTheme.TEXT : UiTheme.TEXT_DIM;
            button.icon(id).draw(graphics, left + (WindowFrame.BAR - UiIcon.SIZE) / 2, (WindowFrame.BAR - UiIcon.SIZE) / 2, color);
        }
        if (!live) {
            Component hint = Component.translatable("ui.epicfight_sorcery.window.key", UiKeys.ARRANGE.getTranslatedKeyMessage());
            int left = frame.buttonLeft(0) - WindowFrame.PAD - font.width(hint);
            // Only where it does not come near the title.
            if (left >= 3 * WindowFrame.PAD + font.width(title)) {
                graphics.drawString(font, hint, left, textTop, UiTheme.TEXT_DIM, false);
            }
        }
        graphics.pose().popPose();
    }
}
