package com.sorcery.epicfightsorcery.client.book;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The maths behind the stat circle, with no Minecraft classes.
 * <p>
 * Minecraft's GUI can only fill axis-aligned rectangles cheaply, so the
 * circle is drawn from two building blocks: pixel lines, and a polygon filled
 * row by row. Both are worked out here and handed back as rectangles or pixels.
 */
public final class StatCircleGeometry {

    /** Receives one pixel of a line. */
    @FunctionalInterface
    public interface PixelSink {
        void pixel(int x, int y);
    }

    /** One filled row of a polygon: pixels x0 (inclusive) to x1 (exclusive) on row y. */
    public record Span(int y, int x0, int x1) {
    }

    /**
     * A regular polygon's corners. Corner 0 is straight up; the rest follow
     * clockwise as seen on screen, where y grows downwards.
     *
     * @return one {x, y} pair per corner
     */
    public static float[][] ring(int corners, float centerX, float centerY, float radius) {
        float[] radii = new float[corners];
        Arrays.fill(radii, radius);
        return polygon(radii, centerX, centerY);
    }

    /** Like {@link #ring}, but each corner has its own distance from the centre. */
    public static float[][] polygon(float[] radii, float centerX, float centerY) {
        int corners = radii.length;
        float[][] points = new float[corners][2];
        for (int i = 0; i < corners; i++) {
            // -90 degrees is "up" on screen; a full turn is split evenly between the corners.
            double angle = Math.toRadians(-90.0 + 360.0 * i / corners);
            points[i][0] = centerX + (float) (Math.cos(angle) * radii[i]);
            points[i][1] = centerY + (float) (Math.sin(angle) * radii[i]);
        }
        return points;
    }

    /**
     * Cuts a polygon into horizontal rows, for filling it. Works for dented
     * shapes too, which a stat circle with one low stat is: each row is cut
     * where it crosses the outline, and every second piece is inside.
     */
    public static List<Span> fill(float[][] points) {
        List<Span> spans = new ArrayList<>();
        float minY = Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (float[] point : points) {
            minY = Math.min(minY, point[1]);
            maxY = Math.max(maxY, point[1]);
        }

        float[] crossings = new float[points.length];
        for (int y = (int) Math.floor(minY); y <= (int) Math.floor(maxY); y++) {
            float rowY = y + 0.5F; // sample each pixel row through its middle
            int count = 0;
            for (int i = 0; i < points.length; i++) {
                float[] a = points[i];
                float[] b = points[(i + 1) % points.length];
                boolean crosses = (a[1] <= rowY && rowY < b[1]) || (b[1] <= rowY && rowY < a[1]);
                if (crosses) {
                    crossings[count++] = a[0] + (rowY - a[1]) / (b[1] - a[1]) * (b[0] - a[0]);
                }
            }
            Arrays.sort(crossings, 0, count);
            for (int i = 0; i + 1 < count; i += 2) {
                int x0 = Math.round(crossings[i]);
                int x1 = Math.round(crossings[i + 1]);
                if (x1 > x0) {
                    spans.add(new Span(y, x0, x1));
                }
            }
        }
        return spans;
    }

    /** Walks a straight pixel line from one point to the other (Bresenham's line algorithm). */
    public static void line(int x0, int y0, int x1, int y1, PixelSink sink) {
        int dx = Math.abs(x1 - x0);
        int dy = -Math.abs(y1 - y0);
        int stepX = x0 < x1 ? 1 : -1;
        int stepY = y0 < y1 ? 1 : -1;
        int error = dx + dy;
        while (true) {
            sink.pixel(x0, y0);
            if (x0 == x1 && y0 == y1) {
                return;
            }
            int doubled = 2 * error;
            if (doubled >= dy) {
                error += dy;
                x0 += stepX;
            }
            if (doubled <= dx) {
                error += dx;
                y0 += stepY;
            }
        }
    }

    /** Walks the closed outline of a polygon, corner to corner. */
    public static void outline(float[][] points, PixelSink sink) {
        for (int i = 0; i < points.length; i++) {
            float[] a = points[i];
            float[] b = points[(i + 1) % points.length];
            line(Math.round(a[0]), Math.round(a[1]), Math.round(b[0]), Math.round(b[1]), sink);
        }
    }

    private StatCircleGeometry() {
    }
}
