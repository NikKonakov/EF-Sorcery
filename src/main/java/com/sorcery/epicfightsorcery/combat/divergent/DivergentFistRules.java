package com.sorcery.epicfightsorcery.combat.divergent;

import com.sorcery.epicfightsorcery.combat.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.core.config.BalanceProfile;
import com.sorcery.epicfightsorcery.core.data.StyleStep;

/**
 * The rules of Divergent Fist as plain arithmetic: what one punch does with the Focus, and what
 * its second impact is worth (roadmap steps 3.2 and 3.3; build plan
 * {@code docs/archive/divergent-fist-v0.1.md}, blocks 1 and 2).
 * <p>
 * Divergent Fist is a fighting style whose punch is followed by a second impact of cursed
 * energy: it hits the same target a moment after the fist and stuns it. The fist itself gets
 * nothing from the Focus: all of a fist's energy arrives with the second impact (a charged punch plus the impact dealt too much).
 * <p>
 * How much of the Focus a punch takes depends on the Sorcerer's step on the style ladder
 * ({@code core/data/StyleStep}; the ladder's own rules are in {@code combat/fist/StyleLadderRules}): a full
 * Focus holds one second impact at Lag, two at Echo, three at Rhythm and four at Mastery, and
 * a punch costs the matching share. Every Sorcerer starts at Lag, so every punch can carry
 * energy from the start.
 * <p>
 * A fist hit that carries no energy keeps the Focus: without extra damage on the fist, spending
 * it would burn it for nothing. A weapon hit is the charged hit of milestone M2, unchanged: it
 * spends the whole Focus for extra damage.
 * The class has no Minecraft import and keeps no state, like {@code energy/focus/CeModel}: each method
 * takes numbers and returns numbers, so {@code DivergentFistRulesTest} can prove every rule
 * without starting the game. {@link DivergentFist} connects the rules to the game.
 * <p>
 * The Focus is a share from 0 (empty) to 1 (full), as in the player data.
 */
public final class DivergentFistRules {
    private DivergentFistRules() {}

    /**
     * Two decimal numbers this close count as equal. Subtracting a third from 1.0 three times
     * does not end at exactly 0 in a computer; without this the last second impact of a full
     * Focus would sometimes be refused for a missing millionth.
     */
    public static final float ROUNDING = 0.0005F;

    /** Game ticks in one second. */
    private static final int TICKS_PER_SECOND = 20;

    /**
     * The numbers of the second impact, copied out of the config into plain values. The game
     * builds one from the config ({@code SorceryConfig.divergentTuning()}), a unit test builds
     * one by hand.
     *
     * @param profile      the numbers of the balance profile in use; its energy values give the
     *                     damage of the second impact ({@link #energyDamage})
     * @param delaySeconds {@code divergent.impactDelaySeconds}: seconds between the fist landing and the second impact
     * @param stunSeconds  {@code divergent.impactStunSeconds}: seconds the second impact stuns its target
     * @param ladder       the numbers of the style ladder: how many impacts a full Focus holds at each step
     */
    public record Tuning(
        BalanceProfile.Numbers profile,
        float delaySeconds,
        float stunSeconds,
        StyleLadderRules.Tuning ladder) {
    }

    /** What the rules say about one hit. */
    public enum Verdict {
        /** The punch carries energy: a second impact follows. */
        FIRES,
        /** There is nothing in the Focus, so the hit is an ordinary one. */
        EMPTY_FOCUS,
        /** The hit is made with a weapon. Divergent Fist is a style of the bare hands. */
        NOT_A_FIST,
        /** The hit has no target a second impact could follow: v0.1 is a fight against mobs, not players. */
        NO_TARGET,
        /** The Focus holds less than a punch costs at this step. */
        FOCUS_TOO_LOW,
        /** A second impact has been started already: this is another mob of the same swing, or a later blow of the same special move. */
        ALREADY_FIRED
    }

    /**
     * What one hit does with the Focus.
     *
     * @param verdict      whether a second impact follows, and if not, why
     * @param focusSpent  the share of the Focus this hit takes. For a fist it travels in the second
     *                     impact; a weapon turns it into extra damage on the hit itself
     * @param focusLeft   the Focus after the hit
     * @param focusNeeded the share the step asks for; 0 where no amount would do (no target, a weapon)
     */
    public record Plan(Verdict verdict, float focusSpent, float focusLeft, float focusNeeded) {

        /** True when a second impact follows this hit. */
        public boolean fires() {
            return verdict == Verdict.FIRES;
        }
    }

    // =====================================================================
    // The hit
    // =====================================================================

    /**
     * Decides what one melee hit of a Sorcerer does with the Focus.
     * <p>
     * A weapon hit ({@code fist} false) spends everything that is in the Focus; the game asks through
     * {@link #planWeaponHit}, which lets it do so only from an almost full one.
     * A fist hit spends only when a second impact follows, and then the price of the step: 1
     * divided by the impacts a full Focus holds there. With less in the Focus than that, with
     * no target the impact could follow, and for a second mob hit by the same swing, the fist
     * takes nothing and the Focus stays as it is. Lag is the one exception to "the price or
     * nothing": it fires from an almost full Focus and takes what is there
     * ({@code StyleLadderRules.focusNeeded}).
     *
     * @param step          the Sorcerer's step on the style ladder
     * @param focus         the Focus at the moment of the hit, 0 to 1
     * @param fist          true when the hit is made with a fist, false for a weapon
     * @param hasTarget     true when the hit has a target the second impact can follow
     * @param firedThisSwing true when this swing has already sent its second impact, or one was started for this
     *                       player in this game tick
     */
    public static Plan planHit(StyleStep step, float focus, boolean fist, boolean hasTarget, boolean firedThisSwing,
                               Tuning tuning) {
        float held = clamp01(focus);
        if (!(held > 0.0F)) {
            return new Plan(Verdict.EMPTY_FOCUS, 0.0F, 0.0F, 0.0F);
        }
        if (firedThisSwing) {
            return new Plan(Verdict.ALREADY_FIRED, 0.0F, held, 0.0F);
        }
        if (!fist) {
            return new Plan(Verdict.NOT_A_FIST, held, 0.0F, 0.0F);
        }
        if (!hasTarget) {
            return new Plan(Verdict.NO_TARGET, 0.0F, held, 0.0F);
        }

        float needed = focusNeeded(step, tuning);
        if (held + ROUNDING < needed) {
            return new Plan(Verdict.FOCUS_TOO_LOW, 0.0F, held, needed);
        }
        float price = StyleLadderRules.share(step, tuning.ladder());
        float left = held - price;
        if (left < ROUNDING) {
            // The last impact of this Focus, or Lag's one impact from an almost full Focus:
            // everything that is there goes in.
            return new Plan(Verdict.FIRES, held, 0.0F, needed);
        }
        return new Plan(Verdict.FIRES, price, left, needed);
    }

    /**
     * The same for a fist in the Zone, where a strengthened attack costs nothing: it is worth the price of the step, also with an empty
     * Focus, and the Focus stays as it is.
     */
    public static Plan planFreeHit(StyleStep step, float focus, boolean hasTarget, boolean firedThisSwing, Tuning tuning) {
        float held = clamp01(focus);
        if (firedThisSwing) {
            return new Plan(Verdict.ALREADY_FIRED, 0.0F, held, 0.0F);
        }
        return hasTarget ? new Plan(Verdict.FIRES, StyleLadderRules.share(step, tuning.ladder()), held, 0.0F)
            : new Plan(Verdict.NO_TARGET, 0.0F, held, 0.0F);
    }

    /**
     * A hit with a weapon. It takes the whole Focus and turns it into
     * damage on the hit itself ({@code energy/focus/CeModel.chargedHit}). An almost full Focus is enough, the same as for
     * Lag's punch; with less nothing is taken, never "a bit".
     * <p>
     * Whether the hit asks for energy at all, the energy key, is decided before this is called
     * ({@code energy/focus/FocusCharge}).
     *
     * @return the verdict {@code NOT_A_FIST} with the whole Focus spent when the hit takes it
     */
    public static Plan planWeaponHit(float focus, boolean firedThisSwing, Tuning tuning) {
        float held = clamp01(focus);
        float needed = weaponFocusNeeded(tuning);
        if (held > 0.0F && !firedThisSwing && held + ROUNDING < needed) {
            return new Plan(Verdict.FOCUS_TOO_LOW, 0.0F, held, needed);
        }
        return planHit(StyleStep.LAG, focus, false, true, firedThisSwing, tuning);
    }

    /** How much must be in the Focus for a weapon hit to take it, 0 to 1: what Lag's punch needs. */
    public static float weaponFocusNeeded(Tuning tuning) {
        return focusNeeded(StyleStep.LAG, tuning);
    }

    /**
     * The same for a special move of a fighting style (build plan, block 3) that carries energy; which one does is
     * decided before ({@code combat/special/SpecialCharge}: from Mastery on). It sends one impact like a punch. Should the
     * config let specials carry energy earlier: at Lag and Echo it takes the same share a punch takes; from Rhythm on it takes
     * everything that is in the Focus, so that all of it arrives in one blow.
     *
     * @param mayCarry false when this special has sent its impact already, and for a shock wave:
     *                 only the enemy the move was meant for gets the energy
     */
    public static Plan planSpecial(StyleStep step, float focus, boolean hasTarget, boolean mayCarry, Tuning tuning) {
        Plan asPunch = planHit(step, focus, true, hasTarget, !mayCarry, tuning);
        if (!asPunch.fires() || !step.isAtLeast(StyleStep.RHYTHM)) {
            return asPunch;
        }
        return new Plan(Verdict.FIRES, clamp01(focus), 0.0F, asPunch.focusNeeded());
    }

    /**
     * The same for a leap of the Trickster's chase ({@code combat/special/ChaseRules}). It takes a fixed part of a
     * full Focus at every step, or what is there when less is left.
     *
     * @param part 0 to 1
     */
    public static Plan planPart(float part, float focus, boolean hasTarget, boolean mayCarry) {
        float held = clamp01(focus);
        if (!(held > 0.0F)) {
            return new Plan(Verdict.EMPTY_FOCUS, 0.0F, 0.0F, 0.0F);
        }
        if (!mayCarry) {
            return new Plan(Verdict.ALREADY_FIRED, 0.0F, held, 0.0F);
        }
        if (!hasTarget) {
            return new Plan(Verdict.NO_TARGET, 0.0F, held, 0.0F);
        }
        float left = held - clamp01(part);
        return left < ROUNDING ? new Plan(Verdict.FIRES, held, 0.0F, 0.0F) : new Plan(Verdict.FIRES, held - left, left, 0.0F);
    }

    /** How much must be in the Focus for a punch to carry energy at a step, 0 to 1. */
    public static float focusNeeded(StyleStep step, Tuning tuning) {
        return clamp01(StyleLadderRules.focusNeeded(step, tuning.ladder()));
    }

    // =====================================================================
    // The second impact
    // =====================================================================

    /**
     * Game ticks between the fist landing and the second impact: 1 second is 20 ticks. Never
     * less than 1, so the two blows are always two separate moments.
     * <p>
     * The delay has to be longer than a punch looks: a Divergent Fist punch stuns its target for
     * about a third of a second by itself and the next punch of the combo follows as fast, so at
     * the design doc's 0.3 seconds the second impact fell together with the punch when the
     * author played it. The default is his "about a second".
     */
    public static int delayTicks(Tuning tuning) {
        float seconds = tuning.delaySeconds();
        if (!(seconds > 0.0F)) {
            // Also true for NaN.
            return 1;
        }
        return Math.max(1, Math.round(seconds * TICKS_PER_SECOND));
    }

    /**
     * The energy damage one full Focus is worth at a step, from the balance profile in use:
     * the second impacts of that Focus deal it together, before armor and the fighting style.
     */
    public static float energyDamage(StyleStep step, Tuning tuning) {
        if (step == null || tuning.profile() == null) {
            return 0.0F;
        }
        // The profile counts the steps from 1. Black Flash is worth what Mastery is: its own energy comes with the blow itself.
        return atLeastZero(tuning.profile().energyOfStep(Math.min(step.place(), StyleStep.MASTERY.place()) + 1));
    }

    /**
     * The damage of one second impact:
     * <pre>energy damage of the step x share of the Focus the punch spent x armor strength</pre>
     * So the energy of a full Focus is the same whether it lands as one impact or as several,
     * and a higher step is worth more per Focus. The fighting style's multiplier is applied
     * by the caller. Armor weakens the impact by the armor rule of step 2.1.
     *
     * @param focusSpent the share of the Focus the fist hit took, 0 to 1
     * @param strength   {@code CeModel.armorStrength} of the Sorcerer, 0 to 1
     */
    public static float impactDamage(StyleStep step, float focusSpent, float strength, Tuning tuning) {
        return energyDamage(step, tuning) * clamp01(focusSpent) * clamp01(strength);
    }

    /**
     * Did the second impact land? Only an impact that landed stuns and shows its effects.
     * <p>
     * Minecraft's {@code hurt} answers "yes" as soon as the target accepts the hit, also when
     * nothing gets through: full resistance, or another mod that sets the damage to 0. So the
     * answer alone is not enough; the health the target lost is asked too.
     *
     * @param plannedDamage the damage that was sent. 0 or less means none was sent: the config
     *                      made the technique a pure stun, and that always lands
     * @param hurtAccepted  what {@code hurt} answered
     * @param healthTaken   health and absorption the target lost to the impact
     * @param killed        the target died from it
     */
    public static boolean impactLanded(float plannedDamage, boolean hurtAccepted, float healthTaken, boolean killed) {
        if (!(plannedDamage > 0.0F)) {
            // Also true for NaN.
            return true;
        }
        return hurtAccepted && (healthTaken > 0.0F || killed);
    }

    /**
     * A punch fired the technique and landed. Can a second impact follow it? Not when the punch
     * took nothing, and not when it finished the target by itself. Then the Focus goes back
     * (roadmap question 83).
     *
     * @param punchDamage what the punch dealt
     * @param targetAlive the target is still alive after the punch
     */
    public static boolean impactCanFollow(float punchDamage, boolean targetAlive) {
        // Also false for NaN.
        return punchDamage > 0.0F && targetAlive;
    }

    /** What happens to a second impact at the moment it is due. */
    public enum Due {
        /** The impact is delivered. */
        STRIKE,
        /** The target died or left during the wait: no impact, and the Focus goes back (roadmap question 85). */
        FOCUS_BACK,
        /** The player died during the wait: no impact, and nothing comes back. */
        LOST
    }

    /**
     * Decides what a due second impact does.
     *
     * @param playerAlive    the player who threw the punch is alive
     * @param targetInReach  the target is alive and in the player's dimension
     */
    public static Due whenDue(boolean playerAlive, boolean targetInReach) {
        if (!playerAlive) {
            return Due.LOST;
        }
        return targetInReach ? Due.STRIKE : Due.FOCUS_BACK;
    }

    /**
     * Does the second impact stun? Only one that landed on a target that lives on. A target
     * that lies knocked down is not stunned: the short flinch would replace the knockdown and
     * put it back on its feet early (roadmap question 84).
     */
    public static boolean impactStuns(boolean landed, boolean killed, boolean targetKnockedDown) {
        return landed && !killed && !targetKnockedDown;
    }

    /**
     * The Focus after a share that a punch took is put back, never above full.
     *
     * @param focus the Focus now, 0 to 1
     * @param share the share to put back; 0, less or NaN puts nothing back
     */
    public static float focusGivenBack(float focus, float share) {
        if (!(share > 0.0F)) {
            return focus;
        }
        return Math.min(1.0F, focus + share);
    }

    // =====================================================================
    // Small helpers
    // =====================================================================

    /** Never negative; NaN counts as 0. */
    private static float atLeastZero(float value) {
        return value > 0.0F ? value : 0.0F;
    }

    private static float clamp01(float value) {
        if (!(value > 0.0F)) {
            return 0.0F;
        }
        return Math.min(1.0F, value);
    }
}
