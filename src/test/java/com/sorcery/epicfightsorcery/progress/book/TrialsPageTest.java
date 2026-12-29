package com.sorcery.epicfightsorcery.progress.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import com.sorcery.epicfightsorcery.progress.book.StepNode.State;
import com.sorcery.epicfightsorcery.progress.feat.Feat;
import com.sorcery.epicfightsorcery.progress.feat.Feats;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The Trials page tells the next deed of each branch and no more, and its light follows what is done. */
class TrialsPageTest {

    private static final int LAST = 3; // Mastery on StylePage.LADDER

    private static BookState human(boolean relicEaten) {
        return new BookState(SorceryPath.HUMAN, false, Set.of(), StyleProgress.EMPTY, FightingStyle.DEFAULT, relicEaten, false, false);
    }

    /** @param byRelic false for a player who picked the path in the book */
    private static BookState sorcerer(boolean byRelic, int step, int count, int goal, int minutes, boolean guard) {
        return new BookState(SorceryPath.SORCERER, !byRelic,
            guard ? Set.of(CeStep.REINFORCEMENT, CeStep.CE_GUARD) : Set.of(CeStep.REINFORCEMENT),
            new StyleProgress(step, count, goal, minutes, step == LAST ? 0 : 60, false, false), FightingStyle.DEFAULT, byRelic, false, false);
    }

    /** The players of the page's whole life, from the first look to the last deed. */
    private static List<BookState> everyPlayer() {
        List<BookState> players = new ArrayList<>(List.of(human(false), human(true)));
        for (boolean byRelic : new boolean[] {true, false}) {
            for (int step = 0; step <= LAST; step++) {
                players.add(sorcerer(byRelic, step, 0, step == LAST ? 0 : 5, 0, false));
                players.add(sorcerer(byRelic, step, 0, step == LAST ? 0 : 5, 0, true));
            }
        }
        return players;
    }

    static List<TreeNode> everyNode() {
        return everyPlayer().stream().flatMap(player -> TrialsPage.of(player).nodes().stream()).toList();
    }

    private static List<String> named(TrialsPage page, State state) {
        return page.nodes().stream().map(TreeNode::step).filter(step -> step.state() == state && step.nameKey() != null)
            .map(step -> step.nameKey().substring("feat.epicfight_sorcery.".length())).toList();
    }

    @Test
    void aNewPlayerIsToldOneThing() {
        TrialsPage page = TrialsPage.of(human(false));
        assertEquals(List.of("cursed_meal"), named(page, State.NEXT));
        assertEquals(List.of(), named(page, State.EARNED));
        assertEquals(0, page.nearest());
        assertEquals(0, page.done());
        assertEquals(6, page.total());
    }

    @Test
    void afterTheRelicTheFightThatAwakensIsNext() {
        TrialsPage page = TrialsPage.of(human(true));
        assertEquals(List.of("cursed_meal"), named(page, State.EARNED));
        assertEquals(List.of("back_from_the_brink"), named(page, State.NEXT));
        assertEquals(0.5, page.trunk());
    }

    @Test
    void aSorcererIsToldTheNextDeedOfEachBranch() {
        TrialsPage page = TrialsPage.of(sorcerer(true, 1, 3, 5, 0, false));
        assertEquals(List.of("cursed_meal", "back_from_the_brink", "style_step_echo"), named(page, State.EARNED));
        assertEquals(List.of("style_step_rhythm", "ce_guard"), named(page, State.NEXT));
        assertEquals("3 of 6", page.done() + " of " + page.total());
        TreeNode next = page.nodes().get(page.nearest());
        assertEquals("feat.epicfight_sorcery.style_step_rhythm", next.step().nameKey());
        assertEquals("3 of 5", next.step().count() + " of " + next.step().goal());
        assertEquals("book.epicfight_sorcery.style_step.rhythm", next.opensKey());
    }

    @Test
    void aPlayerWhoPickedThePathHasNoRelicToEat() {
        TrialsPage page = TrialsPage.of(sorcerer(false, 0, 0, 5, 0, false));
        assertEquals(List.of("chosen_path"), named(page, State.EARNED));
        assertEquals("0 of 4", page.done() + " of " + page.total(), "a choice is not a deed");
        assertEquals(1.0, page.trunk());
    }

    /** Nothing on the page may give away what comes later: no name, no goal and nothing that it opens. */
    @Test
    void whatIsNotNextIsHidden() {
        for (BookState player : everyPlayer()) {
            for (TreeNode node : TrialsPage.of(player).nodes()) {
                if (node.step().state() == State.LOCKED) {
                    assertNull(node.step().nameKey());
                    assertNull(node.step().goalKey());
                    assertNull(node.opensKey());
                    assertNull(node.pageKey());
                } else {
                    assertFalse(node.beyond(), "nobody can reach a place that is not in this version");
                }
            }
        }
    }

    @Test
    void theNearestDeedIsTheFurthestOneAndMinutesCountToo() {
        assertEquals("feat.epicfight_sorcery.style_step_echo", nearest(sorcerer(true, 0, 0, 5, 0, false)));
        assertEquals("feat.epicfight_sorcery.style_step_echo", nearest(sorcerer(true, 0, 0, 5, 40, false)));
        assertEquals("feat.epicfight_sorcery.ce_guard", nearest(sorcerer(true, LAST, 0, 0, 0, false)));
        TrialsPage last = TrialsPage.of(sorcerer(true, LAST, 0, 0, 0, true));
        assertEquals(-1, last.nearest());
        assertTrue(last.allDone());
        assertEquals(40.0 / 60.0, TrialsPage.of(sorcerer(true, 0, 1, 5, 40, false)).nodes().stream()
            .mapToDouble(TreeNode::share).max().orElseThrow());
    }

    /** Today only the fists have a count. This shows that a later branch with one is weighed against them. */
    @Test
    void theFurtherOfTwoCountedDeedsIsNearer() {
        assertEquals(1, TrialsPage.nearest(List.of(counted(1, 5), counted(2, 4))));
        assertEquals(0, TrialsPage.nearest(List.of(counted(2, 4), counted(5, 10))), "the first one when both are as far");
    }

    private static TreeNode counted(int count, int goal) {
        return new TreeNode(new StepNode(-1, State.NEXT, "name", null, StepNode.GoalView.COUNTED, "goal", count, goal, 0, 0),
            null, null, false);
    }

    private static String nearest(BookState player) {
        TrialsPage page = TrialsPage.of(player);
        return page.nodes().get(page.nearest()).step().nameKey();
    }

    /** The author's wish: each deed makes the page a little more golden, on its own side. */
    @Test
    void theLightOfABranchGrowsWithEachDeedAndIsFullAtItsEnd() {
        double before = -1.0;
        for (int step = 0; step <= LAST; step++) {
            TrialsPage page = TrialsPage.of(sorcerer(true, step, 0, step == LAST ? 0 : 5, 0, false));
            assertTrue(page.fists() > before, "step " + step + " adds no light");
            assertEquals(0.0, page.defense());
            assertFalse(page.allDone());
            before = page.fists();
        }
        assertEquals(1.0, before);
        assertEquals(1.0, TrialsPage.of(sorcerer(true, 0, 0, 5, 0, true)).defense());
        assertEquals(0.0, TrialsPage.of(human(true)).fists());
    }

    @Test
    void everyNodeStandsAfterTheOneItGrowsFrom() {
        for (BookState player : everyPlayer()) {
            List<TreeNode> nodes = TrialsPage.of(player).nodes();
            for (int i = 0; i < nodes.size(); i++) {
                int parent = nodes.get(i).step().parent();
                assertTrue(i == 0 ? parent == -1 : parent >= 0 && parent < i, "node " + i + " grows from " + parent);
            }
        }
    }

    /** The toast at the end of a deed and the page must call it by one name. */
    @Test
    void theFeatAndThePageUseTheSameText() {
        assertEquals(Feats.CE_GUARD.nameKey(), BookText.deedKey(CeStep.CE_GUARD));
        assertTrue(EnergyPage.BUILT.stream().skip(1).allMatch(
            step -> Feats.ALL.stream().map(Feat::nameKey).anyMatch(BookText.deedKey(step)::equals)));
    }

    /** Whatever is done or next says what it is, how it is done and what it opens. */
    @Test
    void whatIsNextOrDoneIsTold() {
        for (BookState player : everyPlayer()) {
            List<TreeNode> nodes = TrialsPage.of(player).nodes();
            for (TreeNode node : nodes) {
                if (node.step().state() != State.LOCKED) {
                    String name = node.step().nameKey();
                    assertEquals(name + ".desc", node.step().goalKey());
                    // The first deed only leads to the second, and the choice in the book opens no page of its own.
                    boolean opensAPage = !name.endsWith("cursed_meal") && !name.endsWith("chosen_path");
                    assertEquals(opensAPage, node.opensKey() != null, name);
                    assertEquals(opensAPage, node.pageKey() != null, name);
                }
            }
        }
        TreeNode guard = TrialsPage.of(sorcerer(true, LAST, 0, 0, 0, false)).nodes().stream()
            .filter(node -> node.step().state() == State.NEXT).findFirst().orElseThrow();
        assertEquals("book.epicfight_sorcery.ce_step.ce_guard", guard.opensKey());
        assertEquals("book.epicfight_sorcery.tab.ce", guard.pageKey());
    }
}
