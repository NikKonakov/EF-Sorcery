package com.sorcery.epicfightsorcery.book;

/**
 * One line of the Style tab, with its hint, ready to draw.
 * <p>
 * What the player may not know yet is not in here: a hidden name or goal is null, never a key
 * with a "do not draw" flag beside it. So the drawing code has nothing it could show by mistake.
 *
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
public record StyleRow(State state, String nameKey, String descriptionKey, GoalView goalView, String goalKey,
                       int count, int goal, int minutes, int minutesGoal) {

    /** Where a step stands for the player. */
    public enum State {
        /** The player has it. */
        EARNED("earned"),
        /** The one the player is working on. */
        NEXT("next"),
        /** Behind a padlock: a later step, or the ??? line. */
        LOCKED("locked");

        private final String id;

        State(String id) {
            this.id = id;
        }

        /** The word at the end of the line, for example "Next". */
        public String key() {
            return "book.epicfight_sorcery.style_state." + this.id;
        }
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

    public boolean nameHidden() {
        return this.nameKey == null;
    }

    /** True when the hint also shows the second way: minutes in real fights. */
    public boolean showsMinutes() {
        return this.minutesGoal > 0;
    }
}
