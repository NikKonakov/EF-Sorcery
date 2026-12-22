package com.sorcery.epicfightsorcery.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.book.StyleRow.GoalView;
import com.sorcery.epicfightsorcery.book.StyleRow.State;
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
        return new StyleProgress(step, count, goal, 12, 60, showAll);
    }

    private static List<State> states(List<StyleRow> rows) {
        return rows.stream().map(StyleRow::state).toList();
    }

    @Test
    void aNewSorcererHasLagAndOneNextGoal() {
        List<StyleRow> rows = StylePage.rows(at(LAG, 0, 5, false));

        assertEquals(List.of(State.EARNED, State.NEXT, State.LOCKED, State.LOCKED, State.LOCKED), states(rows));
        assertEquals("book.epicfight_sorcery.style_step.lag.desc", rows.get(LAG).descriptionKey());
        assertEquals(GoalView.NONE, rows.get(LAG).goalView());

        StyleRow next = rows.get(ECHO);
        assertEquals(GoalView.COUNTED, next.goalView());
        assertEquals("book.epicfight_sorcery.style_goal.impact_kills", next.goalKey());
        assertEquals(0, next.count());
        assertEquals(5, next.goal());
        assertNull(next.descriptionKey(), "what a step gives is read once it is earned");
    }

    @Test
    void theSecondWayIsShownOnTheNextStepOnly() {
        List<StyleRow> rows = StylePage.rows(at(ECHO, 2, 6, false));

        for (int i = 0; i < rows.size(); i++) {
            assertEquals(i == RHYTHM, rows.get(i).showsMinutes(), "line " + i);
        }
        assertEquals(12, rows.get(RHYTHM).minutes());
        assertEquals(60, rows.get(RHYTHM).minutesGoal());
    }

    @Test
    void aLaterStepShowsItsNameAndHidesItsGoal() {
        StyleRow later = StylePage.rows(at(LAG, 0, 5, false)).get(MASTERY);

        assertEquals("book.epicfight_sorcery.style_step.mastery", later.nameKey());
        assertEquals(GoalView.MARKS, later.goalView());
        assertNull(later.goalKey(), "the hidden goal must not travel with the line");
        assertNull(later.descriptionKey());
        assertEquals(0, later.goal());
    }

    @Test
    void whenAStepIsEarnedTheNextPadlockOpensAndCountsFromZero() {
        assertEquals(5, StylePage.rows(at(LAG, 5, 5, false)).get(ECHO).count());

        List<StyleRow> rows = StylePage.rows(at(ECHO, 0, 6, false));

        assertEquals(List.of(State.EARNED, State.EARNED, State.NEXT, State.LOCKED, State.LOCKED), states(rows));
        assertEquals(GoalView.COUNTED, rows.get(RHYTHM).goalView());
        assertEquals("book.epicfight_sorcery.style_goal.clean_series", rows.get(RHYTHM).goalKey());
        assertEquals(0, rows.get(RHYTHM).count());
        assertEquals(6, rows.get(RHYTHM).goal());
    }

    @Test
    void theUnknownLineHidesItsNameTooAndNeverOpens() {
        for (int step = LAG; step <= MASTERY; step++) {
            for (boolean showAll : new boolean[] {false, true}) {
                StyleRow unknown = StylePage.rows(at(step, 0, 5, showAll)).get(UNKNOWN);
                assertEquals(State.LOCKED, unknown.state());
                assertTrue(unknown.nameHidden());
                assertEquals(GoalView.MARKS, unknown.goalView());
                assertNull(unknown.goalKey());
                assertNull(unknown.descriptionKey());
                assertFalse(unknown.showsMinutes());
            }
        }
    }

    @Test
    void atMasteryNothingIsNext() {
        assertEquals(List.of(State.EARNED, State.EARNED, State.EARNED, State.EARNED, State.LOCKED),
                states(StylePage.rows(at(MASTERY, 0, 0, false))));
    }

    @Test
    void showEverythingPutsLaterGoalsInWordsAndKeepsThePadlocks() {
        List<StyleRow> rows = StylePage.rows(at(LAG, 1, 5, true));

        assertEquals(State.LOCKED, rows.get(RHYTHM).state());
        assertEquals(GoalView.WORDS, rows.get(RHYTHM).goalView());
        assertEquals("book.epicfight_sorcery.style_goal.clean_series", rows.get(RHYTHM).goalKey());
        assertEquals("book.epicfight_sorcery.style_goal.cursed_kill", rows.get(MASTERY).goalKey());
        assertEquals(GoalView.COUNTED, rows.get(ECHO).goalView());
    }

    /** A ladder with a goal marked .secret(), which v0.1 has only on the ??? line. */
    private static final List<BookStep> WITH_A_SECRET = List.of(
            StepBuilder.step("lag").build(),
            StepBuilder.step("echo").goal("impact_kills").secret().build(),
            StepBuilder.step("rhythm").goal("clean_series").build());

    @Test
    void aSecretGoalStaysHiddenAlsoWhenItIsTheNextOne() {
        StyleRow next = StylePage.rows(WITH_A_SECRET, at(LAG, 3, 5, false)).get(ECHO);

        assertEquals(State.NEXT, next.state());
        assertNotNull(next.nameKey());
        assertEquals(GoalView.MARKS, next.goalView());
        assertNull(next.goalKey());
        assertEquals(0, next.count(), "a count would give a secret goal away");
        assertEquals(0, next.goal());
    }

    @Test
    void aSecretGoalTurnsIntoWordsOnceItIsDone() {
        StyleRow earned = StylePage.rows(WITH_A_SECRET, at(ECHO, 0, 6, false)).get(ECHO);

        assertEquals(State.EARNED, earned.state());
        assertEquals(GoalView.WORDS, earned.goalView());
        assertEquals("book.epicfight_sorcery.style_goal.impact_kills", earned.goalKey());
    }

    @Test
    void showEverythingShowsASecretGoalToo() {
        StyleRow next = StylePage.rows(WITH_A_SECRET, at(LAG, 3, 5, true)).get(ECHO);

        assertEquals(GoalView.COUNTED, next.goalView());
        assertEquals(3, next.count());
    }

    @Test
    void theBuilderMarksSecretGoals() {
        assertFalse(StepBuilder.step("echo").goal("impact_kills").build().secretGoal());
        assertTrue(StepBuilder.step("echo").goal("impact_kills").secret().build().secretGoal());
        assertTrue(StepBuilder.nameless().build().secretGoal());
        assertFalse(StepBuilder.step("lag").build().hasGoal());
    }

    @Test
    void beforeTheServerHasSentNumbersNoCountIsShown() {
        StyleRow next = StylePage.rows(StyleProgress.EMPTY).get(ECHO);

        assertEquals(GoalView.WORDS, next.goalView());
        assertFalse(next.showsMinutes());
    }

    @Test
    void numbersOutOfRangeArePulledIn() {
        StyleProgress progress = new StyleProgress(-1, 7, 5, 99, 60, false);

        assertEquals(0, progress.step());
        assertEquals(5, progress.count());
        assertEquals(60, progress.combatMinutes());
        assertEquals(new StyleProgress(0, 0, 0, 0, 0, false), new StyleProgress(0, 3, -5, 3, -5, false));
    }

    @Test
    void theStandInWalksThroughEveryStateAndBackToTheFirst() {
        int first = StandInStyle.number();
        for (int i = 0; i < StandInStyle.count(); i++) {
            StandInStyle.next();
        }
        assertEquals(first, StandInStyle.number());
        for (int step = LAG; step <= MASTERY; step++) {
            int wanted = step;
            assertTrue(StandInStyle.STATES.stream().anyMatch(state -> state.step() == wanted), "step " + step);
        }
    }
}
