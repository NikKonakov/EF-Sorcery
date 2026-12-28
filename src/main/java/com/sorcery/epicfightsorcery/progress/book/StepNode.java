package com.sorcery.epicfightsorcery.progress.book;

import java.util.List;

/**
 * One node of the diagram on the Style page or the Cursed Energy page, with its hint, ready to draw.
 * <p>
 * What the player may not know yet is not in here: a hidden name or goal is null, never a key
 * with a "do not draw" flag beside it. So the drawing code has nothing it could show by mistake.
 *
 * @param parent         the place of the node that leads to this one, or -1 when it starts the diagram or an arm of it
 * @param state          where the step stands for this player; it decides the icon
 * @param nameKey        the step's name, or null when it is drawn as question marks
 * @param descriptionKey what the step gives; null until it is earned
 * @param goalView       how the hint shows the goal
 * @param goalKey        the goal in words; null when the goal is not shown in words
 * @param count          how much of the goal is done; only with {@link GoalView#COUNTED}
 * @param goal           how much the goal asks for; only with {@link GoalView#COUNTED}
 * @param minutes        minutes in real fights, the second way to the step
 * @param minutesGoal    how many minutes open the step; 0 when the hint does not show the second way
 */
public record StepNode(int parent, State state, String nameKey, String descriptionKey, GoalView goalView,
                        String goalKey, int count, int goal, int minutes, int minutesGoal) {

    /** Where a step stands for the player. */
    public enum State {
        /** The player has it. */
        EARNED,
        /** The one the player is working on. */
        NEXT,
        /** Behind a padlock: a later step, or the ??? step. */
        LOCKED
    }

    /** How a hint shows the goal of its step. */
    public enum GoalView {
        /** Not at all: the step is earned, or it has no goal. */
        NONE,
        /** Like a quest, with the count: "Kills by the second impact: 0 of 5". */
        COUNTED,
        /** In words, without a count. */
        WORDS,
        /** As living question marks. */
        MARKS
    }

    /** For each node the place of the one that leads to it, as the diagram's layout asks for it. */
    public static int[] parents(List<StepNode> nodes) {
        return nodes.stream().mapToInt(StepNode::parent).toArray();
    }

    public boolean nameHidden() {
        return this.nameKey == null;
    }

    /** True when the hint also shows the second way: minutes in real fights. */
    public boolean showsMinutes() {
        return this.minutesGoal > 0;
    }
}
