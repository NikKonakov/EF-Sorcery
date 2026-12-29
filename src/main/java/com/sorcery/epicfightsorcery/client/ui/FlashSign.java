package com.sorcery.epicfightsorcery.client.ui;

import net.minecraft.client.gui.GuiGraphics;

/**
 * The mod's one mark for a special that can be a Black Flash: a black bolt with a red edge. Before that step is open it is only a shadow. Which specials
 * have it says {@code combat/flash/FlashMove.leadsToOne}, for every place that draws it.
 */
public final class FlashSign {
    private static final String[] ROWS = {
        "    rrr",
        "   rbr ",
        "  rbbr ",
        " rbbrrr",
        "rbbbbr ",
        "rrrbr  ",
        "  rbr  ",
        "  rr   ",
        "  r    "};
    public static final int WIDTH = 7;
    public static final int HEIGHT = ROWS.length;
    private static final int BLACK = 0xFF000000;
    private static final int RED = 0xFFFF2A3C;
    private static final int SHADOW = 0xFF5A2A38;

    public static void draw(GuiGraphics graphics, int x, int y, boolean isOpen) {
        graphics.drawManaged(() -> {
            for (int i = 0; i < WIDTH * HEIGHT; i++) {
                char sign = ROWS[i / WIDTH].charAt(i % WIDTH);
                if (sign != ' ') {
                    int left = x + i % WIDTH;
                    int top = y + i / WIDTH;
                    graphics.fill(left, top, left + 1, top + 1, sign == 'b' ? BLACK : isOpen ? RED : SHADOW);
                }
            }
        });
    }

    private FlashSign() {
    }
}
