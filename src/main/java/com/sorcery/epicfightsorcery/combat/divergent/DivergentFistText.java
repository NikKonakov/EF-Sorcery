package com.sorcery.epicfightsorcery.combat.divergent;

import static com.sorcery.epicfightsorcery.core.text.NumberText.inSeconds;
import static com.sorcery.epicfightsorcery.core.text.NumberText.oneDecimal;
import static com.sorcery.epicfightsorcery.core.text.NumberText.percent;

import com.sorcery.epicfightsorcery.core.data.StyleStep;

/**
 * The sentences the fight log's file gets about Divergent Fist ({@code dev/fightlog/FightLog}):
 * whether it fired on a hit and, if it did not, why, with every number. The short
 * lines for the screen are in {@code dev/fightlog/FightLogText}. They are for testing, so they are
 * plain English and not in the language file. Plain Java, so {@code DivergentFistTextTest} can
 * read them.
 */
public final class DivergentFistText {
    private DivergentFistText() {}

    /** Every sentence starts with the name, so it is easy to search the file for. */
    private static final String PREFIX = "Divergent Fist";

    /** Why Divergent Fist did not fire on a hit. {@code step} is the step of the style ladder the player is on. */
    public static String notFired(DivergentFistRules.Plan plan, StyleStep step, float focus) {
        return switch (plan.verdict()) {
            case FIRES -> PREFIX + " fires.";
            case EMPTY_FOCUS -> PREFIX + " did not fire: the Focus is empty.";
            case NOT_A_FIST -> PREFIX + " did not fire: the hit was made with a weapon, and it is a style of the bare hands.";
            case NO_TARGET -> PREFIX + " did not fire: the punch had no target that a second impact can follow. "
                + "The hit took nothing from the Focus.";
            case FOCUS_TOO_LOW -> PREFIX + " did not fire: the Focus was at " + percent(focus) + "%, the step "
                + step.id() + " needs " + percent(plan.focusNeeded()) + "%. The hit took nothing from the Focus.";
            case ALREADY_FIRED -> PREFIX + ": another mob hit by the same swing. It fires once per swing; "
                + "this hit took nothing from the Focus.";
        };
    }

    /** The fist has landed and the second impact is on its way. */
    public static String armed(StyleStep step, float focusSpent, float focusLeft, int delayTicks) {
        return PREFIX + " fires (step " + step.id() + "): " + percent(focusSpent) + "% of the Focus spent, "
            + percent(focusLeft) + "% left. Second impact in " + delayTicks + " ticks (" + oneDecimal(inSeconds(delayTicks)) + " s).";
    }

    /** The second impact has landed. {@code planned} is the damage before the target's armor. */
    public static String impact(String targetName, float dealt, float planned, boolean stunned, boolean killed) {
        String end = killed ? "It killed the target." : stunned ? "The target is stunned." : "No stun: the target cannot be stunned right now.";
        return PREFIX + " second impact on " + targetName + ": " + oneDecimal(dealt) + " damage dealt ("
            + oneDecimal(planned) + " before the target's armor). " + end;
    }

    /** The timed hit of Mastery: the energy landed with the fist. It never stuns; that is what its damage is paid with. */
    public static String timedHit(String targetName, float dealt, float planned, boolean killed) {
        return PREFIX + " timed hit on " + targetName + ": the energy landed with the fist, " + oneDecimal(dealt) + " damage dealt ("
            + oneDecimal(planned) + " before the target's armor). " + (killed ? "It killed the target." : "No stun: a timed hit gives it up.");
    }

    /** The second impact reached the target and took nothing from it. {@code planned} is the damage that was sent. */
    public static String stopped(String targetName, float planned) {
        return PREFIX + " second impact on " + targetName + " was stopped: " + oneDecimal(planned)
            + " damage was sent and none got through (blocked, immune or fully resisted). No stun.";
    }
}
