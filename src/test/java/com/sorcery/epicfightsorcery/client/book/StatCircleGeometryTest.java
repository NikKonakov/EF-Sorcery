package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.progress.book.StatGrade;
import com.sorcery.epicfightsorcery.progress.book.TechniqueStats;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The maths that draws the stat circle. It uses no Minecraft class, so it runs without the game. */
class StatCircleGeometryTest {

    @Test
    void theFirstCornerIsStraightUpAndTheNextGoesClockwise() {
        float[][] ring = StatCircleGeometry.ring(7, 100.0F, 100.0F, 36.0F);

        assertEquals(7, ring.length);
        assertEquals(100.0F, ring[0][0], 0.01F);
        assertEquals(64.0F, ring[0][1], 0.01F, "up is a smaller y on screen");
        assertTrue(ring[1][0] > 100.0F, "the second corner is to the right of the centre");
    }

    @Test
    void aSquareIsFilledRowByRow() {
        float[][] square = {{10, 10}, {20, 10}, {20, 20}, {10, 20}};

        List<StatCircleGeometry.Span> spans = StatCircleGeometry.fill(square);

        assertEquals(10, spans.size());
        for (int i = 0; i < spans.size(); i++) {
            assertEquals(new StatCircleGeometry.Span(10 + i, 10, 20), spans.get(i));
        }
    }

    @Test
    void theDentedShapeOfDivergentFistIsFilledToItsRealArea() {
        // The technique's own shape: each corner as far out as its letter is good.
        List<TechniqueStats.Stat> stats = TechniqueStats.DIVERGENT_FIST;
        float[] radii = new float[stats.size()];
        for (int i = 0; i < radii.length; i++) {
            radii[i] = stats.get(i).grade().ringPoints() * 36.0F / StatGrade.MAX_POINTS;
        }
        float[][] shape = StatCircleGeometry.polygon(radii, 100.0F, 100.0F);

        int filled = 0;
        for (StatCircleGeometry.Span span : StatCircleGeometry.fill(shape)) {
            assertTrue(span.x1() > span.x0());
            filled += span.x1() - span.x0();
        }

        // The "shoelace" formula gives the exact area of a polygon from its corners.
        double twiceArea = 0.0;
        for (int i = 0; i < shape.length; i++) {
            float[] a = shape[i];
            float[] b = shape[(i + 1) % shape.length];
            twiceArea += a[0] * b[1] - b[0] * a[1];
        }
        double area = Math.abs(twiceArea) / 2.0;

        assertEquals(area, filled, area * 0.05, "filled pixels against the shape's area");
    }

    @Test
    void aLineHasBothEndsAndNoGaps() {
        List<int[]> pixels = new ArrayList<>();
        StatCircleGeometry.line(0, 0, 5, 2, (x, y) -> pixels.add(new int[] {x, y}));

        // One pixel per step along the longer side, ends included.
        assertEquals(6, pixels.size());
        assertEquals(0, pixels.get(0)[0]);
        assertEquals(0, pixels.get(0)[1]);
        assertEquals(5, pixels.get(5)[0]);
        assertEquals(2, pixels.get(5)[1]);
        for (int i = 1; i < pixels.size(); i++) {
            assertTrue(Math.abs(pixels.get(i)[0] - pixels.get(i - 1)[0]) <= 1);
            assertTrue(Math.abs(pixels.get(i)[1] - pixels.get(i - 1)[1]) <= 1);
        }
    }

    @Test
    void aLineFromAPointToItselfIsOnePixel() {
        List<int[]> pixels = new ArrayList<>();
        StatCircleGeometry.line(3, 3, 3, 3, (x, y) -> pixels.add(new int[] {x, y}));

        assertEquals(1, pixels.size());
    }
}
