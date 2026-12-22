package com.sorcery.epicfightsorcery.client.book;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** One of the tab buttons along the top of the book. It shows the tab's picture. */
final class BookTabButton extends AbstractButton {

    static final int WIDTH = 28;
    static final int HEIGHT = 24;

    /** The tab sprites are 16 x 16 pixels. */
    private static final int SPRITE_SIZE = 16;

    private final BookTab tab;
    private final boolean selected;
    private final Runnable action;

    BookTabButton(int x, int y, BookTab tab, boolean selected, Runnable action) {
        super(x, y, WIDTH, HEIGHT, Component.translatable(tab.titleKey()));
        this.tab = tab;
        this.selected = selected;
        this.action = action;
        // The tooltip: the tab's name, and under it one grey line that says what the tab is for.
        this.setTooltip(Tooltip.create(Component.empty()
                .append(this.getMessage())
                .append("\n")
                .append(Component.translatable(tab.hintKey()).withStyle(ChatFormatting.GRAY))));
    }

    @Override
    public void onPress() {
        this.action.run();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = this.getX();
        int y = this.getY();
        int inside = this.selected ? BookColors.PANEL
                : this.isHoveredOrFocused() ? BookColors.BOX_HOVER : BookColors.BOX_LOCKED;

        graphics.fill(x, y, x + WIDTH, y + HEIGHT, BookColors.PANEL_BORDER);
        // The selected tab has no bottom edge, so it reads as part of the page below it.
        graphics.fill(x + 1, y + 1, x + WIDTH - 1, y + HEIGHT - (this.selected ? 0 : 1), inside);
        this.tab.sprite().ifPresentOrElse(
                sprite -> graphics.blitSprite(sprite,
                        x + (WIDTH - SPRITE_SIZE) / 2, y + (HEIGHT - SPRITE_SIZE) / 2, SPRITE_SIZE, SPRITE_SIZE),
                () -> PixelIcon.STEPS.draw(graphics, x + (WIDTH - PixelIcon.STEPS.width()) / 2,
                        y + (HEIGHT - PixelIcon.STEPS.height()) / 2, 1, BookColors.PANEL_BORDER));
        if (this.tab == BookTab.TECHNIQUE) {
            // A small padlock in the corner: the page is closed in this version.
            PixelIcon.PADLOCK.draw(graphics, x + WIDTH - PixelIcon.PADLOCK.width() - 3,
                    y + HEIGHT - PixelIcon.PADLOCK.height() - 2, 1, BookColors.TEXT);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        // Lets the narrator read the tab's name, like any vanilla button.
        this.defaultButtonNarrationText(output);
    }
}
