package com.sorcery.epicfightsorcery.technique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.TechniqueStage;
import com.sorcery.epicfightsorcery.technique.DivergentFistRules.Plan;
import com.sorcery.epicfightsorcery.technique.DivergentFistRules.Tuning;
import com.sorcery.epicfightsorcery.technique.DivergentFistRules.Verdict;
import org.junit.jupiter.api.Test;

/**
 * The rules of Divergent Fist and its first two stages, one rule per test (roadmap steps 3.2,
 * 3.3 and the Control stage of 6.3, as the author worded them on Dec 20). Read this file before
 * {@link DivergentFistRules}: each test name is a sentence about the game, and the numbers are
 * the ones a player sees with the default config.
 * <p>
 * The tests need no Minecraft: the rules are plain arithmetic.
 */
class DivergentFistRulesTest {

    /** How far two decimal numbers may differ and still count as equal. */
    private static final float CLOSE = 0.0001F;

    /** The default config. */
    private static final Tuning DEFAULTS = new Tuning(
        0.9F,  // Spark: how full the Buffer must be
        0.2F,  // Control: the share of the Buffer one technique costs
        4.0F,  // damage of the second impact
        1.0F,  // seconds between the fist and the second impact
        0.8F,  // seconds the target is stunned
        5,     // kills by the technique that open Control
        60);   // minutes of real combat at Spark that also open it

    private static Plan plan(TechniqueStage stage, float buffer) {
        return DivergentFistRules.planHit(stage, buffer, true, false, DEFAULTS);
    }

    // =====================================================================
    // Before the first stage: the plain charged hit of milestone M2
    // =====================================================================

    @Test
    void withoutAStageAHitSpendsTheWholeBufferAndNothingFires() {
        Plan plan = plan(TechniqueStage.NONE, 1.0F);
        assertEquals(Verdict.NO_STAGE, plan.verdict());
        assertFalse(plan.fires());
        assertEquals(1.0F, plan.bufferSpent(), CLOSE);
        assertEquals(0.0F, plan.bufferLeft(), CLOSE);
    }

    @Test
    void anEmptyBufferSpendsNothingAtAnyStage() {
        for (TechniqueStage stage : TechniqueStage.values()) {
            Plan plan = plan(stage, 0.0F);
            assertEquals(Verdict.EMPTY_BUFFER, plan.verdict(), stage.id());
            assertEquals(0.0F, plan.bufferSpent(), CLOSE);
            assertEquals(0.0F, plan.bufferLeft(), CLOSE);
        }
    }

    // =====================================================================
    // Spark: the whole force of the hit
    // =====================================================================

    @Test
    void atSparkAFullBufferFiresTheTechniqueAndIsSpentWhole() {
        Plan plan = plan(TechniqueStage.SPARK, 1.0F);
        assertTrue(plan.fires());
        assertEquals(1.0F, plan.bufferSpent(), CLOSE);
        assertEquals(0.0F, plan.bufferLeft(), CLOSE);
    }

    @Test
    void atSparkABufferThatLeakedALittleStillCounts() {
        // The Buffer leaks 2% a second once the key is released; 90% is still "full".
        Plan plan = plan(TechniqueStage.SPARK, 0.92F);
        assertTrue(plan.fires());
        assertEquals(0.92F, plan.bufferSpent(), CLOSE);
        assertEquals(0.0F, plan.bufferLeft(), CLOSE);
    }

    @Test
    void atSparkAHalfFullBufferIsAPlainChargedHit() {
        Plan plan = plan(TechniqueStage.SPARK, 0.5F);
        assertEquals(Verdict.BUFFER_TOO_LOW, plan.verdict());
        assertFalse(plan.fires());
        // The hit still spends everything, like any charged hit: the damage is not lost.
        assertEquals(0.5F, plan.bufferSpent(), CLOSE);
        assertEquals(0.0F, plan.bufferLeft(), CLOSE);
        // And the plan says how much would have been enough.
        assertEquals(0.9F, plan.bufferNeeded(), CLOSE);
    }

    // =====================================================================
    // Control: the same technique for a part of the Buffer
    // =====================================================================

    @Test
    void atControlTheTechniqueCostsAFifthOfTheBuffer() {
        Plan plan = plan(TechniqueStage.CONTROL, 1.0F);
        assertTrue(plan.fires());
        assertEquals(0.2F, plan.bufferSpent(), CLOSE);
        assertEquals(0.8F, plan.bufferLeft(), CLOSE);
    }

    @Test
    void atControlOneFullBufferHoldsFiveTechniques() {
        float buffer = 1.0F;
        int fired = 0;
        // The upper bound keeps a broken rule from looping for ever.
        for (int hit = 0; hit < 20; hit++) {
            Plan plan = plan(TechniqueStage.CONTROL, buffer);
            if (!plan.fires()) {
                break;
            }
            fired++;
            buffer = plan.bufferLeft();
        }
        assertEquals(5, fired);
        // No crumb of the Buffer is left behind by rounding.
        assertEquals(0.0F, buffer);
    }

    @Test
    void atControlABufferBelowThePriceIsAPlainChargedHit() {
        Plan plan = plan(TechniqueStage.CONTROL, 0.15F);
        assertEquals(Verdict.BUFFER_TOO_LOW, plan.verdict());
        assertEquals(0.15F, plan.bufferSpent(), CLOSE);
        assertEquals(0.0F, plan.bufferLeft(), CLOSE);
        assertEquals(0.2F, plan.bufferNeeded(), CLOSE);
    }

    @Test
    void theStagesAfterControlWorkLikeControlUntilTheyAreBuilt() {
        for (TechniqueStage stage : new TechniqueStage[] {TechniqueStage.MASTERY, TechniqueStage.MAXIMUM}) {
            Plan plan = plan(stage, 1.0F);
            assertTrue(plan.fires(), stage.id());
            assertEquals(0.2F, plan.bufferSpent(), CLOSE);
        }
    }

    // =====================================================================
    // Fists only, and once per swing
    // =====================================================================

    @Test
    void aWeaponNeverFiresTheTechniqueAndSpendsTheWholeBuffer() {
        for (TechniqueStage stage : TechniqueStage.values()) {
            Plan plan = DivergentFistRules.planHit(stage, 1.0F, false, false, DEFAULTS);
            assertEquals(Verdict.NOT_A_FIST, plan.verdict(), stage.id());
            assertEquals(1.0F, plan.bufferSpent(), CLOSE);
        }
    }

    @Test
    void aSwingThatHitsSeveralMobsFiresOnTheFirstOnly() {
        // The second mob of the same swing: the technique has fired this tick already.
        Plan plan = DivergentFistRules.planHit(TechniqueStage.CONTROL, 0.8F, true, true, DEFAULTS);
        assertEquals(Verdict.ALREADY_FIRED, plan.verdict());
        // The rest of the Buffer stays for the next swing instead of being dumped on mob two.
        assertEquals(0.0F, plan.bufferSpent(), CLOSE);
        assertEquals(0.8F, plan.bufferLeft(), CLOSE);
    }

    // =====================================================================
    // The second impact
    // =====================================================================

    @Test
    void theSecondImpactComesOneSecondAfterTheFist() {
        // The author's word of Dec 21, after playing it: at 0.3 seconds the impact fell together
        // with the punch. One second is 20 game ticks.
        assertEquals(20, DivergentFistRules.delayTicks(DEFAULTS));
    }

    @Test
    void theDelayFollowsTheConfiguredSeconds() {
        assertEquals(6, DivergentFistRules.delayTicks(new Tuning(0.9F, 0.2F, 4.0F, 0.3F, 0.8F, 5, 60)));
        assertEquals(30, DivergentFistRules.delayTicks(new Tuning(0.9F, 0.2F, 4.0F, 1.5F, 0.8F, 5, 60)));
    }

    @Test
    void theSecondImpactIsNeverInTheSameTickAsTheFist() {
        Tuning instant = new Tuning(0.9F, 0.2F, 4.0F, 0.0F, 0.6F, 5, 60);
        assertEquals(1, DivergentFistRules.delayTicks(instant));
    }

    @Test
    void theSecondImpactDealsFourDamageAtBothStages() {
        // The stage changes the price, not the impact.
        assertEquals(4.0F, DivergentFistRules.impactDamage(1.0F, DEFAULTS), CLOSE);
    }

    @Test
    void aSecondImpactThatTookNothingDidNotLand() {
        // The target accepted the hit and lost health: landed.
        assertTrue(DivergentFistRules.impactLanded(4.0F, true, 3.9F, false));
        // The target accepted the hit and lost nothing (full resistance, damage set to 0 by a mod): not landed.
        assertFalse(DivergentFistRules.impactLanded(4.0F, true, 0.0F, false));
        // The target refused the hit (blocked, invulnerable): not landed, whatever the numbers say.
        assertFalse(DivergentFistRules.impactLanded(4.0F, false, 0.0F, false));
        assertFalse(DivergentFistRules.impactLanded(4.0F, false, 2.0F, false));
        // A kill always landed.
        assertTrue(DivergentFistRules.impactLanded(4.0F, true, 0.0F, true));
        // divergent.impactDamage = 0 makes the technique a pure stun: no damage is sent, and it lands.
        assertTrue(DivergentFistRules.impactLanded(0.0F, true, 0.0F, false));
        assertTrue(DivergentFistRules.impactLanded(Float.NaN, true, 0.0F, false));
    }

    @Test
    void heavyArmorWeakensTheSecondImpactLikeAllCursedEnergy() {
        // 0.3 is the strength of cursed energy in a full diamond set.
        assertEquals(1.2F, DivergentFistRules.impactDamage(0.3F, DEFAULTS), CLOSE);
        assertEquals(0.0F, DivergentFistRules.impactDamage(Float.NaN, DEFAULTS), CLOSE);
    }

    // =====================================================================
    // How the two stages are reached
    // =====================================================================

    @Test
    void theFirstFullBufferFistHitEarnsSpark() {
        assertTrue(DivergentFistRules.earnsSpark(TechniqueStage.NONE, 1.0F, true, DEFAULTS));
        assertFalse(DivergentFistRules.earnsSpark(TechniqueStage.NONE, 0.5F, true, DEFAULTS), "half a Buffer is not the whole force");
        assertFalse(DivergentFistRules.earnsSpark(TechniqueStage.NONE, 1.0F, false, DEFAULTS), "a weapon is not a fist");
        assertFalse(DivergentFistRules.earnsSpark(TechniqueStage.SPARK, 1.0F, true, DEFAULTS), "Spark is earned once");
    }

    @Test
    void fiveKillsByTheTechniqueOpenControl() {
        assertFalse(DivergentFistRules.opensControl(TechniqueStage.SPARK, 4, 0.0F, DEFAULTS));
        assertTrue(DivergentFistRules.opensControl(TechniqueStage.SPARK, 5, 0.0F, DEFAULTS));
    }

    @Test
    void anHourOfRealCombatAtSparkOpensControlToo() {
        assertFalse(DivergentFistRules.opensControl(TechniqueStage.SPARK, 0, 59.9F, DEFAULTS));
        assertTrue(DivergentFistRules.opensControl(TechniqueStage.SPARK, 0, 60.0F, DEFAULTS));
    }

    @Test
    void controlOpensOnlyFromSpark() {
        assertFalse(DivergentFistRules.opensControl(TechniqueStage.NONE, 99, 999.0F, DEFAULTS), "Spark comes first");
        assertFalse(DivergentFistRules.opensControl(TechniqueStage.CONTROL, 99, 999.0F, DEFAULTS), "Control is opened once");
    }

    // =====================================================================
    // A config with odd values must not break the game
    // =====================================================================

    @Test
    void oddConfigValuesAreReadAsTheNearestSaneOnes() {
        Tuning odd = new Tuning(-1.0F, 5.0F, -3.0F, Float.NaN, -1.0F, 5, 60);
        // A Spark threshold below zero: any Buffer that is not empty fires.
        assertTrue(DivergentFistRules.planHit(TechniqueStage.SPARK, 0.1F, true, false, odd).fires());
        // A Control price above the whole Buffer: it costs the whole Buffer.
        Plan plan = DivergentFistRules.planHit(TechniqueStage.CONTROL, 1.0F, true, false, odd);
        assertTrue(plan.fires());
        assertEquals(1.0F, plan.bufferSpent(), CLOSE);
        assertEquals(0.0F, DivergentFistRules.impactDamage(1.0F, odd), CLOSE);
        assertEquals(1, DivergentFistRules.delayTicks(odd));
    }

    @Test
    void aBufferAboveFullCountsAsFull() {
        Plan plan = plan(TechniqueStage.CONTROL, 1.7F);
        assertEquals(0.2F, plan.bufferSpent(), CLOSE);
        assertEquals(0.8F, plan.bufferLeft(), CLOSE);
    }
}
