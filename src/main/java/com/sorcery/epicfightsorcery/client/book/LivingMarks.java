package com.sorcery.epicfightsorcery.client.book;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Living question marks, for whatever the book does not tell yet: each one hops and leans by
 * {@link MarkMotion}, in a violet that no text of the book uses, with a dark twin behind it.
 */
final class LivingMarks {

    /** From one mark to the next. */
    static final int STEP = 11;
    static final int IN_A_NAME = 3;
    static final int IN_A_GOAL = 5;
    /** Room above the text line for the hop of a mark. */
    private static final int HEADROOM = 5;

    // Each group of marks starts at its own number, so that no two marks on the screen share a rhythm.
    static final int FIRST_OF_HINT_NAME = 0;
    static final int FIRST_OF_HINT_GOAL = FIRST_OF_HINT_NAME + IN_A_NAME;
    static final int FIRST_ON_THE_PAGE = FIRST_OF_HINT_GOAL + IN_A_GOAL;

    private static final String MARK = "?";
    /** A letter is 7 pixels high. A mark turns around its foot, so it stands on the line. */
    private static final float FOOT = 7.0F;

    /**
     * @param x     where the first mark begins
     * @param y     the top of the text line they stand on
     * @param first the number of the first one, see {@link #FIRST_ON_THE_PAGE}
     */
    static void draw(GuiGraphics graphics, Font font, int x, int y, int marks, int first) {
        long now = Util.getMillis();
        float halfWidth = font.width(MARK) / 2.0F;
        PoseStack pose = graphics.pose();
        for (int i = 0; i < marks; i++) {
            MarkMotion motion = MarkMotion.at(first + i, now);
            pose.pushPose();
            pose.translate(x + i * STEP + halfWidth, y + FOOT - motion.lift(), 0.0F);
            pose.mulPose(Axis.ZP.rotationDegrees(motion.tilt()));
            pose.scale(motion.scale(), motion.scale(), 1.0F);
            pose.translate(-halfWidth, -FOOT, 0.0F);
            graphics.drawString(font, MARK, 1, 1, BookColors.MARK_SHADE, false);
            graphics.drawString(font, MARK, 0, 0, BookColors.MARK, false);
            pose.popPose();
        }
    }

    /** A line of living question marks in a hint. */
    static HintBox.Part line(Font font, int marks, int first) {
        return new HintBox.Part() {
            @Override
            public int width() {
                return marks * STEP;
            }

            @Override
            public int height() {
                return font.lineHeight + HEADROOM;
            }

            @Override
            public void draw(GuiGraphics graphics, int x, int y) {
                LivingMarks.draw(graphics, font, x, y + HEADROOM, marks, first);
            }
        };
    }

    private LivingMarks() {
    }
}
