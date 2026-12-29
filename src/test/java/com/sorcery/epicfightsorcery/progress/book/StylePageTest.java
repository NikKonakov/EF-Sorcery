package com.sorcery.epicfightsorcery.progress.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.progress.book.StepNode.GoalView;
import com.sorcery.epicfightsorcery.progress.book.StepNode.State;
import java.util.List;
import org.junit.jupiter.api.Test;

/** What the Style tab shows at each step, and above all what it keeps to itself. */
class StylePageTest {

    private static final int LAG = 0;
    private static final int ECHO = 1;
    private static final int RHYTHM = 2;
    private static final int MASTERY = 3;
    private static final int UNKNOWN = 4;

    private static StyleProgress at(int step, int count, int goal, boolean showAll) {
        return new StyleProgress(step, count, goal, 12, 60, showAll, false);
    }

    private static List<State> states(List<StepNode> nodes) {
        return nodes.stream().map(StepNode::state).toList();
    }

    @Test
    void aNewSorcererHasLagAndOneNextGoal() {
        List<StepNode> nodes = StylePage.nodes(at(LAG, 0, 5, false));

        assertEquals(List.of(State.EARNED, State.NEXT, State.LOCKED, State.LOCKED, State.LOCKED), states(nodes));
        assertEquals("book.epicfight_sorcery.style_step.lag.desc", nodes.get(LAG).descriptionKey());
        assertEquals(GoalView.NONE, nodes.get(LAG).goalView());

        StepNode next = nodes.get(ECHO);
        assertEquals(GoalView.COUNTED, next.goalView());
        assertEquals("book.epicfight_sorcery.style_goal.impact_kills", next.goalKey());
        assertEquals(0, next.count());
        assertEquals(5, next.goal());
        assertNull(next.descriptionKey(), "what a step gives is read once it is earned");
    }

    @Test
    void theSecondWayIsShownOnTheNextStepOnly() {
        List<StepNode> nodes = StylePage.nodes(at(ECHO, 2, 6, false));

        for (int i = 0; i < nodes.size(); i++) {
            assertEquals(i == RHYTHM, nodes.get(i).showsMinutes(), "step " + i);
        }
        assertEquals(12, nodes.get(RHYTHM).minutes());
        assertEquals(60, nodes.get(RHYTHM).minutesGoal());
    }

    @Test
    void aLaterStepShowsItsNameAndHidesItsGoal() {
        StepNode later = StylePage.nodes(at(LAG, 0, 5, false)).get(MASTERY);

        assertEquals("book.epicfight_sorcery.style_step.mastery", later.nameKey());
        assertEquals(GoalView.MARKS, later.goalView());
        assertNull(later.goalKey(), "the hidden goal must not travel with the node");
        assertNull(later.descriptionKey());
        assertEquals(0, later.goal());
    }

    @Test
    void whenAStepIsEarnedTheNextPadlockOpensAndCountsFromZero() {
        assertEquals(5, StylePage.nodes(at(LAG, 5, 5, false)).get(ECHO).count());

        List<StepNode> nodes = StylePage.nodes(at(ECHO, 0, 6, false));

        assertEquals(List.of(State.EARNED, State.EARNED, State.NEXT, State.LOCKED, State.LOCKED), states(nodes));
        assertEquals(GoalView.COUNTED, nodes.get(RHYTHM).goalView());
        assertEquals("book.epicfight_sorcery.style_goal.special_kills", nodes.get(RHYTHM).goalKey());
        assertEquals(0, nodes.get(RHYTHM).count());
        assertEquals(6, nodes.get(RHYTHM).goal());
    }

    @Test
    void theUnknownStepHidesItsNameTooUntilHeHasIt() {
        for (int step = LAG; step <= MASTERY; step++) {
            for (boolean showAll : new boolean[] {false, true}) {
                StepNode unknown = StylePage.nodes(at(step, 0, 5, showAll)).get(UNKNOWN);
                assertEquals(State.LOCKED, unknown.state());
                assertTrue(unknown.nameHidden());
                assertEquals(GoalView.MARKS, unknown.goalView());
                assertNull(unknown.goalKey());
                assertNull(unknown.descriptionKey());
                assertFalse(unknown.showsMinutes());
            }
        }
        StepNode open = StylePage.nodes(at(UNKNOWN, 0, 0, false)).get(UNKNOWN);
        assertEquals(State.EARNED, open.state());
        assertEquals("book.epicfight_sorcery.style_step.black_flash", open.nameKey());
        assertEquals("book.epicfight_sorcery.style_step.black_flash.desc", open.descriptionKey());
        assertEquals(GoalView.NONE, open.goalView());
    }

    @Test
    void atMasteryNothingIsNext() {
        assertEquals(List.of(State.EARNED, State.EARNED, State.EARNED, State.EARNED, State.LOCKED),
                states(StylePage.nodes(at(MASTERY, 0, 0, false))));
    }

    @Test
    void showEverythingPutsLaterGoalsInWordsAndKeepsThePadlocks() {
        List<StepNode> nodes = StylePage.nodes(at(LAG, 1, 5, true));

        assertEquals(State.LOCKED, nodes.get(RHYTHM).state());
        assertEquals(GoalView.WORDS, nodes.get(RHYTHM).goalView());
        assertEquals("book.epicfight_sorcery.style_goal.special_kills", nodes.get(RHYTHM).goalKey());
        assertEquals("book.epicfight_sorcery.style_goal.cursed_kill", nodes.get(MASTERY).goalKey());
        assertEquals(GoalView.COUNTED, nodes.get(ECHO).goalView());
    }

    @Test
    void everyStepIsJoinedToTheOneBeforeIt() {
        List<StepNode> nodes = StylePage.nodes(at(LAG, 0, 5, false));

        for (int i = 0; i < nodes.size(); i++) {
            assertEquals(i - 1, nodes.get(i).parent(), "step " + i);
        }
    }

    @Test
    void aMisspeltLinkFailsAtOnce() {
        List<BookStep> wrong = List.of(StepBuilder.step("lag").build(), StepBuilder.step("echo").after("lagg").build());

        assertThrows(IllegalArgumentException.class, () -> StylePage.nodes(wrong, at(LAG, 0, 5, false)));
    }

    @Test
    void aForkOpensEveryWayFromAnEarnedStep() {
        List<BookStep> fork = List.of(
                StepBuilder.step("lag").build(),
                StepBuilder.step("echo").after("lag").goal("impact_kills").build(),
                StepBuilder.step("rhythm").after("lag").goal("special_kills").build(),
                StepBuilder.step("mastery").after("rhythm").goal("cursed_kill").build());

        List<StepNode> nodes = StylePage.nodes(fork, at(LAG, 0, 5, false));

        assertEquals(List.of(State.EARNED, State.NEXT, State.NEXT, State.LOCKED), states(nodes));
    }

    /** A ladder with a goal marked .secret(), which v0.1 has only on the ??? step. */
    private static final List<BookStep> WITH_A_SECRET = List.of(
            StepBuilder.step("lag").build(),
            StepBuilder.step("echo").after("lag").goal("impact_kills").secret().build(),
            StepBuilder.step("rhythm").after("echo").goal("special_kills").build());

    @Test
    void aSecretGoalStaysHiddenAlsoWhenItIsTheNextOne() {
        StepNode next = StylePage.nodes(WITH_A_SECRET, at(LAG, 3, 5, false)).get(ECHO);

        assertEquals(State.NEXT, next.state());
        assertNotNull(next.nameKey());
        assertEquals(GoalView.MARKS, next.goalView());
        assertNull(next.goalKey());
        assertEquals(0, next.count(), "a count would give a secret goal away");
        assertEquals(0, next.goal());
    }

    @Test
    void aSecretGoalTurnsIntoWordsOnceItIsDone() {
        StepNode earned = StylePage.nodes(WITH_A_SECRET, at(ECHO, 0, 6, false)).get(ECHO);

        assertEquals(State.EARNED, earned.state());
        assertEquals(GoalView.WORDS, earned.goalView());
        assertEquals("book.epicfight_sorcery.style_goal.impact_kills", earned.goalKey());
    }

    @Test
    void showEverythingShowsASecretGoalToo() {
        StepNode next = StylePage.nodes(WITH_A_SECRET, at(LAG, 3, 5, true)).get(ECHO);

        assertEquals(GoalView.COUNTED, next.goalView());
        assertEquals(3, next.count());
    }

    @Test
    void theBuilderMarksSecretGoals() {
        assertFalse(StepBuilder.step("echo").goal("impact_kills").build().secretGoal());
        assertTrue(StepBuilder.step("echo").goal("impact_kills").secret().build().secretGoal());
        assertTrue(StepBuilder.nameless("black_flash").build().secretGoal());
        assertFalse(StepBuilder.step("lag").build().hasGoal());
    }

    @Test
    void beforeTheServerHasSentNumbersNoCountIsShown() {
        StepNode next = StylePage.nodes(StyleProgress.EMPTY).get(ECHO);

        assertEquals(GoalView.WORDS, next.goalView());
        assertFalse(next.showsMinutes());
    }

    @Test
    void numbersOutOfRangeArePulledIn() {
        StyleProgress progress = new StyleProgress(-1, 7, 5, 99, 60, false, false);

        assertEquals(0, progress.step());
        assertEquals(5, progress.count());
        assertEquals(60, progress.combatMinutes());
        assertEquals(new StyleProgress(0, 0, 0, 0, 0, false, false), new StyleProgress(0, 3, -5, 3, -5, false, false));
    }

    @Test
    void theStepsOfThePageStandInTheOrderOfTheStepsInThePlayerData() {
        // BookState puts StyleStep.place() into StyleProgress.step(), so the two lists must agree.
        StyleStep[] steps = StyleStep.values();
        for (StyleStep step : steps) {
            assertEquals(step.id(), StylePage.LADDER.get(step.place()).id(), "place " + step.place());
        }
        assertEquals(steps.length, StylePage.LADDER.size());
        // Only the last one keeps its name to itself.
        for (BookStep step : StylePage.LADDER) {
            assertEquals(step.id().equals(StyleStep.BLACK_FLASH.id()), step.nameless(), step.id());
        }
    }
}
