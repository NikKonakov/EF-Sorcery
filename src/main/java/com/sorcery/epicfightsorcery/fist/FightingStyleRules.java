package com.sorcery.epicfightsorcery.fist;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import java.util.Optional;

/**
 * The rules of the bare-hand fighting styles, as plain Java with no Minecraft in it, so they are
 * proven by {@code FightingStyleRulesTest} without a running game (like {@code ce/CeModel}).
 * <p>
 * A style is two things:
 * <ol>
 *   <li><b>Moves.</b> Each character style swaps one hit of the three-hit ground combo for the
 *       one clip the animation side has delivered for that character so far
 *       ({@link #swappedComboHit}). The other hits, the dash attack and the stance stay the
 *       Divergent Fist clips until the full movesets arrive.</li>
 *   <li><b>Numbers.</b> Three multipliers from the config section {@code style}
 *       ({@link Modifiers}): how fast the fists swing, how hard a fist hit is, and how hard the
 *       technique's second impact is. They are what makes a style good at one thing and worse
 *       at another, and they are first guesses for the author to change.</li>
 * </ol>
 * A style only shapes a Sorcerer's bare hands. With a weapon in hand, and for a Human, nothing
 * here applies.
 */
public final class FightingStyleRules {
    private FightingStyleRules() {}

    /** Epic Fight's combo list starts with the ground hits; the Divergent Fist moveset has three. */
    public static final int GROUND_COMBO_HITS = 3;

    /**
     * The three multipliers of one style. 1 changes nothing. A value that is not a positive,
     * finite number (a broken config) counts as 1.
     *
     * @param attackSpeed  on the attack speed of the bare hands. Only clips that follow attack
     *                     speed change; today those are the three Divergent Fist combo hits
     * @param fistDamage   on the damage of a bare-fist hit, after Reinforcement's bonus
     * @param impactDamage on the damage of the technique's second impact
     */
    public record Modifiers(float attackSpeed, float fistDamage, float impactDamage) {
        /** Changes nothing. */
        public static final Modifiers PLAIN = new Modifiers(1.0F, 1.0F, 1.0F);

        public Modifiers {
            attackSpeed = usable(attackSpeed);
            fistDamage = usable(fistDamage);
            impactDamage = usable(impactDamage);
        }

        /** True when all three are 1: nothing to apply. */
        public boolean isPlain() {
            return attackSpeed == 1.0F && fistDamage == 1.0F && impactDamage == 1.0F;
        }

        private static float usable(float multiplier) {
            // The comparison is false for NaN, which then also ends as 1.
            return multiplier > 0.0F && !Float.isInfinite(multiplier) ? multiplier : 1.0F;
        }
    }

    /**
     * The style a player fights in right now, or empty when no style applies.
     *
     * @param usesDivergentFist the player's bare hands use the Divergent Fist moveset (a Sorcerer)
     * @param chosen            the saved style; null counts as the default style
     */
    public static Optional<FightingStyle> inUse(boolean usesDivergentFist, FightingStyle chosen) {
        if (!usesDivergentFist) {
            return Optional.empty();
        }
        return Optional.of(chosen != null ? chosen : FightingStyle.DEFAULT);
    }

    /**
     * The numbers a style really uses. The default style is the baseline the others are measured
     * against, so it never changes a number, whatever was configured.
     */
    public static Modifiers modifiersOf(FightingStyle style, Modifiers configured) {
        return style == FightingStyle.DIVERGENT || configured == null ? Modifiers.PLAIN : configured;
    }

    /** The bare hands' attack speed in this style. Never negative. */
    public static float attackSpeed(float base, Modifiers modifiers) {
        return Math.max(0.0F, base) * modifiers.attackSpeed();
    }

    /** The damage of the technique's second impact in this style. Never negative. */
    public static float impactDamage(float base, Modifiers modifiers) {
        return Math.max(0.0F, base) * modifiers.impactDamage();
    }

    /**
     * Which hit of the ground combo a style replaces with its own clip, counted from 0, or -1
     * for the default style, which replaces none. Each style takes a different hit, so the three
     * can be told apart by watching one combo:
     * <ul>
     *   <li>Folding: the first hit, a long reach that opens the combo.</li>
     *   <li>Step-in: the second hit, a short straight with a step forward.</li>
     *   <li>Braced: the third hit, a wide swing that ends the combo.</li>
     * </ul>
     */
    public static int swappedComboHit(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> -1;
            case FOLDING -> 0;
            case STEP_IN -> 1;
            case BRACED -> 2;
        };
    }
}
