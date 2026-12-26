package com.sorcery.epicfightsorcery.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.book.backdrop.Canvas;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * The frame of the energy display grows with the player ({@link Growth}; the author, Dec 26). The step of the style
 * ladder shows round the eye: a plain ring, horns, a red thread with its knot, gold with a crown. The step of the
 * cursed energy shows on the left part: plain posts, a horn and rivets, crystals, crystals in gold. When a step
 * changes, the old frame lights up and the new one comes out of the light.
 * <p>
 * The ornaments stand still, and none lies on a bar, a number or the eye. They reach over the edge of the element's
 * box, so its usual place leaves room for them.
 */
final class GateFrame {
    private GateFrame() {}

    /** How far the ornaments reach below the box and beside it on the left. */
    static final int BELOW = 5;
    static final int BESIDE = 6;

    private static final ResourceLocation PICTURE =
        ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "textures/gui/hud/gate_frames.png");
    static final int PICTURE_WIDTH = 512;
    static final int PICTURE_HEIGHT = 320;
    /** The lower half of the picture is the upper one in white, for the light of a new step. */
    static final int LIGHT = PICTURE_HEIGHT / 2;

    /**
     * One ornament: four drawings side by side, one for each step.
     *
     * @param left from the point it is drawn at to its left edge
     * @param top  the same for its upper edge
     */
    record Part(int u, int v, int width, int height, int left, int top) {}

    /** The ends of the left post; drawn at the left upper corner of the gate's box, for a gate 42 rows high. */
    static final Part CORNER_TOP = new Part(0, 0, 14, 13, -6, -1);
    static final Part CORNER_TOP_RIGHT = new Part(56, 0, 14, 13, -7, -1);
    static final Part CORNER_BOTTOM = new Part(112, 0, 13, 12, -6, 34);
    static final Part CORNER_BOTTOM_RIGHT = new Part(164, 0, 13, 12, -6, 34);
    static final Part POST = new Part(216, 0, 5, 17, 1, 17);
    /** Hangs from the lower beam; drawn at its middle column. */
    static final Part DROP = new Part(236, 0, 7, 5, -3, 0);
    /** The ring of the round window with its ornaments; drawn at the ring's middle, as the next three. */
    static final Part RING = new Part(0, 24, 46, 57, -23, -31);
    /** Only the ornaments above the ring: for a look with something else round it and under it. */
    static final Part RING_TOP = new Part(184, 24, 46, 14, -23, -31);
    /** For a ring that a look paints itself, with a plate under it: what stands on the ring, and what hangs from the lowest metal. */
    static final Part RING_BODY = new Part(184, 24, 46, 47, -23, -31);
    static final Part RING_TAIL = new Part(184, 73, 46, 8, -23, 18);
    /** Drawn at the left upper corner of the arch and of the keystone. */
    static final Part ARCH = new Part(0, 84, 37, 54, -5, -6);
    static final Part KEYSTONE = new Part(270, 0, 31, 18, -2, -5);
    /** On the plate of the stamina's frame: drawn at its left upper corner, at the column behind its right one, and at its middle. */
    static final Part HORN_LEFT = new Part(150, 84, 8, 7, -4, -6);
    static final Part HORN_RIGHT = new Part(184, 84, 8, 7, -4, -6);
    static final Part CREST = new Part(218, 84, 9, 5, -4, -5);
    static final Part[] ALL = {CORNER_TOP, CORNER_TOP_RIGHT, CORNER_BOTTOM, CORNER_BOTTOM_RIGHT, POST, DROP, RING, RING_BODY, ARCH, KEYSTONE,
        HORN_LEFT, HORN_RIGHT, CREST};

    /** The row of the lower beam that the corner pieces are drawn for. */
    private static final int CORNER_BEAM = 40;
    /** The first row of the upper beam in every gate, and the first one of the post under it. */
    private static final int UPPER_BEAM = 10;
    private static final int POST_TOP = 13;

    /** The metal of the beams and posts for each step of the energy: light, middle, dark. */
    static final int[][] METAL = {
        {0xFF715E99, 0xFF4A3970, 0xFF372759},
        {0xFFB1A2CF, 0xFF715E99, 0xFF4A3970},
        {0xFFB1A2CF, 0xFF715E99, 0xFF4A3970},
        {0xFFFFF0B0, 0xFFF4C84E, 0xFFB07A1E}};

    /** A plate of that metal: its upper edge, its face, its lower edge. */
    private static final int[][] PLATE = {
        {0xFF8574AC, 0xFF5D4C82, 0xFF372759},
        {0xFFB1A2CF, 0xFF7E6CA5, 0xFF4A3970},
        {0xFFB1A2CF, 0xFF7E6CA5, 0xFF4A3970},
        {0xFFFFF0B0, 0xFFF4C84E, 0xFFB07A1E}};
    /** From this step on the metal is gold. */
    static final int GOLD_STEP = 3;

    /** The metal of a ring for each step of the style, dark to light, and the red thread wound round the last two. */
    static final int[][] RING_METAL = {
        {0xFF372759, 0xFF4A3970, 0xFF715E99},
        {0xFF4A3970, 0xFF715E99, 0xFFB1A2CF},
        {0xFF4A3970, 0xFF715E99, 0xFFB1A2CF},
        {0xFFB07A1E, 0xFFF4C84E, 0xFFFFF0B0}};
    static final int[] THREAD = {0xFF8C1A2E, 0xFFD63640, 0xFFFF867C};
    static final int FIRST_WITH_THREAD = 2;
    /** Tunes how much of a turn one winding of the thread covers, to each side of its middle. */
    private static final float WINDING = 0.033F;

    // =====================================================================
    // The left part: the step of the energy
    // =====================================================================

    /**
     * @param beamTo     where the upper beam ends
     * @param lowerBeam  the first row of the lower beam
     * @param lowerTo    where that one ends
     * @param rightPost  the outer column of a post on the right that grows too, or -1
     * @param drops      how many drops hang from the lower beam, with the same room between them
     * @param dropsUntil the last column a drop may hang at
     */
    static void left(GuiGraphics graphics, Growth growth, int beamTo, int lowerBeam, int lowerTo, int rightPost, int drops, int dropsUntil, boolean calm) {
        Growth.Rung step = growth.energy();
        graphics.drawManaged(() -> metal(graphics::fill, METAL[step.shown(calm)], beamTo, lowerBeam, lowerTo, rightPost));
        int lower = lowerBeam - CORNER_BEAM;
        part(graphics, CORNER_TOP, step, 0, 0, calm);
        part(graphics, CORNER_BOTTOM, step, 0, lower, calm);
        int apart = (dropsUntil - 2) / drops;
        for (int number = 0; number < drops; number++) {
            part(graphics, DROP, step, apart / 2 + 3 + number * apart, lowerBeam, calm);
        }
        if (rightPost >= 0) {
            part(graphics, CORNER_TOP_RIGHT, step, rightPost, 0, calm);
            part(graphics, CORNER_BOTTOM_RIGHT, step, rightPost, lower, calm);
        } else if (lowerBeam >= POST.top() + POST.height()) {
            part(graphics, POST, step, 0, 0, calm);
        }
    }

    private static void metal(Canvas canvas, int[] metal, int beamTo, int lowerBeam, int lowerTo, int rightPost) {
        canvas.fill(2, UPPER_BEAM, beamTo, UPPER_BEAM + 1, metal[0]);
        canvas.fill(2, UPPER_BEAM + 1, beamTo, UPPER_BEAM + 2, metal[1]);
        canvas.fill(3, POST_TOP, 4, lowerBeam, metal[1]);
        canvas.fill(4, POST_TOP, 5, lowerBeam, metal[2]);
        canvas.fill(3, lowerBeam, lowerTo, lowerBeam + 1, metal[1]);
        if (rightPost >= 0) {
            canvas.fill(rightPost - 3, POST_TOP, rightPost - 2, lowerBeam, metal[1]);
            canvas.fill(rightPost - 4, POST_TOP, rightPost - 3, lowerBeam, metal[2]);
        }
    }

    /**
     * The metal of a plate that belongs to a frame. One with the damage on it takes {@link MetalNumber#metal}.
     *
     * @param row    counted from its upper edge
     * @param height of the plate
     */
    static int plate(Growth.Rung rung, int row, int height, boolean calm) {
        int[] metal = PLATE[rung.shown(calm)];
        return PixelGrid.mix(metal[row == 0 ? 0 : row < height - 2 ? 1 : 2], GateArt.WHITE, rung.light(calm));
    }

    // =====================================================================
    // Round the eye: the step of the style
    // =====================================================================

    /** @param x where the part is drawn at, see the parts */
    static void style(GuiGraphics graphics, Part part, Growth growth, int x, int y, boolean calm) {
        part(graphics, part, growth.style(), x, y, calm);
    }

    /**
     * The metal of a ring that a look paints itself.
     *
     * @param shade 0 dark, 1 middle, 2 light
     * @param turn  0 at the top, clockwise to 1
     */
    static int ringMetal(Growth growth, int shade, float turn, boolean calm) {
        int step = growth.style().shown(calm);
        // Four windings, between the quarters.
        float fromWinding = Math.abs((turn * 4.0F) % 1.0F - 0.5F) / 4.0F;
        int metal = step >= FIRST_WITH_THREAD && fromWinding < WINDING ? THREAD[shade] : RING_METAL[step][shade];
        return PixelGrid.mix(metal, GateArt.WHITE, growth.style().light(calm));
    }

    // =====================================================================
    // The change from one step to the next
    // =====================================================================

    static void part(GuiGraphics graphics, Part part, Growth.Rung step, int x, int y, boolean calm) {
        int shown = step.shown(calm);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        blit(graphics, part, shown, x, y, 0);
        float light = step.light(calm);
        if (light > 0.0F) {
            graphics.setColor(1.0F, 1.0F, 1.0F, light);
            blit(graphics, part, shown, x, y, LIGHT);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        RenderSystem.disableBlend();
    }

    private static void blit(GuiGraphics graphics, Part part, int step, int x, int y, int below) {
        graphics.blit(PICTURE, x + part.left(), y + part.top(), (float) (part.u() + step * part.width()), (float) (part.v() + below),
            part.width(), part.height(), PICTURE_WIDTH, PICTURE_HEIGHT);
    }
}
