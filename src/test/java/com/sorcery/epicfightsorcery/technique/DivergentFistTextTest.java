package com.sorcery.epicfightsorcery.technique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.TechniqueStage;
import com.sorcery.epicfightsorcery.technique.DivergentFistRules.Plan;
import com.sorcery.epicfightsorcery.technique.DivergentFistRules.Tuning;
import com.sorcery.epicfightsorcery.technique.DivergentFistRules.Verdict;
import org.junit.jupiter.api.Test;

/** The sentences the fight log's file gets about Divergent Fist say what a tester needs to know. */
class DivergentFistTextTest {

    private static final Tuning DEFAULTS = new Tuning(0.9F, 1.0F, 0.5F, com.sorcery.epicfightsorcery.config.BalanceProfile.BALANCED.defaults(), 1.0F, 0.8F, 5, 60);

    @Test
    void aFocusThatIsTooLowSaysHowMuchWasThereAndHowMuchIsNeeded() {
        Plan plan = DivergentFistRules.planHit(TechniqueStage.SPARK, 0.5F, true, false, DEFAULTS);
        assertEquals(
            "Divergent Fist did not fire: the Focus was at 50%, the stage spark needs 90%. The hit took nothing from the Focus.",
            DivergentFistText.notFired(plan, TechniqueStage.SPARK, 0.5F));
    }

    @Test
    void aPlayerWithNoStageIsToldHowToGetOne() {
        Plan plan = DivergentFistRules.planHit(TechniqueStage.NONE, 1.0F, true, false, DEFAULTS);
        assertTrue(DivergentFistText.notFired(plan, TechniqueStage.NONE, 1.0F).contains("/sorcery stage spark"));
    }

    @Test
    void everyVerdictHasALine() {
        for (Verdict verdict : Verdict.values()) {
            String line = DivergentFistText.notFired(new Plan(verdict, 0.0F, 0.0F, 0.0F), TechniqueStage.CONTROL, 0.0F);
            assertTrue(line.startsWith("Divergent Fist"), verdict.name());
        }
    }

    @Test
    void aFiredTechniqueSaysWhatItCostAndWhenTheImpactComes() {
        assertEquals(
            "Divergent Fist fires (stage control): 20% of the Focus spent, 80% left. Second impact in 20 ticks (1.0 s).",
            DivergentFistText.armed(TechniqueStage.CONTROL, 0.2F, 0.8F, 20));
    }

    @Test
    void theImpactLineGivesTheDamageAndTheStun() {
        assertEquals(
            "Divergent Fist second impact on Zombie: 3.9 damage dealt (4.0 before the target's armor). The target is stunned.",
            DivergentFistText.impact("Zombie", 3.94F, 4.0F, true, false));
        assertTrue(DivergentFistText.impact("Zombie", 3.0F, 4.0F, false, true).endsWith("It killed the target."));
    }

    @Test
    void theStoppedLineSaysThatNothingGotThrough() {
        assertEquals(
            "Divergent Fist second impact on Zombie was stopped: 4.0 damage was sent and none got through "
                + "(blocked, immune or fully resisted). No stun.",
            DivergentFistText.stopped("Zombie", 4.0F));
    }
}
