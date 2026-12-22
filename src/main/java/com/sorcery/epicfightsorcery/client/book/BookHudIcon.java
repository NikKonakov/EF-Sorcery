package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.ui.UiBuilder;
import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * The small book icon with a "!" that appears on the HUD only while the book
 * has something new, and hides again once the book was opened (design doc
 * section 11). It never shows otherwise. It is an element of the interface
 * ({@link UiBuilder}), so a player can move it; that takes the place of the
 * design doc's config key hud.bookIconPosition.
 */
public final class BookHudIcon {

    /**
     * Tunes how far the icon stands from the bottom of the screen, in GUI pixels. Epic Fight
     * draws its weapon skill icon in the bottom right corner in battle mode: 32 x 32 pixels,
     * about 48 pixels up from the bottom edge by default. The gap puts the book icon and its
     * "!" above that block. Not seen in game yet: check it in battle mode with a sword in hand.
     */
    private static final int BOTTOM_GAP = 58;

    /** The badge sticks out of the 16 x 16 icon by this much at the top and at the right. */
    private static final int BADGE_ABOVE = 8;
    private static final int BADGE_RIGHT = 6;
    /** Tunes the gap between the key's name and the icon. */
    private static final int KEY_GAP = 4;

    private static final ResourceLocation BADGE_SPRITE =
            ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "book/new_badge");
    private static final int BADGE_SIZE = 16;

    /** Puts the icon into the interface, which makes it movable: its place is the player's choice. */
    static void register() {
        UiBuilder.element("book")
            .name("ui.epicfight_sorcery.book")
            .about("ui.epicfight_sorcery.book.about")
            .size(screen -> new UiSize(keyWidth() + KEY_GAP + BookIcon.SIZE + BADGE_RIGHT, BADGE_ABOVE + BookIcon.SIZE))
            .place(UiPlace.bottomRight(0, BOTTOM_GAP))
            // With any screen open the HUD is not what the player looks at.
            .shownWhen(() -> Minecraft.getInstance().screen == null && ClientBookState.get().hasNew())
            .draw(BookHudIcon::draw)
            .register();
    }

    private static int keyWidth() {
        return Minecraft.getInstance().font.width(BookKeys.OPEN_BOOK.getTranslatedKeyMessage());
    }

    private static void draw(GuiGraphics graphics, UiSize size) {
        // The key that opens the book, left of the icon.
        graphics.drawString(Minecraft.getInstance().font, BookKeys.OPEN_BOOK.getTranslatedKeyMessage(),
                0, BADGE_ABOVE + 4, BookColors.GOLD, true);
        int x = keyWidth() + KEY_GAP;
        BookIcon.draw(graphics, x, BADGE_ABOVE);
        drawBadge(graphics, x, BADGE_ABOVE);
    }

    /** Draws the "!" sprite over the top right corner of a 16 x 16 icon at x, y. */
    static void drawBadge(GuiGraphics graphics, int x, int y) {
        graphics.blitSprite(BADGE_SPRITE, x + 6, y - 8, BADGE_SIZE, BADGE_SIZE);
    }

    private BookHudIcon() {
    }
}
