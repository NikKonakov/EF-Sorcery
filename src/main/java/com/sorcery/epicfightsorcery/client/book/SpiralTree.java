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

    /** Degrees; 0 is to the right, and it goes on clockwise, because y grows downwards. */
    private static final double START_ANGLE = 90.0;
    private static final double TURN = 98.0;
    /** How much further round each other arm of a fork leaves. Both turns were chosen so that forks find room. */
    private static final double FORK_TURN = 48.0;
    /** Below 1 the inner rings stand further apart, where nodes have less room side by side. */
    private static final double RING_POWER = 0.55;

    /**
     * @param parents for each node the place of the node that leads to it, or -1; a node stands after its parent
     * @param radiusX how far the outermost ring reaches to the side
     * @param radiusY how far it reaches up and down
     */
    static Diagram place(int[] parents, int centerX, int centerY, int radiusX, int radiusY) {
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

        Spot spot = new Spot(centerX, centerY, radiusX, radiusY, outermost);
        int[] x = new int[count];
        int[] y = new int[count];
        List<Diagram.Link> links = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            x[i] = spot.x(ring[i], angle[i]);
            y[i] = spot.y(ring[i], angle[i]);
            if (parents[i] >= 0) {
                int inner = ring[parents[i]];
                int outer = ring[i];
                double start = angle[parents[i]];
                double turn = angle[i] - start;
                links.add(Diagram.Link.along(parents[i], i,
                        way -> spot.x(inner + (outer - inner) * way, start + turn * way),
                        way -> spot.y(inner + (outer - inner) * way, start + turn * way)));
            }
        }
        return new Diagram(x, y, List.copyOf(links));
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

    private SpiralTree() {
    }
}
