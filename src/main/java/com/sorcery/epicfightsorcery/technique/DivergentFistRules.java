package com.sorcery.epicfightsorcery.technique;

import com.sorcery.epicfightsorcery.config.BalanceProfile;
import com.sorcery.epicfightsorcery.data.TechniqueStage;

/**
 * The rules of Divergent Fist and of its first two ladder stages as plain arithmetic (roadmap
 * steps 3.2 and 3.3 and the Control stage of step 6.3).
 * <p>
 * Divergent Fist is a second impact of cursed energy that hits the same target a moment after
 * the fist and stuns it. The fist itself gets nothing from the Focus: all of a fist's energy
 * arrives with the second impact (the plan the author approved on Dec 21, because a charged
 * punch plus the impact dealt too much). The stages work like this:
 * <ul>
 *   <li><b>No stage:</b> a fist hit takes nothing from the Focus. The one exception is the hit
 *       that wakes the technique: the first punch with a full Focus in a real fight earns
 *       Spark and fires at once.</li>
 *   <li><b>Spark:</b> a fist hit that puts a full Focus into the blow fires the technique and
 *       spends the whole Focus (the price of a stage is a config value; 1 is all).</li>
 *   <li><b>Control:</b> the technique fires the same way, but takes only a part of the Focus
 *       (half by default), so one full Focus holds two.</li>
 * </ul>
 * A fist hit on which the technique does not fire keeps the Focus: without extra damage on the
 * fist, spending it would burn it for nothing. A weapon hit is the charged hit of milestone M2,
 * unchanged: it spends the whole Focus for extra damage.
 * The class has no Minecraft import and keeps no state, like {@code ce/CeModel}: each method
 * takes numbers and returns numbers, so {@code DivergentFistRulesTest} can prove every rule
 * without starting the game. {@link DivergentFist} connects the rules to the game.
 * <p>
 * The Focus is a share from 0 (empty) to 1 (full), as in the player data.
 */
public final class DivergentFistRules {
    private DivergentFistRules() {}

    /**
     * Two decimal numbers this close count as equal. Subtracting 0.2 from 1.0 five times does
     * not end at exactly 0 in a computer; without this the fifth technique of a full Focus
     * would sometimes be refused for a missing millionth.
     */
    private static final float ROUNDING = 0.0005F;

    /** Game ticks in one second. */
    private static final int TICKS_PER_SECOND = 20;

    /**
     * The technique's numbers, copied out of the config into plain values. The game builds one
     * from the config ({@code SorceryConfig.divergentTuning()}), a unit test builds one by hand.
     *
     * @param sparkMinFocus        {@code divergent.sparkMinFocus}: how full the Focus must be at Spark for the technique to fire
     * @param sparkFocusCost       {@code divergent.sparkFocusCost}: the share of the Focus one technique costs at Spark; 1 is all of it
     * @param controlFocusCost     {@code divergent.controlFocusCost}: the share of the Focus one technique costs at Control
     * @param profile               the numbers of the balance profile in use; its energy values give the damage
     *                              of the second impact ({@link #energyDamage})
     * @param delaySeconds          {@code divergent.impactDelaySeconds}: seconds between the fist landing and the second impact
     * @param stunSeconds           {@code divergent.impactStunSeconds}: seconds the second impact stuns its target
     * @param controlTechniqueKills {@code ladder.control.sparkKills}: kills by the second impact, at Spark, that open Control
     * @param controlCombatMinutes  {@code ladder.control.combatMinutes}: minutes of real combat at Spark that also open it
     */
    public record Tuning(
        float sparkMinFocus,
        float sparkFocusCost,
        float controlFocusCost,
        BalanceProfile.Numbers profile,
        float delaySeconds,
        float stunSeconds,
        int controlTechniqueKills,
        int controlCombatMinutes) {
    }

    /** What the rules say about one hit. */
    public enum Verdict {
        /** The technique fires: a second impact follows. */
        FIRES,
        /** There is nothing in the Focus, so the hit is an ordinary one. */
        EMPTY_FOCUS,
        /** The hit is made with a weapon. Divergent Fist is a fist technique. */
        NOT_A_FIST,
        /** The Sorcerer has not reached the Spark stage yet. */
        NO_STAGE,
        /** The Focus holds less than the stage asks for. */
        FOCUS_TOO_LOW,
        /** The technique has fired in this tick already: this is another mob of the same swing. */
        ALREADY_FIRED
    }

    /**
     * What one hit does with the Focus.
     *
     * @param verdict      whether the technique fires, and if not, why
     * @param focusSpent  the share of the Focus this hit takes. For a fist it travels in the second
     *                     impact; a weapon turns it into extra damage on the hit itself
     * @param focusLeft   the Focus after the hit
     * @param focusNeeded the share the stage asks for; 0 where no amount would do (no stage, a weapon)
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
     * A weapon hit is the plain charged hit of M2 and spends everything that is in the Focus.
     * A fist hit spends only when the technique fires. With no stage, with less in the Focus
     * than the stage asks for, and for a second mob hit by the same swing, the fist takes
     * nothing and the Focus stays as it is.
     *
     * @param stage         the Sorcerer's technique stage
     * @param focus        the Focus at the moment of the hit, 0 to 1
     * @param fist          true when the hit is made with a fist, false for a weapon
     * @param firedThisTick true when the technique has already fired for this player in this game tick
     */
    public static Plan planHit(TechniqueStage stage, float focus, boolean fist, boolean firedThisTick, Tuning tuning) {
        float held = clamp01(focus);
        if (!(held > 0.0F)) {
            return new Plan(Verdict.EMPTY_FOCUS, 0.0F, 0.0F, 0.0F);
        }
        if (firedThisTick) {
            return new Plan(Verdict.ALREADY_FIRED, 0.0F, held, 0.0F);
        }
        if (!fist) {
            return new Plan(Verdict.NOT_A_FIST, held, 0.0F, 0.0F);
        }
        if (stage == TechniqueStage.NONE) {
            return new Plan(Verdict.NO_STAGE, 0.0F, held, 0.0F);
        }

        float needed = focusNeeded(stage, tuning);
        if (held + ROUNDING < needed) {
            return new Plan(Verdict.FOCUS_TOO_LOW, 0.0F, held, needed);
        }
        // Spark is the whole force of the blow: with the default price of 1 everything goes in.
        // Control and the stages after it take only their price.
        float price = stage == TechniqueStage.SPARK ? sparkPrice(tuning) : needed;
        float left = held - price;
        if (left < ROUNDING) {
            return new Plan(Verdict.FIRES, held, 0.0F, needed);
        }
        return new Plan(Verdict.FIRES, price, left, needed);
    }

    /**
     * The share of the Focus one technique costs at Spark. A value that is no number or not
     * above zero is read as 1, the whole Focus: a broken config must not make the technique free.
     */
    private static float sparkPrice(Tuning tuning) {
        float price = tuning.sparkFocusCost();
        return price > 0.0F ? Math.min(1.0F, price) : 1.0F;
    }

    /**
     * How much of the Focus the technique asks for at a stage. At Spark it is a threshold (the
     * hit then spends Spark's own price, all of it by default); from Control on it is the price. Mastery and Maximum are not
     * built yet and use Control's price. With no stage the answer is 0: no amount fires it.
     */
    public static float focusNeeded(TechniqueStage stage, Tuning tuning) {
        if (stage == TechniqueStage.NONE) {
            return 0.0F;
        }
        if (stage == TechniqueStage.SPARK) {
            return clamp01(tuning.sparkMinFocus());
        }
        return clamp01(tuning.controlFocusCost());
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
     * author played it (Dec 21). The default is his "about a second".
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
     * The energy damage one full Focus is worth at a stage, from the balance profile in use.
     * Until the step ladder is built, Spark uses the numbers of the step Lag and every stage
     * from Control on uses Echo's. With no stage there is no technique and the answer is 0.
     */
    public static float energyDamage(TechniqueStage stage, Tuning tuning) {
        if (stage == null || stage == TechniqueStage.NONE || tuning.profile() == null) {
            return 0.0F;
        }
        return atLeastZero(stage == TechniqueStage.SPARK ? tuning.profile().energyLag() : tuning.profile().energyEcho());
    }

    /**
     * The damage of one second impact:
     * <pre>energy damage of the stage x share of the Focus the punch spent x armor strength</pre>
     * So the energy of a full Focus is the same whether it lands as one impact or as several,
     * and a higher stage is worth more per Focus. The fighting style's multiplier is applied
     * by the caller. Armor weakens the impact by the armor rule of step 2.1.
     *
     * @param focusSpent the share of the Focus the fist hit took, 0 to 1
     * @param strength   {@code CeModel.armorStrength} of the Sorcerer, 0 to 1
     */
    public static float impactDamage(TechniqueStage stage, float focusSpent, float strength, Tuning tuning) {
        return energyDamage(stage, tuning) * clamp01(focusSpent) * clamp01(strength);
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
    // How the stages are reached
    // =====================================================================

    /**
     * Is this the hit that wakes the technique? A Sorcerer with no stage who puts a full Focus
     * into a fist hit earns the Spark feat, and the technique fires on that very hit. The game
     * adds the rules every feat shares (a real fight, not creative).
     */
    public static boolean earnsSpark(TechniqueStage stage, float focus, boolean fist, Tuning tuning) {
        return stage == TechniqueStage.NONE && fist
            && planHit(TechniqueStage.SPARK, focus, true, false, tuning).fires();
    }

    /**
     * Has a Spark Sorcerer done enough for Control? Either route of the design doc opens it:
     * enough kills by the technique's second impact, or enough minutes of real combat at Spark.
     *
     * @param techniqueKills       kills by the second impact so far, counted at Spark
     * @param combatMinutesAtSpark minutes of real combat spent at the Spark stage
     */
    public static boolean opensControl(TechniqueStage stage, int techniqueKills, float combatMinutesAtSpark, Tuning tuning) {
        if (stage != TechniqueStage.SPARK) {
            return false;
        }
        return techniqueKills >= tuning.controlTechniqueKills() || combatMinutesAtSpark >= tuning.controlCombatMinutes();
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
