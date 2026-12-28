package com.sorcery.epicfightsorcery.progress.book;

import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import java.util.List;

/**
 * How far one player is on the style ladder, as plain numbers for the Style tab.
 * <p>
 * It carries the numbers of the next goal only. The goals after that one have no field here,
 * so whoever fills this record cannot give them away by accident.
 *
 * @param step              the step the player is on, as its place on {@link StylePage#LADDER}: 0 Lag, 1 Echo,
 *                          2 Rhythm, 3 Mastery, 4 Black Flash
 * @param count             how much of the next goal is done
 * @param goal              how much the next goal asks for; 0 when there is no next goal
 * @param combatMinutes     minutes of real fighting at this step, the second way to the next one
 * @param combatMinutesGoal how many minutes open the next step
 * @param showAll           true shows the words of every goal at once, for testing
 * @param chosen            true once the player has chosen a fighting style in the book
 * @param specials          the specials the next goal asks kills with, in the style's order; empty for every other goal
 */
public record StyleProgress(int step, int count, int goal, int combatMinutes, int combatMinutesGoal, boolean showAll,
                            boolean chosen, List<SpecialGoal> specials) {

    /** One special the next goal asks kills with. */
    public record SpecialGoal(SpecialMove move, int done, int goal) {

        public SpecialGoal {
            goal = Math.max(1, goal);
            done = Math.clamp(done, 0, goal);
        }

        /** Kills that are still to do; 0 once this special has all of its own. */
        public int left() {
            return this.goal - this.done;
        }
    }

    /** Before the server has sent anything: the first step, and no numbers. */
    public static final StyleProgress EMPTY = new StyleProgress(0, 0, 0, 0, 0, false, false);

    /** A goal that asks for no kills with specials. */
    public StyleProgress(int step, int count, int goal, int combatMinutes, int combatMinutesGoal, boolean showAll, boolean chosen) {
        this(step, count, goal, combatMinutes, combatMinutesGoal, showAll, chosen, List.of());
    }

    /** Numbers that make no sense are pulled into range, so the page can never read "7 of 5". */
    public StyleProgress {
        step = Math.max(0, step);
        goal = Math.max(0, goal);
        count = Math.clamp(count, 0, goal);
        combatMinutesGoal = Math.max(0, combatMinutesGoal);
        combatMinutes = Math.clamp(combatMinutes, 0, combatMinutesGoal);
        specials = List.copyOf(specials);
    }
}
