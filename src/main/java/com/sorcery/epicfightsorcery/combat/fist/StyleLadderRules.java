package com.sorcery.epicfightsorcery.combat.fist;

import com.sorcery.epicfightsorcery.core.data.StyleStep;

/**
 * The rules of the style ladder as plain arithmetic (build plan
 * {@code docs/archive/divergent-fist-v0.1.md}, block 2): what a step is worth and how the next
 * one is reached.
 * <p>
 * The steps (Lag, Echo, Rhythm, Mastery, Black Flash) say how well a Sorcerer knows the bare-hand
 * style. Every move works from Lag. The Focus is a magazine of cells, and a higher step has room for more of them:
 * a cell is always worth the same and comes back as fast, so a step gives more stored blows, and with them the moves that
 * cost several cells at once.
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

    /** The most cells the Focus can have, whatever the config adds up to: more marks do not fit on its bar. */
    public static final int MOST_CELLS = 8;

    /** Game ticks in one second. */
    private static final int TICKS_PER_SECOND = 20;

    /**
     * The ladder's numbers, copied out of the config into plain values. The game builds one from
     * the config ({@code SorceryConfig.DIVERGENT.styleLadderTuning()}), a unit test builds one by hand.
     *
     * @param focusCellsLag      {@code steps.focusCellsLag}: cells of a full Focus at Lag
     * @param focusCellsEcho     {@code steps.focusCellsEcho}: the same at Echo
     * @param focusCellsRhythm   {@code steps.focusCellsRhythm}: the same at Rhythm
     * @param focusCellsMastery  {@code steps.focusCellsMastery}: the same at Mastery and at Black Flash
     * @param extraFocusCells    {@code economy.extraFocusCells} of the balance profile in use: cells it adds at every step
     * @param weaponHitCells     {@code steps.weaponHitCells}: what a charged hit with a weapon costs
     * @param echoKills          {@code steps.echoKills}: kills by the second impact that open Echo
     * @param killsPerSpecial    {@code steps.rhythmKillsPerSpecial}: kills with each special of the style that open Rhythm
     * @param specialKillSeconds {@code steps.rhythmKillSeconds}: an enemy who dies so long after a special hit him was killed by it
     * @param masteryCleanKills  {@code steps.masteryCleanKills}: clean kills of a Cursed mob that open Mastery
     * @param combatMinutes      {@code steps.combatMinutes}: minutes of real combat at a step that also open the next one; 0 switches this way off
     */
    public record Tuning(
        int focusCellsLag,
        int focusCellsEcho,
        int focusCellsRhythm,
        int focusCellsMastery,
        int extraFocusCells,
        int weaponHitCells,
        int echoKills,
        int killsPerSpecial,
        float specialKillSeconds,
        int masteryCleanKills,
        int combatMinutes) {
    }

    // =====================================================================
    // What a step is worth
    // =====================================================================

    /** How many cells a full Focus has at a step, from 1 to {@link #MOST_CELLS}. One cell pays for one punch. */
    public static int cells(StyleStep step, Tuning tuning) {
        int cells = switch (step) {
            case LAG -> tuning.focusCellsLag();
            case ECHO -> tuning.focusCellsEcho();
            case RHYTHM -> tuning.focusCellsRhythm();
            case MASTERY, BLACK_FLASH -> tuning.focusCellsMastery();
        };
        return Math.clamp((long) cells + tuning.extraFocusCells(), 1, MOST_CELLS);
    }

    /**
     * How much of the bar so many cells are, 0 to 1. The Focus is stored as a share of the bar, so everything that is given in
     * cells goes through here.
     */
    public static float share(StyleStep step, float cells, Tuning tuning) {
        // Also 0 for a value that is no number.
        return cells > 0.0F ? Math.min(1.0F, cells / cells(step, tuning)) : 0.0F;
    }

    /** How many cells a share of the bar is, whole ones and a part. */
    public static float cellsOf(StyleStep step, float share, Tuning tuning) {
        return share > 0.0F ? Math.min(1.0F, share) * cells(step, tuning) : 0.0F;
    }

    /**
     * How much of the bar a move costs that is priced in cells. A move that costs more cells than the step has takes the whole
     * bar: it is dear there and never out of reach.
     */
    public static float price(StyleStep step, float cells, Tuning tuning) {
        return share(step, Math.max(1, cells), tuning);
    }

    /** The share of the bar one punch with energy takes at a step: one cell. */
    public static float punch(StyleStep step, Tuning tuning) {
        return price(step, 1, tuning);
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
