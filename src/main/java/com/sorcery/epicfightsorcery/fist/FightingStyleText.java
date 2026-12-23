package com.sorcery.epicfightsorcery.fist;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import java.util.Locale;

/**
 * The sentences {@code /sorcery melee} and {@code /sorcery stats} print about a fighting
 * style, and the sentence the fight log's file gets for a combo's last hit. Plain Java, so a unit test reads them without a
 * running game. They are for the tester: what to look for in the combo, and the numbers as the
 * game uses them right now.
 */
public final class FightingStyleText {
    private FightingStyleText() {}

    /** The name shown to the tester, for example "Step-in (itadori)". */
    public static String name(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> "Divergent Fist (divergent)";
            case STEP_IN -> "Step-in (itadori)";
            case BRACED -> "Braced (todo)";
            case FOLDING -> "Folding (mahito)";
        };
    }

    /** The four hits of the ground combo in words, so a tester can name what they see. */
    public static String moves(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> "Four hits: lead straight, low rear straight, hook, a full step with a rear straight.";
            case STEP_IN -> "Four hits, each a step forward: straight, cross, hook to the ribs, leaping uppercut.";
            case BRACED -> "Four wide hits: body hook, sweep, rising forearm, a hop that falls into the fist.";
            case FOLDING -> "Four hits in one turn: hook, heel, fist from above, both heels over the hands. A hit that lands opens a leap (the special move key).";
        };
    }

    /** The three multipliers, for example "Attack speed x1.15, fist damage x0.90, second impact x1.00." */
    public static String numbers(FightingStyleRules.Modifiers modifiers) {
        if (modifiers.isPlain()) {
            return "It changes no numbers.";
        }
        return "Attack speed x" + twoDecimals(modifiers.attackSpeed()) + ", fist damage x" + twoDecimals(modifiers.fistDamage())
            + ", second impact x" + twoDecimals(modifiers.impactDamage()) + ".";
    }

    /** What the last hit of the ground combo does, for example "Last hit of the combo: stuns 1.0 s, pushes 3.0 blocks." */
    public static String finisher(FightingStyleRules.Finisher finisher) {
        if (finisher.isNone()) {
            return "Last hit of the combo: as the clip has it, no stun or push of the style.";
        }
        String stun = finisher.stuns() ? "stuns " + oneDecimal(finisher.stunSeconds()) + " s" : "keeps the clip's own stun";
        String push = finisher.pushes() ? "pushes " + oneDecimal(finisher.knockbackBlocks()) + " blocks" : "does not push";
        return "Last hit of the combo: " + stun + ", " + push + ".";
    }

    /** Everything about one style in one line. */
    public static String describe(FightingStyle style, FightingStyleRules.Modifiers modifiers, FightingStyleRules.Finisher finisher) {
        return name(style) + ". " + moves(style) + " " + numbers(modifiers) + " " + finisher(finisher);
    }

    /**
     * The sentence the fight log's file gets after a last hit of the combo landed: what the
     * style's numbers are and what really happened to this target. The short line for the
     * screen is {@code FightLogText.finisher}.
     *
     * @param stunned     the style's stun was applied
     * @param pushed      the push was applied
     * @param fixedTarget the target is the training dummy, which is held in place and so cannot
     *                    show a push
     */
    public static String finished(FightingStyle style, FightingStyleRules.Finisher finisher, boolean stunned, boolean pushed,
                                  boolean fixedTarget) {
        StringBuilder line = new StringBuilder("Last hit of the combo, ").append(name(style)).append(": ");
        if (finisher.stuns()) {
            line.append(stunned ? "stun " + oneDecimal(finisher.stunSeconds()) + " s"
                : "no stun, this target cannot be stunned, so no push either");
        } else {
            line.append("the clip's own stun");
        }
        if (finisher.pushes() && (stunned || !finisher.stuns())) {
            line.append(pushed ? ", push " + oneDecimal(finisher.knockbackBlocks()) + " blocks" : ", no push on this kind of target");
            if (pushed && fixedTarget) {
                line.append(" (the dummy is held in place; hit a zombie to see the push)");
            }
        }
        return line.append('.').toString();
    }

    private static String oneDecimal(float value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String twoDecimals(float value) {
        // Locale.ROOT keeps the decimal point a point on every computer.
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
