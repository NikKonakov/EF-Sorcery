package com.sorcery.epicfightsorcery.book;

import java.util.ArrayList;
import java.util.List;

import com.sorcery.epicfightsorcery.book.StyleRow.GoalView;
import com.sorcery.epicfightsorcery.book.StyleRow.State;

/**
 * Decides what a player sees on the Style tab, in plain Java.
 * <p>
 * The page works like a list of quests: what is earned, the one next goal with its count, and
 * padlocks. {@link #rows} turns the ladder and the player's numbers into lines; the screen in
 * {@code client/book} only draws them.
 */
public final class StylePage {

    /** The style ladder, first step first. A step's place in this list is {@link StyleProgress#step}. */
    public static final List<BookStep> LADDER = List.of(
            StepBuilder.step("lag").build(),
            StepBuilder.step("echo").goal("impact_kills").build(),
            StepBuilder.step("rhythm").goal("clean_series").build(),
            StepBuilder.step("mastery").goal("cursed_kill").build(),
            StepBuilder.nameless().build());

    /** The lines of the page for this player, one per step of the ladder. */
    public static List<StyleRow> rows(StyleProgress progress) {
        return rows(LADDER, progress);
    }

    static List<StyleRow> rows(List<BookStep> ladder, StyleProgress progress) {
        List<StyleRow> rows = new ArrayList<>();
        for (int i = 0; i < ladder.size(); i++) {
            BookStep step = ladder.get(i);
            State state = stateOf(step, i, progress.step());
            GoalView view = goalView(step, state, progress);
            boolean inWords = view == GoalView.COUNTED || view == GoalView.WORDS;
            boolean counted = view == GoalView.COUNTED;
            boolean next = state == State.NEXT;
            rows.add(new StyleRow(
                    state,
                    step.nameless() ? null : step.nameKey(),
                    state == State.EARNED ? step.descriptionKey() : null,
                    view,
                    inWords ? step.goalKey() : null,
                    counted ? progress.count() : 0,
                    counted ? progress.goal() : 0,
                    next ? progress.combatMinutes() : 0,
                    next ? progress.combatMinutesGoal() : 0));
        }
        return List.copyOf(rows);
    }

    private static State stateOf(BookStep step, int place, int playerStep) {
        if (step.nameless()) {
            // It cannot be earned, so it never becomes the next goal either.
            return State.LOCKED;
        }
        if (place <= playerStep) {
            return State.EARNED;
        }
        return place == playerStep + 1 ? State.NEXT : State.LOCKED;
    }

    /**
     * Two kinds of hidden goals meet here. The goal of a later step turns into words when its
     * turn comes. A goal marked {@link StepBuilder#secret()} waits until the player has done it.
     */
    private static GoalView goalView(BookStep step, State state, StyleProgress progress) {
        if (!step.hasGoal()) {
            // The ??? line has no goal written down anywhere; its hint shows question marks.
            return step.secretGoal() ? GoalView.MARKS : GoalView.NONE;
        }
        return switch (state) {
            case EARNED -> step.secretGoal() ? GoalView.WORDS : GoalView.NONE;
            case NEXT -> step.secretGoal() && !progress.showAll() ? GoalView.MARKS
                    : progress.goal() > 0 ? GoalView.COUNTED : GoalView.WORDS;
            case LOCKED -> progress.showAll() ? GoalView.WORDS : GoalView.MARKS;
        };
    }

    private StylePage() {
    }
}
