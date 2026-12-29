package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.client.book.backdrop.StyleBackdrop;
import com.sorcery.epicfightsorcery.progress.book.StepNode;
import com.sorcery.epicfightsorcery.progress.book.StylePage;
import com.sorcery.epicfightsorcery.progress.book.StyleProgress;
import org.junit.jupiter.api.Test;

/** The diagram winds outwards from its first step, joins every step to the one before it, and fits the page. */
class SpiralTreeTest {

    /** Room for a tile with its name: half its width, above its middle, and below it. */
    private static final int HALF_WIDTH = 24;
    private static final int ABOVE = 14;
    private static final int BELOW = 23;

    private static final int CENTER_X = StyleBackdrop.CENTER_X;
    private static final int CENTER_Y = StyleBackdrop.CENTER_Y;

    private static Diagram tree(int... parents) {
        return SpiralTree.place(parents, CENTER_X, CENTER_Y, SorceryBookScreen.SPIRAL_X, SorceryBookScreen.SPIRAL_Y);
    }

    private static Diagram theStyle() {
        return tree(StepNode.parents(StylePage.nodes(StyleProgress.EMPTY)));
    }

    private static void assertRoomForEveryNode(Diagram tree) {
        for (int a = 0; a < tree.size(); a++) {
            assertTrue(tree.x()[a] - HALF_WIDTH >= 0 && tree.x()[a] + HALF_WIDTH <= Backdrop.WIDTH, "node " + a + " leaves the page");
            assertTrue(tree.y()[a] - ABOVE >= 21 && tree.y()[a] + BELOW <= Backdrop.HEIGHT - 12, "node " + a + " leaves the page");
            for (int b = a + 1; b < tree.size(); b++) {
                boolean apart = Math.abs(tree.x()[a] - tree.x()[b]) >= 2 * HALF_WIDTH
                        || Math.abs(tree.y()[a] - tree.y()[b]) >= ABOVE + BELOW;
                assertTrue(apart, "nodes " + a + " and " + b + " lie on each other");
            }
        }
    }

    @Test
    void everyStepOfTheStyleHasRoomOnThePage() {
        assertRoomForEveryNode(theStyle());
    }

    @Test
    void theFirstStepIsTheMiddleAndTheOthersWindOutwards() {
        Diagram tree = theStyle();
        assertEquals(CENTER_X, tree.x()[0]);
        assertEquals(CENTER_Y, tree.y()[0]);

        double before = 0.0;
        for (int i = 1; i < tree.size(); i++) {
            double x = (tree.x()[i] - CENTER_X) / (double) SorceryBookScreen.SPIRAL_X;
            double y = (tree.y()[i] - CENTER_Y) / (double) SorceryBookScreen.SPIRAL_Y;
            double out = Math.hypot(x, y);
            assertTrue(out > before + 0.05, "step " + i + " is not further out than the one before it");
            before = out;
        }
    }

    @Test
    void aLinkRunsWithoutGapsFromStepToStep() {
        Diagram tree = theStyle();
        assertEquals(tree.size() - 1, tree.links().size());
        for (Diagram.Link link : tree.links()) {
            int last = link.length() - 1;
            assertEquals(tree.x()[link.from()], link.x()[0]);
            assertEquals(tree.y()[link.from()], link.y()[0]);
            assertEquals(tree.x()[link.to()], link.x()[last]);
            assertEquals(tree.y()[link.to()], link.y()[last]);
            for (int i = 1; i <= last; i++) {
                assertTrue(Math.abs(link.x()[i] - link.x()[i - 1]) <= 1 && Math.abs(link.y()[i] - link.y()[i - 1]) <= 1,
                        "a gap at pixel " + i);
            }
        }
    }

    /** No fork is in v0.1. This shows that one finds its place by itself, after any step but the first. */
    @Test
    void aForkStartsAnArmOfItsOwn() {
        Diagram without = tree(-1, 0, 1, 2, 3);
        for (int from = 1; from <= 3; from++) {
            Diagram tree = tree(-1, 0, 1, 2, 3, from);

            assertRoomForEveryNode(tree);
            assertEquals(5, tree.links().size());
            for (int i = 0; i < without.size(); i++) {
                assertEquals(without.x()[i], tree.x()[i], "a fork must not move the steps that were there");
                assertEquals(without.y()[i], tree.y()[i], "a fork must not move the steps that were there");
            }
        }
        assertRoomForEveryNode(tree(-1, 0, 1, 2, 3, 2, 3)); // two forks
        assertRoomForEveryNode(tree(-1, 0, 1, 2, 3, 2, 5)); // a branch of two steps
    }

    @Test
    void oneStepAloneIsADiagramToo() {
        assertEquals(1, tree(-1).size());
        assertTrue(tree(-1).links().isEmpty());
    }
}
