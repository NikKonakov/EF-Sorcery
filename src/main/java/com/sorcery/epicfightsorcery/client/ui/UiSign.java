package com.sorcery.epicfightsorcery.client.ui;

import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * A small picture in several colors that stands on a button in place of a word ({@link ButtonGrid.Button#showing}).
 * It fills a square of {@link UiIcon#SIZE} pixels. The signs of one color are {@link UiIcon}s.
 */
@FunctionalInterface
public interface UiSign {

    /** The size of the sprites of Minecraft's own bars, such as a heart. */
    int HUD_SPRITE = 9;

    /** Draws it with the top left corner of its square here. */
    void draw(GuiGraphics graphics, int x, int y);

    /** Sprites of Minecraft's own bars, such as a heart, one over the other, in the middle of the square. They follow the player's resource pack. */
    static UiSign ofHud(ResourceLocation... sprites) {
        List<ResourceLocation> layers = List.of(sprites);
        int edge = (UiIcon.SIZE - HUD_SPRITE) / 2;
        return (graphics, x, y) -> layers.forEach(sprite -> graphics.blitSprite(sprite, x + edge, y + edge, HUD_SPRITE, HUD_SPRITE));
    }

    /** Rows of letters: one letter is one pixel, a dot is nothing. @param colors the color of every other letter, 0xAARRGGBB */
    static UiSign ofPixels(Map<Character, Integer> colors, String... rows) {
        return (graphics, x, y) -> {
            for (int row = 0; row < rows.length; row++) {
                String line = rows[row];
                for (int start = 0, end; start < line.length(); start = end) {
                    char letter = line.charAt(start);
                    // Neighboring letters of one color become one rectangle.
                    for (end = start + 1; end < line.length() && line.charAt(end) == letter; end++) {
                    }
                    if (letter != '.') {
                        graphics.fill(x + start, y + row, x + end, y + row + 1, colors.get(letter));
                    }
                }
            }
        };
    }
}
