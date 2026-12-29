package com.sorcery.epicfightsorcery.progress.book;

import java.util.ArrayList;
import java.util.List;

import com.sorcery.epicfightsorcery.progress.book.StepNode.GoalView;
import com.sorcery.epicfightsorcery.progress.book.StepNode.State;

/**
 * Decides what a player sees on the Style tab, in plain Java.
 * <p>
 * The page works like a map of quests: what is earned, the one next goal with its count, and
 * padlocks. {@link #nodes} turns the steps and the player's numbers into the nodes of a diagram;
 * the screen in {@code client/book} only draws them.
 */
public final class StylePage {

    /**
     * The steps, first one first. A step's place in this list is {@link StyleProgress#step}, and a step
     * stands after the one that leads to it.
     */
    public static final List<BookStep> LADDER = List.of(
            StepBuilder.step("lag").build(),
            StepBuilder.step("echo").after("lag").goal("impact_kills").build(),
            StepBuilder.step("rhythm").after("echo").goal("special_kills").build(),
            StepBuilder.step("mastery").after("rhythm").goal("cursed_kill").build(),
            StepBuilder.nameless("black_flash").after("mastery").build());

    /** The nodes of the diagram for this player, one per step, in the order of {@link #LADDER}. */
    public static List<StepNode> nodes(StyleProgress progress) {
        return nodes(LADDER, progress);
    }

    static List<StepNode> nodes(List<BookStep> ladder, StyleProgress progress) {
        List<StepNode> nodes = new ArrayList<>();
        for (int i = 0; i < ladder.size(); i++) {
            BookStep step = ladder.get(i);
            int parent = placeOf(ladder, step.after());
            State state = stateOf(step, i, parent, progress.step());
            GoalView view = goalView(step, state, progress);
            boolean inWords = view == GoalView.COUNTED || view == GoalView.WORDS;
            boolean counted = view == GoalView.COUNTED;
            boolean next = state == State.NEXT;
            nodes.add(new StepNode(
                    parent,
                    state,
                    step.nameless() && state != State.EARNED ? null : step.nameKey(),
                    state == State.EARNED ? step.descriptionKey() : null,
                    view,
                    inWords ? step.goalKey() : null,
                    counted ? progress.count() : 0,
                    counted ? progress.goal() : 0,
                    next ? progress.combatMinutes() : 0,
                    next ? progress.combatMinutesGoal() : 0));
        }
        return List.copyOf(nodes);
    }

    /** -1 for the start of the diagram, which comes after nothing. A misspelt id fails at once. */
    private static int placeOf(List<BookStep> ladder, String id) {
        if (id.isEmpty()) {
            return -1;
        }
        for (int i = 0; i < ladder.size(); i++) {
            if (ladder.get(i).id().equals(id)) {
                return i;
            }
        }
        throw new IllegalArgumentException("No step has the id \"" + id + "\"");
    }

    private static State stateOf(BookStep step, int place, int parent, int playerStep) {
        if (place <= playerStep) {
            return State.EARNED;
        }
        if (step.nameless()) {
            // It comes by itself, so it never becomes the next goal.
            return State.LOCKED;
        }
        // The way to a step is open once the step that leads to it is earned.
        return parent <= playerStep ? State.NEXT : State.LOCKED;
    }

    /**
     * Two kinds of hidden goals meet here. The goal of a later step turns into words when its
     * turn comes. A goal marked {@link StepBuilder#secret()} waits until the player has done it.
     */
    private static GoalView goalView(BookStep step, State state, StyleProgress progress) {
        if (!step.hasGoal()) {
            // The ??? step has no goal written down anywhere; as long as it is closed its hint shows question marks.
            return step.secretGoal() && state != State.EARNED ? GoalView.MARKS : GoalView.NONE;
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
