package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws the eye-book icon in a GUI: the book item's own animated texture.
 * <p>
 * The texture is one tall strip of 16 x 16 frames. As an item icon, Minecraft
 * would animate it by itself; drawn straight from the file, as here, we pick
 * the frame from the clock. No book item is registered in v0.1 (roadmap open
 * question 7), so this is how the art still gets used.
 */
public final class BookIcon {

    public static final int SIZE = 16;

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            EpicFightSorcery.MOD_ID, "textures/item/sorcery_book_eye_fx.png");

    /** Frames in the strip: the file is 16 x 1536 pixels. */
    private static final int FRAME_COUNT = 96;

    /** 2 game ticks per frame, as in the texture's .mcmeta: a 9.6 s loop. */
    private static final long MILLIS_PER_FRAME = 100L;

    public static void draw(GuiGraphics graphics, int x, int y) {
        int frame = (int) ((Util.getMillis() / MILLIS_PER_FRAME) % FRAME_COUNT);
        // blit(texture, x, y, u, v, width, height, textureWidth, textureHeight)
        graphics.blit(TEXTURE, x, y, 0.0F, frame * (float) SIZE, SIZE, SIZE, SIZE, FRAME_COUNT * SIZE);
    }

    private BookIcon() {
    }
}
