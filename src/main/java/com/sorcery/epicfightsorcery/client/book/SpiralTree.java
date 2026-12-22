package com.sorcery.epicfightsorcery.client.book;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds a place for every node of a diagram that winds outwards from its first step. No Minecraft
 * classes.
 * <p>
 * It knows only which node leads to which. A node stands one ring further out than the one before
 * it and a part of a turn further round, so a chain of steps becomes a spiral. When several nodes
 * come after the same one, the first goes on along the spiral and each other one starts an arm of
 * its own.
 * <p>
 * What the page has room for: five steps in a row, and beside them a second way from the second, the
 * third or the fourth step, also two of these together ({@code SpiralTreeTest}). A second way from
 * the first step, three ways from one step or a longer chain overlap: they need a larger diagram,
 * or one that scrolls.
 */
final class SpiralTree {

    /** The way from one node to the next, pixel by pixel, from the inner node outwards. */
    record Link(int from, int to, int[] x, int[] y) {

        int length() {
            return this.x.length;
        }
    }

    /** Degrees; 0 is to the right, and it goes on clockwise, because y grows downwards. */
    private static final double START_ANGLE = 90.0;
    private static final double TURN = 98.0;
    /** How much further round each other arm of a fork leaves. Both turns were chosen so that forks find room. */
    private static final double FORK_TURN = 48.0;
    /** Below 1 the inner rings stand further apart, where nodes have less room side by side. */
    private static final double RING_POWER = 0.55;
    /** A spiral is drawn as this many short straight lines per link. */
    private static final int PIECES = 24;

    private final int[] x;
    private final int[] y;
    private final List<Link> links;

    /**
     * @param parents for each node the place of the node that leads to it, or -1; a node stands after its parent
     * @param radiusX how far the outermost ring reaches to the side
     * @param radiusY how far it reaches up and down
     */
    SpiralTree(int[] parents, int centerX, int centerY, int radiusX, int radiusY) {
        int count = parents.length;
        int[] ring = new int[count];
        double[] angle = new double[count];
        int[] children = new int[count];
        int outermost = 1;
        for (int i = 0; i < count; i++) {
            int parent = parents[i];
            if (parent < 0) {
                angle[i] = START_ANGLE;
                continue;
            }
            ring[i] = ring[parent] + 1;
            angle[i] = angle[parent] + TURN + FORK_TURN * children[parent];
            children[parent]++;
            outermost = Math.max(outermost, ring[i]);
        }

        this.x = new int[count];
        this.y = new int[count];
        ArrayList<Link> found = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Spot spot = new Spot(centerX, centerY, radiusX, radiusY, outermost);
            this.x[i] = spot.x(ring[i], angle[i]);
            this.y[i] = spot.y(ring[i], angle[i]);
            if (parents[i] >= 0) {
                found.add(link(spot, parents[i], i, ring, angle));
            }
        }
        this.links = List.copyOf(found);
    }

    /** Turns a ring and an angle into a pixel. */
    private record Spot(int centerX, int centerY, int radiusX, int radiusY, int outermost) {

        int x(double ring, double degrees) {
            return this.centerX + (int) Math.round(Math.cos(Math.toRadians(degrees)) * this.out(ring) * this.radiusX);
        }

        int y(double ring, double degrees) {
            return this.centerY + (int) Math.round(Math.sin(Math.toRadians(degrees)) * this.out(ring) * this.radiusY);
        }

        private double out(double ring) {
            return Math.pow(ring / this.outermost, RING_POWER);
        }
    }

    private static Link link(Spot spot, int from, int to, int[] ring, double[] angle) {
        ArrayList<int[]> pixels = new ArrayList<>();
        int lastX = spot.x(ring[from], angle[from]);
        int lastY = spot.y(ring[from], angle[from]);
        for (int piece = 1; piece <= PIECES; piece++) {
            double way = piece / (double) PIECES;
            int nextX = spot.x(ring[from] + (ring[to] - ring[from]) * way, angle[from] + (angle[to] - angle[from]) * way);
            int nextY = spot.y(ring[from] + (ring[to] - ring[from]) * way, angle[from] + (angle[to] - angle[from]) * way);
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
        int[] x = new int[pixels.size()];
        int[] y = new int[pixels.size()];
        for (int i = 0; i < x.length; i++) {
            x[i] = pixels.get(i)[0];
            y[i] = pixels.get(i)[1];
        }
        return new Link(from, to, x, y);
    }

    int size() {
        return this.x.length;
    }

    /** The middle of a node. */
    int x(int node) {
        return this.x[node];
    }

    int y(int node) {
        return this.y[node];
    }

    List<Link> links() {
        return this.links;
    }
}
