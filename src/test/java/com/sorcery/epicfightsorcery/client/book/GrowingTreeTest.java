package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.book.backdrop.Backdrop;
import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import com.sorcery.epicfightsorcery.progress.book.BookState;
import com.sorcery.epicfightsorcery.progress.book.StepNode;
import com.sorcery.epicfightsorcery.progress.book.StyleProgress;
import com.sorcery.epicfightsorcery.progress.book.TreeNode;
import com.sorcery.epicfightsorcery.progress.book.TrialsPage;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The tree stands on the foot of the page, grows upwards, and leaves room for its panes and texts. */
class GrowingTreeTest {

    private static final int MIDDLE = Backdrop.WIDTH / 2;
    private static final int GROUND = TrialsView.GROUND;
    /** Half of a large pane, and the least width a text beside it needs. */
    private static final int HALF = 14;
    private static final int TEXT = 60;
    /** The name of a branch stands above its highest pane, and the title of the page ends here. */
    private static final int NAME = 9;
    private static final int TITLE_ENDS = 20;

    private static GrowingTree tree(int... parents) {
        return GrowingTree.place(parents, MIDDLE, GROUND);
    }

    private static GrowingTree trials(boolean byRelic) {
        BookState player = new BookState(SorceryPath.SORCERER, !byRelic, Set.of(CeStep.REINFORCEMENT), StyleProgress.EMPTY,
                FightingStyle.DEFAULT, byRelic, false, false);
        return tree(TrialsPage.of(player).nodes().stream().map(TreeNode::step).mapToInt(StepNode::parent).toArray());
    }

    private static void assertRoomForEveryPane(GrowingTree tree) {
        int[] x = tree.diagram().x();
        int[] y = tree.diagram().y();
        for (int a = 0; a < x.length; a++) {
            assertTrue(y[a] - HALF - NAME >= TITLE_ENDS && y[a] + HALF <= GROUND, "node " + a + " leaves the page");
            int text = tree.side()[a] < 0 ? x[a] - HALF : Backdrop.WIDTH - x[a] - HALF;
            assertTrue(tree.side()[a] == 0 || text >= TEXT, "node " + a + " has no room for its text");
            for (int b = a + 1; b < x.length; b++) {
                // The panes have six sides, so two of them may come closer at their corners than two squares.
                assertTrue(Math.hypot(x[a] - x[b], y[a] - y[b]) >= 2 * HALF, "nodes " + a + " and " + b + " lie on each other");
            }
        }
    }

    @Test
    void everyTrialHasRoomOnThePage() {
        assertRoomForEveryPane(trials(true));
        assertRoomForEveryPane(trials(false));
    }

    @Test
    void theBranchesGoLeftUpAndRight() {
        GrowingTree tree = trials(true);
        assertEquals(1, tree.fork());
        assertTrue(tree.onTrunk(0) && tree.onTrunk(1));
        assertFalse(tree.onTrunk(2));
        assertEquals(List.of(-1, -1, -1, 0, 0, 0, 1, 1), Arrays.stream(tree.side()).skip(2).boxed().toList());
        assertEquals(4, tree.tip()[2], "the name of the left branch stands above its third node");
        assertEquals(7, tree.tip()[5]);
        assertEquals(9, tree.tip()[8]);
        for (int i = 0; i < tree.diagram().size(); i++) {
            assertEquals(tree.side()[i] < 0, tree.diagram().x()[i] < MIDDLE && tree.side()[i] != 0, "node " + i);
        }
    }

    @Test
    void aWayRunsWithoutGapsAndTheFirstOneComesOutOfTheGround() {
        for (GrowingTree tree : List.of(trials(true), trials(false))) {
            Diagram diagram = tree.diagram();
            assertEquals(diagram.size(), diagram.links().size());
            for (Diagram.Link way : diagram.links()) {
                int last = way.length() - 1;
                assertEquals(way.from() < 0 ? MIDDLE : diagram.x()[way.from()], way.x()[0]);
                assertEquals(way.from() < 0 ? GROUND : diagram.y()[way.from()], way.y()[0]);
                assertEquals(diagram.x()[way.to()], way.x()[last]);
                assertEquals(diagram.y()[way.to()], way.y()[last]);
                for (int i = 1; i <= last; i++) {
                    assertTrue(Math.abs(way.x()[i] - way.x()[i - 1]) <= 1 && Math.abs(way.y()[i] - way.y()[i - 1]) <= 1,
                            "a gap on the way to " + way.to());
                }
            }
        }
    }

    /** For a later page with a tree of its own, such as the innate techniques. */
    @Test
    void otherTreesFindTheirPlacesToo() {
        assertRoomForEveryPane(tree(-1));
        assertRoomForEveryPane(tree(-1, 0));
        assertRoomForEveryPane(tree(-1, 0, 0)); // two branches
        assertRoomForEveryPane(tree(-1, 0, 1, 1, 2, 3));
    }

    /** Better a clear word in a test than two goals on one spot. */
    @Test
    void aTreeThatDoesNotFitIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> tree(-1, 0, 0, 1, 1), "a second fork");
        assertThrows(IllegalArgumentException.class, () -> tree(-1, 0, 0, 0, 0), "four branches");
        assertThrows(IllegalArgumentException.class, () -> tree(-1, 0, 0, 1, 3, 4), "four goals on a branch");
        assertThrows(IllegalArgumentException.class, () -> tree(-1, 0, 1), "a trunk of three");
    }
}
