package com.sorcery.epicfightsorcery.technique;

import com.sorcery.epicfightsorcery.data.TechniqueStage;

/**
 * The rules of Divergent Fist and of its first two ladder stages as plain arithmetic (roadmap
 * steps 3.2 and 3.3 and the Control stage of step 6.3).
 * <p>
 * Divergent Fist is a second impact of cursed energy that hits the same target a moment after
 * the fist and stuns it. Since the author's play-test of Dec 20 the stages work like this:
 * <ul>
 *   <li><b>No stage:</b> a hit spends the whole Buffer for extra damage and nothing more. That
 *       is the charged hit of milestone M2, unchanged.</li>
 *   <li><b>Spark:</b> a fist hit that puts a full Buffer into the blow also fires the technique.
 *       The whole Buffer is spent.</li>
 *   <li><b>Control:</b> the technique fires the same way, but takes only a part of the Buffer
 *       (a fifth by default), so one full Buffer holds several.</li>
 * </ul>
 * The class has no Minecraft import and keeps no state, like {@code ce/CeModel}: each method
 * takes numbers and returns numbers, so {@code DivergentFistRulesTest} can prove every rule
 * without starting the game. {@link DivergentFist} connects the rules to the game.
 * <p>
 * The Buffer is a share from 0 (empty) to 1 (full), as in the player data.
 */
public final class DivergentFistRules {
    private DivergentFistRules() {}

    /**
     * Two decimal numbers this close count as equal. Subtracting 0.2 from 1.0 five times does
     * not end at exactly 0 in a computer; without this the fifth technique of a full Buffer
     * would sometimes be refused for a missing millionth.
     */
    private static final float ROUNDING = 0.0005F;

    /** Game ticks in one second. */
    private static final int TICKS_PER_SECOND = 20;

    /**
     * The technique's numbers, copied out of the config into plain values. The game builds one
     * from the config ({@code SorceryConfig.divergentTuning()}), a unit test builds one by hand.
     *
     * @param sparkMinBuffer        {@code divergent.sparkMinBuffer}: how full the Buffer must be at Spark for the technique to fire
     * @param controlBufferCost     {@code divergent.controlBufferCost}: the share of the Buffer one technique costs at Control
     * @param impactDamage          {@code divergent.impactDamage}: damage of the second impact
     * @param delaySeconds          {@code divergent.impactDelaySeconds}: seconds between the fist landing and the second impact
     * @param stunSeconds           {@code divergent.impactStunSeconds}: seconds the second impact stuns its target
     * @param controlTechniqueKills {@code ladder.control.sparkKills}: kills by the second impact, at Spark, that open Control
     * @param controlCombatMinutes  {@code ladder.control.combatMinutes}: minutes of real combat at Spark that also open it
     */
    public record Tuning(
        float sparkMinBuffer,
        float controlBufferCost,
        float impactDamage,
        float delaySeconds,
        float stunSeconds,
        int controlTechniqueKills,
        int controlCombatMinutes) {
    }

    /** What the rules say about one hit. */
    public enum Verdict {
        /** The technique fires: a second impact follows. */
        FIRES,
        /** There is nothing in the Buffer, so the hit is an ordinary one. */
        EMPTY_BUFFER,
        /** The hit is made with a weapon. Divergent Fist is a fist technique. */
        NOT_A_FIST,
        /** The Sorcerer has not reached the Spark stage yet. */
        NO_STAGE,
        /** The Buffer holds less than the stage asks for. */
        BUFFER_TOO_LOW,
        /** The technique has fired in this tick already: this is another mob of the same swing. */
        ALREADY_FIRED
    }

    /**
     * What one hit does with the Buffer.
     *
     * @param verdict      whether the technique fires, and if not, why
     * @param bufferSpent  the share of the Buffer this hit takes. The charged hit of M2 turns it into extra damage
     * @param bufferLeft   the Buffer after the hit
     * @param bufferNeeded the share the stage asks for; 0 where no amount would do (no stage, a weapon)
     */
    public record Plan(Verdict verdict, float bufferSpent, float bufferLeft, float bufferNeeded) {

        /** True when a second impact follows this hit. */
        public boolean fires() {
            return verdict == Verdict.FIRES;
        }
    }

    // =====================================================================
    // The hit
    // =====================================================================

    /**
     * Decides what one melee hit of a Sorcerer does with the Buffer.
     * <p>
     * Whenever the technique does not fire, the hit is the plain charged hit of M2 and spends
     * everything that is in the Buffer. The one exception is a second mob hit by the same
     * swing: it gets nothing and costs nothing, so a Control Sorcerer does not lose the rest of
     * the Buffer to it.
     *
     * @param stage         the Sorcerer's technique stage
     * @param buffer        the Buffer at the moment of the hit, 0 to 1
     * @param fist          true when the hit is made with a fist, false for a weapon
     * @param firedThisTick true when the technique has already fired for this player in this game tick
     */
    public static Plan planHit(TechniqueStage stage, float buffer, boolean fist, boolean firedThisTick, Tuning tuning) {
        float held = clamp01(buffer);
        if (!(held > 0.0F)) {
            return new Plan(Verdict.EMPTY_BUFFER, 0.0F, 0.0F, 0.0F);
        }
        if (firedThisTick) {
            return new Plan(Verdict.ALREADY_FIRED, 0.0F, held, 0.0F);
        }
        if (!fist) {
            return new Plan(Verdict.NOT_A_FIST, held, 0.0F, 0.0F);
        }
        if (stage == TechniqueStage.NONE) {
            return new Plan(Verdict.NO_STAGE, held, 0.0F, 0.0F);
        }

        float needed = bufferNeeded(stage, tuning);
        if (held + ROUNDING < needed) {
            return new Plan(Verdict.BUFFER_TOO_LOW, held, 0.0F, needed);
        }
        if (stage == TechniqueStage.SPARK) {
            // Spark is the whole force of the blow: everything goes in.
            return new Plan(Verdict.FIRES, held, 0.0F, needed);
        }
        // Control and the stages after it: only the price is taken.
        float left = held - needed;
        if (left < ROUNDING) {
            return new Plan(Verdict.FIRES, held, 0.0F, needed);
        }
        return new Plan(Verdict.FIRES, needed, left, needed);
    }

    /**
     * How much of the Buffer the technique asks for at a stage. At Spark it is a threshold (the
     * hit then spends all of it); from Control on it is the price. Mastery and Maximum are not
     * built yet and use Control's price. With no stage the answer is 0: no amount fires it.
     */
    public static float bufferNeeded(TechniqueStage stage, Tuning tuning) {
        if (stage == TechniqueStage.NONE) {
            return 0.0F;
        }
        if (stage == TechniqueStage.SPARK) {
            return clamp01(tuning.sparkMinBuffer());
        }
        return clamp01(tuning.controlBufferCost());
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
     * The damage of the second impact. It is the same at every stage: a higher stage makes the
     * technique cheaper, not stronger. Armor weakens it by the armor rule of step 2.1.
     *
     * @param strength {@code CeModel.armorStrength} of the Sorcerer, 0 to 1
     */
    public static float impactDamage(float strength, Tuning tuning) {
        return atLeastZero(tuning.impactDamage()) * clamp01(strength);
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

    // =====================================================================
    // How the stages are reached
    // =====================================================================

    /**
     * Is this the hit that wakes the technique? A Sorcerer with no stage who puts a full Buffer
     * into a fist hit earns the Spark feat, and the technique fires on that very hit. The game
     * adds the rules every feat shares (a real fight, not creative).
     */
    public static boolean earnsSpark(TechniqueStage stage, float buffer, boolean fist, Tuning tuning) {
        return stage == TechniqueStage.NONE && fist
            && planHit(TechniqueStage.SPARK, buffer, true, false, tuning).fires();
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
