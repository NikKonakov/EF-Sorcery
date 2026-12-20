package com.sorcery.epicfightsorcery.fist;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import java.util.Locale;

/**
 * The sentences {@code /sorcery set style} and {@code /sorcery inspect} print about a fighting
 * style. Plain Java, so a unit test reads them without a running game. They are for the tester:
 * what to look for in the combo, and the three numbers as the game uses them right now.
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

    /** Which hit of the bare-hand combo looks different, in words. */
    public static String moves(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> "The plain Divergent Fist combo: jab, straight, finisher.";
            case STEP_IN -> "The second hit of the bare-hand combo is the short straight with a step forward.";
            case BRACED -> "The third hit of the bare-hand combo is the wide swing over a planted leg.";
            case FOLDING -> "The first hit of the bare-hand combo is the long reach out of a coil.";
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

    /** Everything about one style in one line. */
    public static String describe(FightingStyle style, FightingStyleRules.Modifiers modifiers) {
        return name(style) + ". " + moves(style) + " " + numbers(modifiers);
    }

    private static String twoDecimals(float value) {
        // Locale.ROOT keeps the decimal point a point on every computer.
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
