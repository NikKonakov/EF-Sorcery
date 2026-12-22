package com.sorcery.epicfightsorcery.technique;

import com.sorcery.epicfightsorcery.data.TechniqueStage;
import java.util.Locale;

/**
 * The sentences the fight log's file gets about Divergent Fist ({@code fightlog/FightLog}):
 * whether the technique fired on a hit and, if it did not, why, with every number. The short
 * lines for the screen are in {@code fightlog/FightLogText}. They are for testing, so they are
 * plain English and not in the language file. Plain Java, so {@code DivergentFistTextTest} can
 * read them.
 */
public final class DivergentFistText {
    private DivergentFistText() {}

    /** Every sentence starts with the technique's name, so it is easy to search the file for. */
    private static final String PREFIX = "Divergent Fist";

    /** Why the technique did not fire on a hit. */
    public static String notFired(DivergentFistRules.Plan plan, TechniqueStage stage, float focus) {
        return switch (plan.verdict()) {
            case FIRES -> PREFIX + " fires.";
            case EMPTY_FOCUS -> PREFIX + " did not fire: the Focus is empty.";
            case NOT_A_FIST -> PREFIX + " did not fire: the hit was made with a weapon, and it is a fist technique.";
            case NO_STAGE -> PREFIX + " did not fire: no technique stage yet, so the hit took nothing from the Focus. "
                + "A fist hit with a full Focus on a mob that is fighting you earns Spark; for a test use /sorcery stage spark.";
            case FOCUS_TOO_LOW -> PREFIX + " did not fire: the Focus was at " + percent(focus) + "%, the stage "
                + stage.id() + " needs " + percent(plan.focusNeeded()) + "%. The hit took nothing from the Focus.";
            case ALREADY_FIRED -> PREFIX + ": another mob hit by the same swing. The technique fires once per swing; "
                + "this hit took nothing from the Focus.";
        };
    }

    /** The fist has landed and the second impact is on its way. */
    public static String armed(TechniqueStage stage, float focusSpent, float focusLeft, int delayTicks) {
        return PREFIX + " fires (stage " + stage.id() + "): " + percent(focusSpent) + "% of the Focus spent, "
            + percent(focusLeft) + "% left. Second impact in " + delayTicks + " ticks (" + oneDecimal(delayTicks / 20.0F) + " s).";
    }

    /** The second impact has landed. {@code planned} is the damage before the target's armor. */
    public static String impact(String targetName, float dealt, float planned, boolean stunned, boolean killed) {
        String end = killed ? "It killed the target." : stunned ? "The target is stunned." : "No stun: the target cannot be stunned right now.";
        return PREFIX + " second impact on " + targetName + ": " + oneDecimal(dealt) + " damage dealt ("
            + oneDecimal(planned) + " before the target's armor). " + end;
    }

    /** The second impact reached the target and took nothing from it. {@code planned} is the damage that was sent. */
    public static String stopped(String targetName, float planned) {
        return PREFIX + " second impact on " + targetName + " was stopped: " + oneDecimal(planned)
            + " damage was sent and none got through (blocked, immune or fully resisted). No stun.";
    }

    static int percent(float fraction) {
        return Math.round(Math.max(0.0F, Math.min(1.0F, fraction)) * 100.0F);
    }

    static String oneDecimal(float value) {
        // Locale.ROOT keeps the decimal point a point on every computer.
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
