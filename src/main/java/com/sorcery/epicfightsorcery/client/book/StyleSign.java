package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.book.BookText;
import com.sorcery.epicfightsorcery.client.ui.UiAccent;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.special.SpecialIcons;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The sign of a fighting style in the book: the icon of the special it is known by, the same picture
 * a player sees in the skill slot, and the light tone of that icon's colour.
 */
final class StyleSign {

    /** The icons are 34 x 34 pixels ({@link SpecialIcons}). */
    static final int SIZE = 34;

    /** The plate on the Style page that names the player's style. */
    static final int PLATE_WIDTH = 48;
    static final int PLATE_HEIGHT = 54;

    static void drawIcon(GuiGraphics graphics, FightingStyle style, int x, int y) {
        graphics.blit(SpecialIcons.of(moveOf(style)), x, y, 0.0F, 0.0F, SIZE, SIZE, SIZE, SIZE);
    }

    /** The plate with the icon and the name under it. */
    static void drawPlate(GuiGraphics graphics, Font font, FightingStyle style, int x, int y, UiAccent accent) {
        UiTheme.hint(graphics, x, y, PLATE_WIDTH, PLATE_HEIGHT, accent);
        drawIcon(graphics, style, x + (PLATE_WIDTH - SIZE) / 2, y + 4);
        Component name = Component.translatable(BookText.nameKey(style));
        graphics.drawString(font, name, x + (PLATE_WIDTH - font.width(name) + 1) / 2, y + PLATE_HEIGHT - 12, colorOf(style), false);
    }

    private static SpecialMove moveOf(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> SpecialMove.RETURN_BLOW;
            case STEP_IN -> SpecialMove.FINAL_BLOW;
            case BRACED -> SpecialMove.GROUND_BLOW;
            case FOLDING -> SpecialMove.CHASE_FORWARD;
        };
    }

    private static int colorOf(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> 0xFF7CBCFF;
            case STEP_IN -> 0xFFFF7A78;
            case BRACED -> 0xFFFFC850;
            case FOLDING -> 0xFF78F2D2;
        };
    }

    private StyleSign() {
    }
}
