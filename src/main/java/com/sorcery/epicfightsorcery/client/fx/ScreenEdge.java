package com.sorcery.epicfightsorcery.client.fx;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import java.util.Arrays;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * The edge of the player's own picture, as a small sheet of large pixels on which signs are painted anew in every frame. The
 * middle stays free: there the enemy is. Shades are made as in old pixel art, by mixing pixels of a few colours in a pattern.
 * <p>
 * Where two signs meet, the stronger pixel stays.
 */
final class ScreenEdge {

    /** Rows of pixels from the top of the screen to its bottom; the columns follow from the shape of the screen. */
    static final int ROWS = 135;
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "screen_edge");
    /** The pattern in which a shade comes in: 4 times 4 thresholds, all different. */
    private static final int[] PATTERN = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
    /** A closing edge, from thin to thick: the brightness of the colour, and how much of the world it covers, of 255. */
    private static final int[] CLOSING_TONES = {1, 2, 2, 3};
    private static final int[] CLOSING_COVERS = {107, 140, 199, 217};
    private static final int[] MARK_COVERS = {102, 140, 179, 204};
    private static final int TONGUE_COVERS = 235;
    private static final int TIP_COVERS = 179;

    enum Side { LEFT, RIGHT, TOP, BOTTOM }

    @Nullable private DynamicTexture texture;
    private int columns;
    private int[] pixels = new int[0];
    private boolean painted;

    /** A clean sheet for this screen. */
    void begin(GuiGraphics graphics) {
        int fits = Math.max(1, Math.round((float) ROWS * graphics.guiWidth() / Math.max(1, graphics.guiHeight())));
        if (texture == null || fits != columns) {
            columns = fits;
            pixels = new int[columns * ROWS];
            // The manager closes the older one of the same name.
            texture = new DynamicTexture(columns, ROWS, true);
            Minecraft.getInstance().getTextureManager().register(TEXTURE, texture);
        } else if (painted) {
            Arrays.fill(pixels, 0);
        }
        painted = false;
    }

    void end(GuiGraphics graphics) {
        NativeImage image = texture == null ? null : texture.getPixels();
        if (!painted || image == null) {
            return;
        }
        for (int y = 0; y < ROWS; y++) {
            for (int x = 0; x < columns; x++) {
                image.setPixelRGBA(x, y, pixels[y * columns + x]);
            }
        }
        texture.upload();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(TEXTURE, 0, 0, graphics.guiWidth(), graphics.guiHeight(), 0.0F, 0.0F, columns, ROWS, columns, ROWS);
        RenderSystem.disableBlend();
    }

    int columns() {
        return columns;
    }

    /**
     * The edge closes in from all sides.
     *
     * @param power 0 to 1
     * @param deep  how far it comes in at full power; 1 would nearly reach the middle
     */
    void closes(EffectColors colors, double power, double deep) {
        double begins = 1.42 - deep * power;
        double wide = Math.max(deep * power, 0.001);
        everywhere((x, y) -> Math.min(1.1, (Math.sqrt(4.0 * x * x + 4.2 * y * y) - begins) / wide) * power * 3.4, colors, CLOSING_COVERS);
    }

    /** A ring that runs over the picture. @param radius 1 = it touches the middle of each edge */
    void ring(EffectColors colors, double power, double radius) {
        everywhere((x, y) -> (1.0 - Math.abs(Math.sqrt(4.0 * x * x + 4.2 * y * y) - radius) / 0.16) * power * 3.4, colors, CLOSING_COVERS);
    }

    /**
     * A bow at one side: from there a blow came.
     *
     * @param toX where that side is, seen from the middle of the picture: 1 = right
     * @param toY the same downwards; together one long
     */
    void bow(EffectColors colors, double power, double toX, double toY) {
        double wide = 0.17 * power;
        everywhere((x, y) -> {
            double along = x * toX + y * toY + 0.85;
            double across = (x * toY - y * toX) * 0.75;
            return Math.min(1.1, (Math.sqrt(along * along + across * across) - 1.36 + wide) / 0.17) * Math.min(1.0, 0.3 + power) * 3.6;
        }, colors, MARK_COVERS);
    }

    private interface Shade {
        /** @return how strong it is at this place, both from -0.5 to 0.5 with the middle at 0; a whole number is one tone more */
        double at(double x, double y);
    }

    private void everywhere(Shade shade, EffectColors colors, int[] covers) {
        for (int y = 0; y < ROWS; y++) {
            for (int x = 0; x < columns; x++) {
                double strong = shade.at((x + 0.5) / columns - 0.5, (y + 0.5) / ROWS - 0.5);
                int tone = (int) Math.floor(strong + (PATTERN[(y & 3) * 4 + (x & 3)] + 0.5) / 16.0);
                if (tone > 0) {
                    int step = Math.min(tone, covers.length) - 1;
                    paint(x, y, colors.at(CLOSING_TONES[step]), covers[step]);
                }
            }
        }
    }

    /**
     * Pointed tongues along one edge, lower toward its middle: there are the hearts and the hotbar.
     *
     * @param power 0 to 1
     * @param deep  the share of the screen that the highest tongue reaches
     * @param wide  a tongue in pixels
     * @param sways whether they move like fire
     */
    void tongues(Side side, EffectColors colors, double power, double deep, double wide, boolean sways, double seconds) {
        boolean upright = side == Side.LEFT || side == Side.RIGHT;
        int along = upright ? ROWS : columns;
        double highest = deep * (upright ? columns : ROWS) * power;
        for (int i = 0; i < along; i++) {
            double place = along == 1 ? 0.0 : (double) i / (along - 1);
            double share = upright ? Math.pow(Math.sin(Math.PI * place), 0.45) : Math.pow(Math.clamp((Math.abs(2.0 * place - 1.0) - 0.34) / 0.5, 0.0, 1.0), 0.8);
            double height = share * highest * Math.max(tongue(i, side, wide, sways, seconds, 0), 0.62 * tongue(i, side, wide * 0.62, sways, seconds, 1));
            for (int q = 0; q < height; q++) {
                double inside = (height - q) / Math.max(highest, 0.001);
                int tone = inside < 0.10 ? 0 : inside < 0.30 ? 1 : inside < 0.62 ? 2 : inside < 0.85 ? 3 : 4;
                int x = upright ? (side == Side.LEFT ? q : columns - 1 - q) : i;
                int y = upright ? i : (side == Side.TOP ? q : ROWS - 1 - q);
                paint(x, y, colors.at(tone), tone == 0 ? TIP_COVERS : TONGUE_COVERS);
            }
        }
    }

    /** @return the height of the row of tongues here, 0 to 1. Each has its own, and in fire a new one some ten times a second */
    private static double tongue(int at, Side side, double wide, boolean sways, double seconds, int row) {
        double place = (at + side.ordinal() * 13 + (sways ? 1.2 * Math.sin(seconds * 7.0 + at * 0.11) : 0.0)) / wide;
        int which = (int) Math.floor(place);
        double fromItsMiddle = 2.0 * Math.abs(place - which - 0.5);
        int turn = sways ? (int) (seconds * 10.0) : 0;
        int mixed = (which * 73856093 ^ (turn + 1) * 19349663 ^ (row * 7 + side.ordinal() + 1) * 83492791) >>> 7 & 1023;
        return (0.45 + 0.55 * mixed / 1023.0) * Math.pow(Math.max(0.0, 1.0 - fromItsMiddle), 0.625);
    }

    /**
     * One pixel; outside of the sheet nothing happens.
     *
     * @param color  as 0xRRGGBB
     * @param covers how much of the world it covers, of 255
     */
    void paint(int x, int y, int color, int covers) {
        if (x < 0 || y < 0 || x >= columns || y >= ROWS || pixels[y * columns + x] >>> 24 > covers) {
            return;
        }
        // The game's images have blue first.
        pixels[y * columns + x] = covers << 24 | (color & 255) << 16 | color & 0xFF00 | color >> 16 & 255;
        painted = true;
    }
}
