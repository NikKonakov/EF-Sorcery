package com.sorcery.epicfightsorcery.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * The parts of the gates' picture, {@code textures/gui/hud/gates.png}, and the colors that are
 * painted next to them. To change how a frame, an eye or a charm looks, change the picture; the
 * places of the parts in it are below.
 *
 * @param u      the part's left edge in the picture
 * @param v      its top edge
 * @param width  the width of one drawing
 * @param height the height of one drawing
 */
record GateArt(int u, int v, int width, int height) {

    private static final ResourceLocation PICTURE =
        ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "textures/gui/hud/gates.png");
    static final int PICTURE_WIDTH = 256;
    static final int PICTURE_HEIGHT = 128;

    /** The wide gate, and its arch once more in the light of a full Focus. */
    static final GateArt WIDE = new GateArt(0, 0, 118, 43);
    static final GateArt WIDE_ARCH_LIT = new GateArt(118, 0, 31, 43);
    /** The gate with the round window, and the window once more in the light of a full Focus. */
    static final GateArt ROUND = new GateArt(0, 44, 106, 43);
    static final GateArt ROUND_WINDOW_LIT = new GateArt(107, 44, 42, 45);
    /** The low gate in three pieces, so that it can be as wide as there is room: the middle one is repeated. */
    static final GateArt LOW_LEFT = new GateArt(150, 51, 10, 34);
    static final GateArt LOW_RIGHT = new GateArt(161, 51, 10, 34);
    static final GateArt LOW_MIDDLE = new GateArt(172, 51, 16, 34);

    // Rows of drawings of one size: number 0 is the first from the left (or from the top).

    /** The eye: closed, two that open, open, open in the light of a full Focus, and the flash of a blow. */
    static final GateArt EYE = new GateArt(150, 87, 17, 9);
    static final int EYE_OPEN = 3;
    static final int EYE_FULL = 4;
    static final int EYE_FLASH = 5;
    /** The low gate's keystone with its small eye: closed, half open, open, full, and the flash of a blow. */
    static final GateArt KEYSTONE = new GateArt(0, 90, 27, 13);
    static final int KEYSTONE_OPEN = 2;
    static final int KEYSTONE_FULL = 3;
    static final int KEYSTONE_FLASH = 4;
    /** The sign beside the damage of a blow: ready, not ready. */
    static final GateArt SPARK = new GateArt(190, 51, 9, 9);
    /** The digits 0 to 9 and "/", five wide, their dark edges lie on each other every four pixels. */
    static final GateArt DIGIT = new GateArt(190, 62, 5, 7);
    static final int DIGIT_STEP = 4;
    static final int SLASH = 10;
    /** The paper charm at the reserve, and its small form for the low gate. */
    static final GateArt CHARM = new GateArt(210, 51, 7, 7);
    static final GateArt CHARM_SMALL = new GateArt(219, 51, 7, 6);

    // Fills. Each is as long as the longest bar and is drawn as far as the bar is full.

    /** Cursed energy. It repeats downwards without a seam, so it can stream. */
    static final GateArt ENERGY = new GateArt(150, 0, 92, 32);
    /** The Focus for a bar 10 or 6 high: not enough for a blow, enough, the next blow. One below the other. */
    static final GateArt FOCUS_HIGH = new GateArt(150, 98, 92, 10);
    static final GateArt FOCUS_LOW = new GateArt(150, 32, 92, 6);
    static final int FOCUS_NOT_YET = 0;
    static final int FOCUS_READY = 1;
    static final int FOCUS_NEXT = 2;

    // Colors, 0xAARRGGBB.

    static final int DARK = 0xFF07050D;
    static final int IRON_DARK = 0xFF120B22;
    static final int TRACK = 0xFF2C2645;
    static final int ENERGY_DEEP = 0xFF6032C4;
    static final int ENERGY_BASE = 0xFF7D45EF;
    static final int ENERGY_LIGHT = 0xFFB58BFF;
    static final int ENERGY_BRIGHT = 0xFFF2E8FF;
    static final int FOCUS_BLUE = 0xFF2F7BEA;
    static final int FOCUS_LIGHT = 0xFF74C2FF;
    static final int ICE = 0xFF9FF4FF;
    static final int CORD_DARK = 0xFF21113C;
    static final int CORD_MIDDLE = 0xFF957993;
    static final int CORD_LIGHT = 0xFFEDE2D8;
    static final int GOLD = 0xFFF4C84E;
    static final int GOLD_DARK = 0xFFB07A1E;
    static final int GOLD_LIGHT = 0xFFFFF0B0;
    static final int PAPER = 0xFFF1E8D6;
    static final int GREY = 0xFF8A8299;
    static final int WHITE = 0xFFFFFFFF;

    /** Draws the whole part. */
    void draw(GuiGraphics graphics, int x, int y) {
        this.piece(graphics, x, y, 0, 0, this.width, this.height);
    }

    /** Draws one of the drawings of a row, counted from 0. */
    void draw(GuiGraphics graphics, int number, int x, int y) {
        this.piece(graphics, x, y, number * this.width, 0, this.width, this.height);
    }

    /** Draws a rectangle of the part. The left and top edge are counted from the part's own. */
    void piece(GuiGraphics graphics, int x, int y, int left, int top, int pieceWidth, int pieceHeight) {
        if (pieceWidth <= 0 || pieceHeight <= 0) {
            return;
        }
        // Set again for every piece: the rectangles and letters drawn in between switch it off.
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(PICTURE, x, y, (float) (this.u + left), (float) (this.v + top), pieceWidth, pieceHeight,
            PICTURE_WIDTH, PICTURE_HEIGHT);
        RenderSystem.disableBlend();
    }
}
