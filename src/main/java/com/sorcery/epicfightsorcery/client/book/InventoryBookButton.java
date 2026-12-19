package com.sorcery.epicfightsorcery.client.book;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * A small tab on top of the survival inventory that opens the book: the
 * second of the three ways in (design doc section 11).
 * <p>
 * The creative inventory is a different screen and gets no tab; the key
 * works everywhere.
 */
public final class InventoryBookButton extends AbstractButton {

    private static final int WIDTH = 22;
    private static final int HEIGHT = 20;
    /** Distance from the inventory's right edge. */
    private static final int RIGHT_INSET = 6;

    private final InventoryScreen inventory;

    /** NeoForge fires this after a screen has added its own buttons; we add ours to the inventory. */
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof InventoryScreen inventory) {
            event.addListener(new InventoryBookButton(inventory));
        }
    }

    private InventoryBookButton(InventoryScreen inventory) {
        super(0, 0, WIDTH, HEIGHT, Component.translatable("book.epicfight_sorcery.title"));
        this.inventory = inventory;
        this.setTooltip(Tooltip.create(Component.translatable("book.epicfight_sorcery.open_tooltip",
                BookKeys.OPEN_BOOK.getTranslatedKeyMessage())));
        this.followInventory();
    }

    /**
     * Opening the recipe book slides the inventory sideways without rebuilding
     * its buttons, so the tab looks up the inventory's position every frame.
     */
    private void followInventory() {
        this.setX(this.inventory.getGuiLeft() + this.inventory.getXSize() - WIDTH - RIGHT_INSET);
        this.setY(this.inventory.getGuiTop() - HEIGHT + 1);
    }

    @Override
    public void onPress() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            // Close the inventory the proper way first, so the server knows and no item stays on the cursor.
            minecraft.player.closeContainer();
            SorceryBookScreen.open();
        }
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.followInventory();
        int x = this.getX();
        int y = this.getY();

        graphics.fill(x, y, x + WIDTH, y + HEIGHT, BookColors.PANEL_BORDER);
        graphics.fill(x + 1, y + 1, x + WIDTH - 1, y + HEIGHT - 1,
                this.isHoveredOrFocused() ? BookColors.BOX_HOVER : BookColors.BOX);
        BookIcon.draw(graphics, x + (WIDTH - BookIcon.SIZE) / 2, y + (HEIGHT - BookIcon.SIZE) / 2);
        if (ClientBookState.get().hasNew()) {
            BookHudIcon.drawBadge(graphics, x + (WIDTH - BookIcon.SIZE) / 2, y + (HEIGHT - BookIcon.SIZE) / 2);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
