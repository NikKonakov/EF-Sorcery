package com.sorcery.epicfightsorcery.client.book;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds a place for every node of a diagram that grows out of something large in the middle of the
 * page, as the Cursed Energy page's does out of its core. No Minecraft classes.
 * <p>
 * Every node without a parent starts an arm of its own, and the arms stand evenly around the
 * middle. A node with a parent stands further out on the same arm, a little further round.
 */
final class SunArms {

    /** Degrees; 0 is to the right, and it goes on clockwise, because y grows downwards. */
    private static final double START_ANGLE = 335.0;
    private static final double TURN = 42.0;
    /** How far out the first node of an arm stands; the last one of the longest arm stands at 1. */
    private static final double FIRST_RING = 0.78;

    /**
     * @param parents for each node the place of the node that leads to it, or -1 for the start of an
     *                arm; a node stands after its parent
     * @param core    how large the thing in the middle is: a way out of it starts at its edge
     * @param radiusX how far the outermost ring reaches to the side
     * @param radiusY how far it reaches up and down
     */
    static Diagram place(int[] parents, int centerX, int centerY, int core, int radiusX, int radiusY) {
        int arms = 0;
        int longest = 0;
        int[] ring = new int[parents.length];
        for (int i = 0; i < parents.length; i++) {
            if (parents[i] < 0) {
                arms++;
            } else {
                ring[i] = ring[parents[i]] + 1;
                longest = Math.max(longest, ring[i]);
            }
        }

        double[] angle = new double[parents.length];
        double[] out = new double[parents.length];
        int[] x = new int[parents.length];
        int[] y = new int[parents.length];
        List<Diagram.Link> links = new ArrayList<>();
        int arm = 0;
        for (int i = 0; i < parents.length; i++) {
            int parent = parents[i];
            angle[i] = parent < 0 ? START_ANGLE + 360.0 / arms * arm++ : angle[parent] + TURN;
            out[i] = longest == 0 ? FIRST_RING : FIRST_RING + (1.0 - FIRST_RING) * ring[i] / longest;
            x[i] = spot(centerX, radiusX * out[i] * Math.cos(Math.toRadians(angle[i])));
            y[i] = spot(centerY, radiusY * out[i] * Math.sin(Math.toRadians(angle[i])));

            // A way out of the middle bends like the arm, so it starts a part of a turn earlier.
            double startAngle = parent < 0 ? angle[i] - TURN : angle[parent];
            double startOut = parent < 0 ? 0.0 : out[parent];
            double angleChange = angle[i] - startAngle;
            double outChange = out[i] - startOut;
            Diagram.Link link = Diagram.Link.along(parent, i,
                    way -> spot(centerX, radiusX * (startOut + outChange * way)
                            * Math.cos(Math.toRadians(startAngle + angleChange * way))),
                    way -> spot(centerY, radiusY * (startOut + outChange * way)
                            * Math.sin(Math.toRadians(startAngle + angleChange * way))));
            links.add(parent < 0 ? link.outside(centerX, centerY, core) : link);
        }
        return new Diagram(x, y, List.copyOf(links));
    }

    private static int spot(int center, double away) {
        return center + (int) Math.round(away);
    }

    private SunArms() {
    }
}
