package com.sorcery.epicfightsorcery.client.book;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** One of the tab buttons along the top of the book. It shows the tab's picture
 * in a small pointed arch. */
final class BookTabButton extends AbstractButton {

    static final int WIDTH = 28;
    static final int HEIGHT = 24;

    /** The tabs' place from the page's corner. They overlap the page by one pixel, so that the open tab joins it. */
    static final int TOP = 1 - HEIGHT;
    private static final int FIRST = 8;
    private static final int GAP = 2;

    /** The tab sprites are 16 x 16 pixels. */
    private static final int SPRITE_SIZE = 16;

    private final BookTab tab;
    private final BookTab open;
    /** The open page: all the tabs' frames are in its colour. */
    private final PageLook page;
    private final Runnable action;

    /** @param sorcerer is the reader one? For him the Trials page is the skill tree */
    BookTabButton(int x, int y, BookTab tab, boolean sorcerer, BookTab open, PageLook page, Runnable action) {
        super(x, y, WIDTH, HEIGHT, Component.translatable(tab.titleKey(sorcerer)));
        this.tab = tab;
        this.open = open;
        this.page = page;
        this.action = action;
        // The tooltip: the tab's name, and under it one grey line that says what the tab is for.
        this.setTooltip(Tooltip.create(Component.empty()
                .append(this.getMessage())
                .append("\n")
                .append(Component.translatable(tab.hintKey(sorcerer)).withStyle(ChatFormatting.GRAY))));
    }

    /** The left edge of a tab, from the page's corner. */
    static int leftOf(BookTab tab) {
        return leftOf(tab.ordinal());
    }

    /** The same for a place that no tab has, behind the last one. */
    static int leftOf(int place) {
        return FIRST + place * (WIDTH + GAP);
    }

    @Override
    public void onPress() {
        this.action.run();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = this.getX();
        int y = this.getY();
        BookPictures.Tab look = this.tab == this.open ? BookPictures.Tab.OPEN
                : this.isHoveredOrFocused() ? BookPictures.Tab.HOVERED : BookPictures.Tab.CLOSED;
        BookPictures.tab(graphics, x, y, this.page, look);
        graphics.blitSprite(this.tab.sprite(),
                x + (WIDTH - SPRITE_SIZE) / 2, y + (HEIGHT - SPRITE_SIZE) / 2, SPRITE_SIZE, SPRITE_SIZE);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        // Lets the narrator read the tab's name, like any vanilla button.
        this.defaultButtonNarrationText(output);
    }
}
