package com.sorcery.epicfightsorcery.combat.fist;

import com.sorcery.epicfightsorcery.core.data.StyleStep;

/**
 * The rules of the style ladder as plain arithmetic (build plan
 * {@code docs/archive/divergent-fist-v0.1.md}, block 2): what a step is worth and how the next
 * one is reached.
 * <p>
 * The steps (Lag, Echo, Rhythm, Mastery, Black Flash) say how well a Sorcerer knows the bare-hand
 * style. Every move works from Lag. A higher step splits one full Focus into more second
 * impacts, and the energy of the whole Focus grows with the step (the balance profile has the
 * numbers), so neighbouring steps differ in what the player does and not only in a number.
 * <p>
 * How the next step is reached:
 * <ul>
 *   <li><b>Echo:</b> kills by the second impact.</li>
 *   <li><b>Rhythm:</b> kills with each ordinary special of the style, so many with each one
 *       ({@link SpecialKills}; the steps were over in five minutes).</li>
 *   <li><b>Mastery:</b> the kill of a Cursed mob in a fight in which the Sorcerer lost no health.</li>
 *   <li><b>The second way to each:</b> enough minutes of real combat at the step before it.</li>
 *   <li><b>Black Flash:</b> by neither. The first one comes by itself and opens it ({@code combat/flash/FlashStep}).</li>
 * </ul>
 * Only a real fight counts; the game asks {@code progress/feat/FeatGrants} for that.
 * <p>
 * The class has no Minecraft import and keeps no state, like {@code energy/focus/CeModel}, so
 * {@code StyleLadderRulesTest} can prove every rule without starting the game.
 * {@link StyleLadder} connects the rules to the game.
 */
public final class StyleLadderRules {
    private StyleLadderRules() {}

    /** Game ticks in one second. */
    private static final int TICKS_PER_SECOND = 20;

    /**
     * The ladder's numbers, copied out of the config into plain values. The game builds one from
     * the config ({@code SorceryConfig.DIVERGENT.styleLadderTuning()}), a unit test builds one by hand.
     *
     * @param impactsLag         {@code steps.impactsLag}: second impacts one full Focus holds at Lag
     * @param impactsEcho        {@code steps.impactsEcho}: the same at Echo
     * @param impactsRhythm      {@code steps.impactsRhythm}: the same at Rhythm
     * @param impactsMastery     {@code steps.impactsMastery}: the same at Mastery
     * @param lagMinFocus        {@code steps.lagMinFocus}: how full the Focus must be at Lag for a punch to carry energy
     * @param echoKills          {@code steps.echoKills}: kills by the second impact that open Echo
     * @param killsPerSpecial    {@code steps.rhythmKillsPerSpecial}: kills with each special of the style that open Rhythm
     * @param specialKillSeconds {@code steps.rhythmKillSeconds}: an enemy who dies so long after a special hit him was killed by it
     * @param masteryCleanKills  {@code steps.masteryCleanKills}: clean kills of a Cursed mob that open Mastery
     * @param combatMinutes      {@code steps.combatMinutes}: minutes of real combat at a step that also open the next one; 0 switches this way off
     */
    public record Tuning(
        int impactsLag,
        int impactsEcho,
        int impactsRhythm,
        int impactsMastery,
        float lagMinFocus,
        int echoKills,
        int killsPerSpecial,
        float specialKillSeconds,
        int masteryCleanKills,
        int combatMinutes) {
    }

    // =====================================================================
    // What a step is worth
    // =====================================================================

    /** How many second impacts one full Focus holds at a step. Never less than 1. */
    public static int impacts(StyleStep step, Tuning tuning) {
        int impacts = switch (step) {
            case LAG -> tuning.impactsLag();
            case ECHO -> tuning.impactsEcho();
            case RHYTHM -> tuning.impactsRhythm();
            case MASTERY, BLACK_FLASH -> tuning.impactsMastery();
        };
        return Math.max(1, impacts);
    }

    /** The share of a full Focus one punch spends at a step: 1 divided by the impacts of the step. */
    public static float share(StyleStep step, Tuning tuning) {
        return 1.0F / impacts(step, tuning);
    }

    /**
     * How much must be in the Focus for a punch to carry energy. It is the share of the step:
     * with less, the punch takes nothing. Lag is the exception. Its share is the whole Focus,
     * and a charged Focus leaks a little once its hold is over, so Lag fires from
     * {@code steps.lagMinFocus} (0.9) and spends what is there.
     */
    public static float focusNeeded(StyleStep step, Tuning tuning) {
        float share = share(step, tuning);
        if (step == StyleStep.LAG) {
            float lagMin = tuning.lagMinFocus();
            // A value that is no number or not above zero must not make the energy free.
            return lagMin > 0.0F ? Math.min(share, lagMin) : share;
        }
        return share;
    }

    // =====================================================================
    // How the next step is reached
    // =====================================================================

    /**
     * What the step after {@code step} asks for, as one number: kills by the second impact for
     * Echo, kills with the specials for Rhythm (so many with each one, added up), clean kills of
     * a Cursed mob for Mastery. 0 from Mastery on: there is nothing left to count. Never less
     * than 1 otherwise.
     *
     * @param specials how many ordinary specials the style has; only Rhythm's goal asks
     */
    public static int goal(StyleStep step, Tuning tuning, int specials) {
        return switch (step) {
            case LAG -> Math.max(1, tuning.echoKills());
            case ECHO -> Math.max(1, specials) * killsPerSpecial(tuning);
            case RHYTHM -> Math.max(1, tuning.masteryCleanKills());
            case MASTERY, BLACK_FLASH -> 0;
        };
    }

    /**
     * How many minutes of real combat at {@code step} also open the next one. 0 when that way
     * is switched off in the config, and from Mastery on.
     */
    public static int combatMinutesGoal(StyleStep step, Tuning tuning) {
        return step.countedNext().isPresent() ? Math.max(0, tuning.combatMinutes()) : 0;
    }

    /**
     * Has a Sorcerer at {@code step} done enough for the next one? Either way opens it: the
     * step's own goal, or enough minutes of real combat at this step.
     *
     * @param count         how much of the goal is done
     * @param combatMinutes minutes of real combat spent at this step
     * @param specials      as for {@link #goal}
     */
    public static boolean opensNext(StyleStep step, int count, float combatMinutes, Tuning tuning, int specials) {
        if (step.countedNext().isEmpty()) {
            return false;
        }
        int minutesGoal = combatMinutesGoal(step, tuning);
        return count >= goal(step, tuning, specials) || (minutesGoal > 0 && combatMinutes >= minutesGoal);
    }

    /** Kills with one special that Rhythm asks for. Never less than 1. */
    public static int killsPerSpecial(Tuning tuning) {
        return Math.max(1, tuning.killsPerSpecial());
    }

    /**
     * How long after a special hit him an enemy's death is still that special's kill, in game ticks.
     * 0 for a number that is none or not above zero: then only who dies in the tick of the blow counts.
     */
    public static int specialKillTicks(Tuning tuning) {
        float seconds = tuning.specialKillSeconds();
        // Also false for NaN.
        return seconds > 0.0F ? Math.round(seconds * TICKS_PER_SECOND) : 0;
    }
}
