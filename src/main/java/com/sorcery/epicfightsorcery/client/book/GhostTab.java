package com.sorcery.epicfightsorcery.client.book;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * What is there in place of the Technique tab while the player has no innate technique: a torn,
 * floating trace of a tab. It is a picture and not a button, so no click and no key can open it.
 * <p>
 * In v0.1 no player has an innate technique, so everyone sees the ghost.
 */
final class GhostTab {

    private static final ResourceLocation SPRITE =
            ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "book/tab_technique");
    private static final int SPRITE_SIZE = 16;
    private static final int BAND = SPRITE_SIZE / GlitchMotion.BANDS;

    /** Pixels along the outline from one gap to the next, and the length of a gap. */
    private static final int GAP_EVERY = 22;
    private static final int GAP = 8;

    /** The two colours a torn picture splits into. */
    private static final int LEFT_SHADE = 0x4FC3FF;
    private static final int RIGHT_SHADE = 0xE04FD8;

    /** The ghost's left edge from the page's corner: the place after the last tab. */
    static int left() {
        return BookTabButton.leftOf(BookTab.values().length) + 2;
    }

    /** @param calm true leaves out the tearing: the ghost only floats and fades */
    static void draw(GuiGraphics graphics, int x, int y, long millis, boolean calm) {
        int top = y - GlitchMotion.lift(millis);
        float strength = (float) GlitchMotion.strength(millis);
        boolean torn = !calm && GlitchMotion.tearing(millis);
        drawFrame(graphics, x, top, millis, strength, torn);

        int left = x + (BookTabButton.WIDTH - SPRITE_SIZE) / 2;
        int spriteTop = top + (BookTabButton.HEIGHT - SPRITE_SIZE) / 2;
        // The sprite is drawn at once and not collected, so the blend mode set here is the one it uses.
        RenderSystem.enableBlend();
        for (int band = 0; band < GlitchMotion.BANDS; band++) {
            int slip = torn ? GlitchMotion.slip(band, millis) : 0;
            if (slip != 0) {
                drawBand(graphics, left + slip - 1, spriteTop, band, LEFT_SHADE, strength * 0.6F);
                drawBand(graphics, left + slip + 1, spriteTop, band, RIGHT_SHADE, strength * 0.6F);
            }
            drawBand(graphics, left + slip, spriteTop, band, 0xFFFFFF, strength);
        }
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    private static void drawBand(GuiGraphics graphics, int x, int top, int band, int rgb, float strength) {
        graphics.setColor((rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F, strength);
        graphics.blitSprite(SPRITE, SPRITE_SIZE, SPRITE_SIZE, 0, band * BAND, x, top + band * BAND, SPRITE_SIZE, BAND);
    }

    /** The outline of a tab with gaps that wander around it. */
    private static void drawFrame(GuiGraphics graphics, int x, int y, long millis, float strength, boolean torn) {
        int alpha = Math.round(strength * 200.0F) << 24;
        int color = alpha | BookColors.PANEL_BORDER & 0xFFFFFF;
        int width = BookTabButton.WIDTH;
        int height = BookTabButton.HEIGHT - 3; // it does not touch the page
        int around = 2 * (width + height);
        int shift = (int) (millis / 90 % GAP_EVERY);
        for (int i = 0; i < around; i += 2) {
            if ((i + shift) % GAP_EVERY < GAP) {
                continue; // a gap
            }
            int px;
            int py;
            if (i < width) {
                px = i;
                py = 0;
            } else if (i < width + height) {
                px = width - 1;
                py = i - width;
            } else if (i < 2 * width + height) {
                px = width - 1 - (i - width - height);
                py = height - 1;
            } else {
                px = 0;
                py = height - 1 - (i - 2 * width - height);
            }
            int slip = torn ? GlitchMotion.slip(py * GlitchMotion.BANDS / height, millis) : 0;
            graphics.fill(x + px + slip, y + py, x + px + slip + 1, y + py + 1, color);
        }
    }

    /** True when the player has asked Minecraft for fewer flashes (Accessibility, "Hide Lightning Flashes"). */
    static boolean calm() {
        return Minecraft.getInstance().options.hideLightningFlash().get();
    }

    private GhostTab() {
    }
}
