package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * The small book icon with a "!" that appears on the HUD only while the book
 * has something new, and hides again once the book was opened (design doc
 * section 11). It never shows otherwise. In the bottom right corner it sits
 * above the place where Epic Fight draws its weapon skill icon.
 */
public final class BookHudIcon {

    /** A corner of the screen for the icon. */
    public enum Corner {
        TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT;

        boolean isRight() {
            return this == TOP_RIGHT || this == BOTTOM_RIGHT;
        }

        boolean isBottom() {
            return this == BOTTOM_LEFT || this == BOTTOM_RIGHT;
        }
    }

    /**
     * Tunes where the icon sits. This is the design doc's config key
     * hud.bookIconPosition (default: bottom right). It is a per-player display
     * setting, so it belongs in a client config, which the mod does not have yet.
     */
    private static final Corner POSITION = Corner.BOTTOM_RIGHT;

    /** Tunes the gap between the icon and the screen edge, in GUI pixels. */
    private static final int EDGE_MARGIN = 6;

    /**
     * Tunes how far the icon is lifted in the bottom right corner, in GUI pixels. Epic Fight
     * draws its weapon skill icon there in battle mode: 32 x 32 pixels, about 48 pixels up from
     * the bottom edge by default. The lift puts the book icon and its "!" above that block.
     * Not seen in game yet: check it in battle mode with a sword in hand.
     */
    private static final int BOTTOM_RIGHT_LIFT = 52;

    private static final ResourceLocation BADGE_SPRITE =
            ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "book/new_badge");
    private static final int BADGE_SIZE = 16;

    /** Called by Minecraft every frame as one layer of the HUD. */
    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        // hideGui is F1. With any screen open the HUD is not what the player looks at.
        if (minecraft.options.hideGui || minecraft.screen != null || minecraft.player == null) {
            return;
        }
        if (!ClientBookState.get().hasNew()) {
            return;
        }

        int x = POSITION.isRight() ? graphics.guiWidth() - EDGE_MARGIN - BookIcon.SIZE : EDGE_MARGIN;
        // At the top, leave room for the badge, which sticks out above the icon.
        int y = POSITION.isBottom() ? graphics.guiHeight() - EDGE_MARGIN - BookIcon.SIZE : EDGE_MARGIN + 8;
        if (POSITION == Corner.BOTTOM_RIGHT) {
            y -= BOTTOM_RIGHT_LIFT;
        }

        BookIcon.draw(graphics, x, y);
        drawBadge(graphics, x, y);

        // The key that opens the book, next to the icon on the side away from the edge.
        Component key = BookKeys.OPEN_BOOK.getTranslatedKeyMessage();
        int keyWidth = minecraft.font.width(key);
        int keyX = POSITION.isRight() ? x - 4 - keyWidth : x + BookIcon.SIZE + 4;
        graphics.drawString(minecraft.font, key, keyX, y + 4, BookColors.GOLD, true);
    }

    /** Draws the "!" sprite over the top right corner of a 16 x 16 icon at x, y. */
    static void drawBadge(GuiGraphics graphics, int x, int y) {
        graphics.blitSprite(BADGE_SPRITE, x + 6, y - 8, BADGE_SIZE, BADGE_SIZE);
    }

    private BookHudIcon() {
    }
}
