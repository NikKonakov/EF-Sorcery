package com.sorcery.epicfightsorcery.client.book;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.DoubleToIntFunction;

/**
 * The places of a diagram's nodes and the ways between them, in pixels. No Minecraft classes.
 * {@link SpiralTree} and {@link SunArms} make one; {@link StepDiagramView} draws it.
 *
 * @param x     the middle of each node
 * @param y     the middle of each node
 * @param links the ways, from the inner node outwards
 */
record Diagram(int[] x, int[] y, List<Link> links) {

    /** A way is drawn as this many short straight lines. */
    private static final int PIECES = 24;

    /**
     * The way from one node to the next, pixel by pixel.
     *
     * @param from the node it starts at, or -1 for the middle of the page
     */
    record Link(int from, int to, int[] x, int[] y) {

        int length() {
            return this.x.length;
        }

        /** The same way without its first part, up to {@code radius} pixels from a point. */
        Link outside(int centerX, int centerY, int radius) {
            int first = 0;
            while (first < this.length() - 1
                    && Math.hypot(this.x[first] - centerX, this.y[first] - centerY) < radius) {
                first++;
            }
            return new Link(this.from, this.to, Arrays.copyOfRange(this.x, first, this.length()),
                    Arrays.copyOfRange(this.y, first, this.length()));
        }

        /** Walks a curve. {@code atX} and {@code atY} say where it is, from 0 at its start to 1 at its end. */
        static Link along(int from, int to, DoubleToIntFunction atX, DoubleToIntFunction atY) {
            List<int[]> pixels = new ArrayList<>();
            int lastX = atX.applyAsInt(0.0);
            int lastY = atY.applyAsInt(0.0);
            for (int piece = 1; piece <= PIECES; piece++) {
                double way = piece / (double) PIECES;
                int nextX = atX.applyAsInt(way);
                int nextY = atY.applyAsInt(way);
                StatCircleGeometry.line(lastX, lastY, nextX, nextY, (px, py) -> {
                    // Each piece starts on the last pixel of the one before it.
                    int[] last = pixels.isEmpty() ? null : pixels.get(pixels.size() - 1);
                    if (last == null || last[0] != px || last[1] != py) {
                        pixels.add(new int[] {px, py});
                    }
                });
                lastX = nextX;
                lastY = nextY;
            }
            return new Link(from, to, pixels.stream().mapToInt(pixel -> pixel[0]).toArray(),
                    pixels.stream().mapToInt(pixel -> pixel[1]).toArray());
        }
    }

    int size() {
        return this.x.length;
    }
}
