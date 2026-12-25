package com.sorcery.epicfightsorcery.book;

/**
 * One goal of a page that is drawn as a growing tree ({@code client/book/GoalTreeView}): a step with
 * what the tree needs to know besides. {@link TrialsPage} makes them; another page can show a tree of
 * its own with its own nodes. {@link StepNode#parent} is the node this one grows from, or -1 for the
 * foot of the tree.
 *
 * @param step      where the goal stands for this player, its name and what to do; hidden words are null there
 * @param branchKey on the first node of a branch: the branch's name, written at its top; else null
 * @param opensKey  the name of what the goal opens; null for nothing, and while it is hidden
 * @param pageKey   the name of the page of the book that shows it; null together with {@code opensKey}
 * @param beyond    true for a place that is empty in this version of the mod: nobody can reach it
 */
public record TreeNode(StepNode step, String branchKey, String opensKey, String pageKey, boolean beyond) {

    /** How much of the goal is done, 0 to 1: by the count or by the minutes, whichever is further. */
    public double share() {
        double byCount = this.step.goal() > 0 ? this.step.count() / (double) this.step.goal() : 0.0;
        double byMinutes = this.step.minutesGoal() > 0 ? this.step.minutes() / (double) this.step.minutesGoal() : 0.0;
        return Math.max(byCount, byMinutes);
    }
}
