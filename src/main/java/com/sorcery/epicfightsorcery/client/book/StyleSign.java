package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.client.BrawlerColour;
import com.sorcery.epicfightsorcery.combat.special.SpecialIcons;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.progress.book.BookText;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The sign of a fighting style in the book: the icon of the special it is known by, the same picture
 * a player sees in the skill slot, and the light tone of that icon's colour.
 */
final class StyleSign {

    /** The icons are 34 x 34 pixels ({@link SpecialIcons}). */
    static final int SIZE = 34;

    static void drawIcon(GuiGraphics graphics, FightingStyle style, int x, int y) {
        graphics.blit(BrawlerColour.ofIcon(SpecialIcons.of(moveOf(style))), x, y, 0.0F, 0.0F, SIZE, SIZE, SIZE, SIZE);
    }

    static Component nameOf(FightingStyle style) {
        return Component.translatable(BookText.nameKey(style));
    }

    /** The special a style is known by. */
    static SpecialMove moveOf(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> SpecialMove.RETURN_BLOW;
            case STEP_IN -> SpecialMove.FINAL_BLOW;
            case BRACED -> SpecialMove.GROUND_BLOW;
            case FOLDING -> SpecialMove.CHASE_FORWARD;
        };
    }

    private StyleSign() {
    }
}
