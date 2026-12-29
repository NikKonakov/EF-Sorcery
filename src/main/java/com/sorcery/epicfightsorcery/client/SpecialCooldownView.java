package com.sorcery.epicfightsorcery.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.client.CooldownsShown.Cooling;
import com.sorcery.epicfightsorcery.client.book.CooldownArt.Place;
import com.sorcery.epicfightsorcery.client.book.CooldownArt;
import com.sorcery.epicfightsorcery.combat.special.SpecialIcons;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws the special moves that are on cooldown: chains and the
 * seconds left over the slot when it shows such a move ({@link #drawOnSlot}), and a row of small
 * windows for the others ({@link #drawOthers}). The chains are {@link CooldownArt}. It decides
 * nothing: which moves wait, and how long, says {@link CooldownsShown}.
 */
final class SpecialCooldownView {
    private SpecialCooldownView() {}

    /** How bright the icon behind the chains is: darker, but in color, unlike a move that is not possible now. */
    static final float BEHIND_CHAINS = 0.8F;
    private static final float SMALL_BEHIND_CHAINS = 0.9F;

    /** From the icon of the slot, 34 wide, to its chains, which lie on the frame of the window. */
    private static final int CHAINS_OVER = 3;
    private static final int ICON = 34;

    /** The small window, the gap to the next one, and the gap to the window of the slot. */
    static final int SMALL = 22;
    static final int GAP = 1;
    static final int GAP_TO_SLOT = 2;
    private static final int AT_MOST = 3;
    /** The small window's frame, and the half-size icon in it. */
    private static final int SMALL_FRAME = 2;
    private static final float SMALL_ICON_AT = 2.5F;
    private static final int SMALL_ICON = 17;

    private static final int NUMBER = 0xFFFFF6E0;
    private static final int NUMBER_EDGE = 0xFF140A16;
    /** The number on the slot is twice as large as the game's letters. A digit has 7 rows. */
    private static final int LARGE = 2;
    private static final int DIGIT_HEIGHT = 7;

    /**
     * Over the window and the icon of the slot.
     *
     * @param since ticks since the cooldown began; left until it is over, below 0 after it
     * @param x     the left edge of the icon; y its upper edge
     */
    static void drawOnSlot(GuiGraphics graphics, double since, double left, int x, int y) {
        int chainsX = x - CHAINS_OVER;
        int chainsY = y - CHAINS_OVER;
        graphics.drawManaged(() -> CooldownArt.drawChains(graphics::fill, Place.SLOT, chainsX, chainsY, since, left));
        if (left > 0.0) {
            Font font = Minecraft.getInstance().font;
            String number = Integer.toString(CooldownArt.seconds(left));
            // The game counts one empty column after the last digit.
            int width = (font.width(number) - 1) * LARGE;
            graphics.drawManaged(() -> CooldownArt.drawPlate(graphics::fill, chainsX, chainsY, width));
            int middle = Place.SLOT.size / 2;
            drawNumber(graphics, font, number, chainsX + middle - width / 2, chainsY + middle + CooldownArt.PLATE_BELOW - DIGIT_HEIGHT, LARGE);
        }
        graphics.drawManaged(() -> CooldownArt.drawLight(graphics::fill, Place.SLOT, chainsX, chainsY, left));
    }

    /**
     * The moves that wait and that the slot does not show, in a row above it, or below it when the
     * player has moved the slot to the upper edge. The newest stands at the right.
     *
     * @param style  whose color the windows have
     * @param others the newest first
     * @param x      the left edge of the slot's icon; y its upper edge
     */
    static void drawOthers(GuiGraphics graphics, FightingStyle style, List<Cooling> others, int x, int y) {
        ResourceLocation window = BrawlerColour.of(SpecialWindow.smallPicture(style), style);
        int right = x + ICON + CHAINS_OVER;
        int over = rowOver(y);
        int row = over >= 0 ? over : y - SpecialWindow.ICON + SpecialWindow.SIZE + GAP_TO_SLOT;
        for (int i = 0; i < Math.min(AT_MOST, others.size()); i++) {
            drawSmall(graphics, window, others.get(i), right - SMALL - i * (SMALL + GAP), row);
        }
    }

    /** Where the row stands when it has room over the slot; below 0 it has none and stands under it. */
    private static int rowOver(int y) {
        return y - SpecialWindow.ICON - GAP_TO_SLOT - SMALL;
    }

    /** How many small windows {@link #drawOthers} puts over the slot for these moves: none when the row stands under it. */
    static int windowsOver(List<Cooling> others, int y) {
        return rowOver(y) >= 0 ? Math.min(AT_MOST, others.size()) : 0;
    }

    private static void drawSmall(GuiGraphics graphics, ResourceLocation window, Cooling cooling, int x, int y) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(window, x, y, 0.0F, 0.0F, SMALL, SMALL, SMALL, SMALL);
        float light = cooling.waits() ? SMALL_BEHIND_CHAINS : 1.0F;
        graphics.setColor(light, light, light, 1.0F);
        graphics.pose().pushPose();
        graphics.pose().translate(x + SMALL_ICON_AT, y + SMALL_ICON_AT, 0.0F);
        graphics.blit(BrawlerColour.ofIcon(SpecialIcons.of(cooling.move())), 0, 0, SMALL_ICON, SMALL_ICON, 0.0F, 0.0F, 1, 1, 1, 1);
        graphics.pose().popPose();
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
        graphics.drawManaged(() -> {
            CooldownArt.drawChains(graphics::fill, Place.SMALL, x + SMALL_FRAME, y + SMALL_FRAME, cooling.since(), cooling.left());
            CooldownArt.drawLight(graphics::fill, Place.SMALL, x + SMALL_FRAME, y + SMALL_FRAME, cooling.left());
        });
        if (cooling.waits()) {
            Font font = Minecraft.getInstance().font;
            String number = Integer.toString(CooldownArt.seconds(cooling.left()));
            // In the lower right corner, as on a stack of items.
            drawNumber(graphics, font, number, x + SMALL - font.width(number), y + SMALL - DIGIT_HEIGHT - 1, 1);
        }
    }

    /** With an edge of one pixel, whatever the size of the digits. */
    private static void drawNumber(GuiGraphics graphics, Font font, String number, int x, int y, int size) {
        for (int down = -1; down <= 1; down++) {
            for (int across = -1; across <= 1; across++) {
                if (down != 0 || across != 0) {
                    drawDigits(graphics, font, number, x + across, y + down, size, NUMBER_EDGE);
                }
            }
        }
        drawDigits(graphics, font, number, x, y, size, NUMBER);
    }

    private static void drawDigits(GuiGraphics graphics, Font font, String number, int x, int y, int size, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(size, size, 1.0F);
        graphics.drawString(font, number, 0, 0, color, false);
        graphics.pose().popPose();
    }
}
