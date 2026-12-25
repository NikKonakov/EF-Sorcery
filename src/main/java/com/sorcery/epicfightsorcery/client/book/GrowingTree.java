package com.sorcery.epicfightsorcery.client.book;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Finds a place for every node of a tree that stands on the foot of the page and grows upwards. No
 * Minecraft classes.
 * <p>
 * It knows only which node grows from which. The nodes up to the first fork are the trunk; at the
 * fork every child starts a branch of its own, the first one to the left and the last one to the
 * right. The side branches bend outwards, and their texts stand on the outer side.
 * <p>
 * The page has room for a trunk of two nodes and one fork with three branches of three nodes. A
 * larger tree or a second fork needs a layout of its own first, so {@link #place} refuses it.
 *
 * @param diagram the places and the ways; the first way comes out of the ground
 * @param side    where a node's text stands: -1 left of it, 1 right of it, 0 for a middle branch, which has no text
 * @param tip     for each node the highest node of its branch, and the node itself on the trunk
 * @param fork    the last node of the trunk; the branches leave from it
 */
record GrowingTree(Diagram diagram, int[] side, int[] tip, int fork) {

    /** From the foot of the page's picture upwards, in GUI pixels. */
    private static final int TRUNK_FOOT = 15;
    private static final int TRUNK_STEP = 26;
    /** The trunk's nodes stand this far left and right of the middle, so that their panes have room. */
    private static final int TRUNK_LEAN = 8;
    private static final int FIRST_ROW = 69;
    private static final int ROW_STEP = 30;
    /** How far a side branch stands from the middle, node by node. */
    private static final int[] SPREAD = {42, 50, 38};
    private static final int MOST_ON_THE_TRUNK = 2;
    private static final int MOST_BRANCHES = 3;
    /** A middle branch and the trunk sway a little, so that they look grown and not drawn with a ruler. */
    private static final int[] SWAY = {-3, 5, -4};

    /** @param parents for each node the place of the node it grows from, or -1; a node stands after its parent */
    static GrowingTree place(int[] parents, int middle, int ground) {
        int count = parents.length;
        int[] children = new int[count];
        for (int parent : parents) {
            if (parent >= 0) {
                children[parent]++;
            }
        }
        int trunk = 0; // nodes on the trunk
        while (trunk < count && children[trunk] == 1 && parents[trunk + 1] == trunk) {
            trunk++;
        }
        int fork = trunk;
        trunk++;
        if (trunk > MOST_ON_THE_TRUNK || children[fork] > MOST_BRANCHES) {
            throw new IllegalArgumentException("The page has no room for this tree: " + Arrays.toString(parents));
        }

        int[] x = new int[count];
        int[] y = new int[count];
        int[] row = new int[count];
        int[] branch = new int[count];
        int[] side = new int[count];
        int[] tip = new int[count];
        int branches = 0;
        for (int i = 0; i < count; i++) {
            tip[i] = i;
            if (i < trunk) {
                // A single node stands in the middle of the trunk.
                int height = trunk == 1 ? TRUNK_FOOT + TRUNK_STEP / 2 : TRUNK_FOOT + i * TRUNK_STEP;
                side[i] = i % 2 == 0 ? -1 : 1;
                x[i] = middle + (trunk == 1 ? 0 : TRUNK_LEAN * side[i]);
                y[i] = ground - height;
                continue;
            }
            if (parents[i] == fork) {
                branch[i] = branches++;
                side[i] = Integer.signum(2 * branch[i] - (children[fork] - 1));
            } else {
                row[i] = row[parents[i]] + 1;
                branch[i] = branch[parents[i]];
                side[i] = side[parents[i]];
            }
            if (row[i] >= SPREAD.length || children[i] > 1) {
                throw new IllegalArgumentException("The page has no room for node " + i + " of " + Arrays.toString(parents));
            }
            x[i] = middle + (side[i] == 0 ? SWAY[row[i] % SWAY.length] : side[i] * SPREAD[row[i] % SPREAD.length]);
            y[i] = ground - FIRST_ROW - row[i] * ROW_STEP;
            for (int below = i; below >= trunk; below = parents[below]) {
                tip[below] = i;
            }
        }

        List<Diagram.Link> links = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int parent = parents[i];
            int fromX = parent < 0 ? middle : x[parent];
            int fromY = parent < 0 ? ground : y[parent];
            int toX = x[i];
            int toY = y[i];
            // Out of the fork a branch leaves sideways and then turns upwards; elsewhere it is a soft S.
            boolean leaves = parent == fork && i >= trunk;
            links.add(Diagram.Link.along(parent, i,
                    way -> (int) Math.round(fromX + (toX - fromX) * (leaves ? Math.sin(way * Math.PI / 2.0)
                            : 0.5 - 0.5 * Math.cos(way * Math.PI))),
                    way -> (int) Math.round(fromY + (toY - fromY) * (leaves ? 1.0 - Math.cos(way * Math.PI / 2.0) : way))));
        }
        return new GrowingTree(new Diagram(x, y, List.copyOf(links)), side, tip, fork);
    }

    /** True for a node of the trunk, the one with the fork included. */
    boolean onTrunk(int node) {
        return node <= this.fork;
    }
}
