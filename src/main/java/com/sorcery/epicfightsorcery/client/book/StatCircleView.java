package com.sorcery.epicfightsorcery.client.book;

import java.util.List;

import com.sorcery.epicfightsorcery.progress.book.StatGrade;
import com.sorcery.epicfightsorcery.progress.book.TechniqueStats;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Draws the stat circle of a technique.
 * <p>
 * No page shows it at the moment: it was on the Technique tab, which is gone since Divergent Fist
 * became a style with a page of its own (see {@link GhostTab}). It waits here for the author's word on where the
 * circle goes: the Style tab, or the first innate technique.
 */
final class StatCircleView {

    private static final int RADIUS = 36;

    /**
     * Draws the seven-sided stat circle: guide rings, spokes, the filled shape
     * of this technique, and a coloured letter at each corner.
     */
    static void draw(GuiGraphics graphics, Font font, List<TechniqueStats.Stat> stats, int centerX, int centerY) {
        int corners = stats.size();
        float pixelsPerPoint = RADIUS / (float) StatGrade.MAX_POINTS;

        // Guide rings at C and S (3 and 6 points), and a spoke to every corner.
        for (int points = 3; points <= StatGrade.MAX_POINTS; points += 3) {
            StatCircleGeometry.outline(StatCircleGeometry.ring(corners, centerX, centerY, points * pixelsPerPoint),
                    (px, py) -> graphics.fill(px, py, px + 1, py + 1, BookColors.RULE));
        }
        float[][] outer = StatCircleGeometry.ring(corners, centerX, centerY, RADIUS);
        for (float[] corner : outer) {
            StatCircleGeometry.line(centerX, centerY, Math.round(corner[0]), Math.round(corner[1]),
                    (px, py) -> graphics.fill(px, py, px + 1, py + 1, BookColors.RULE));
        }

        // The technique's own shape: each corner sits as far out as its letter is good.
        float[] radii = new float[corners];
        for (int i = 0; i < corners; i++) {
            radii[i] = Math.min(stats.get(i).grade().ringPoints(), StatGrade.MAX_POINTS) * pixelsPerPoint;
        }
        float[][] shape = StatCircleGeometry.polygon(radii, centerX, centerY);
        for (StatCircleGeometry.Span span : StatCircleGeometry.fill(shape)) {
            graphics.fill(span.x0(), span.y(), span.x1(), span.y() + 1, 0x807A5CC8); // see-through purple
        }
        StatCircleGeometry.outline(shape, (px, py) -> graphics.fill(px, py, px + 1, py + 1, BookColors.PANEL_BORDER));

        // Letters just outside the outer ring, in the grade's colour.
        float[][] labels = StatCircleGeometry.ring(corners, centerX, centerY, RADIUS + 8);
        for (int i = 0; i < corners; i++) {
            StatGrade grade = stats.get(i).grade();
            String letter = grade.letter();
            graphics.drawString(font, letter, Math.round(labels[i][0]) - font.width(letter) / 2,
                    Math.round(labels[i][1]) - font.lineHeight / 2, grade.color(), false);
        }
    }

    private StatCircleView() {
    }
}
