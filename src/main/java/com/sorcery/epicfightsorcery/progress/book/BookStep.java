package com.sorcery.epicfightsorcery.progress.book;

/**
 * One step of the style as the book describes it: which texts it has, which step leads to it, and
 * what is kept from the player. Written with {@link StepBuilder}; the list is in {@link StylePage#LADDER}.
 * <p>
 * It holds no numbers and no rules. How far the player is comes in {@link StyleProgress}.
 *
 * @param id         the last word of the step's text keys, for example "echo"
 * @param after      the id of the step that leads to this one, or empty for the first step
 * @param goalId     the last word of the goal's text key, or empty when the step has no goal
 *                   (the first step, which every Sorcerer has, and the ??? step)
 * @param secretGoal true when the goal stays question marks until the player has done it
 * @param nameless   true for the ??? step: its name is hidden too until he has it, and nothing says how it is earned
 */
public record BookStep(String id, String after, String goalId, boolean secretGoal, boolean nameless) {

    /** For example "book.epicfight_sorcery.style_step.echo". */
    public String nameKey() {
        return "book.epicfight_sorcery.style_step." + this.id;
    }

    /** The key of the line that says what the step gives. */
    public String descriptionKey() {
        return this.nameKey() + ".desc";
    }

    public boolean hasGoal() {
        return !this.goalId.isEmpty();
    }

    /** For example "book.epicfight_sorcery.style_goal.impact_kills". */
    public String goalKey() {
        return "book.epicfight_sorcery.style_goal." + this.goalId;
    }
}
