package com.sorcery.epicfightsorcery.combat.divergent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules.Plan;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules.Tuning;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules.Verdict;
import com.sorcery.epicfightsorcery.combat.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.core.config.BalanceProfile;
import com.sorcery.epicfightsorcery.core.config.StagePunches;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The sentences the fight log's file gets about Divergent Fist say what a tester needs to know. */
class DivergentFistTextTest {

    private static final Tuning DEFAULTS = new Tuning(BalanceProfile.BALANCED.defaults(), StagePunches.same(3.75F), 1.0F, 0.8F,
        new StyleLadderRules.Tuning(2, 4, 4, 6, 0, 2, 5, 6, 3.0F, 1, 60));

    @Test
    void aFocusThatIsTooLowSaysHowMuchWasThereAndHowMuchIsNeeded() {
        Plan plan = DivergentFistRules.planHit(StyleStep.LAG, 0.4F, true, true, false, DEFAULTS);
        assertEquals(
            "Divergent Fist did not fire: the Focus was at 40%, the step lag needs 50%. The hit took nothing from the Focus.",
            DivergentFistText.notFired(plan, StyleStep.LAG, 0.4F));
    }

    @Test
    void aPunchWithNoTargetForTheSecondImpactSaysSo() {
        Plan plan = DivergentFistRules.planHit(StyleStep.LAG, 1.0F, true, false, false, DEFAULTS);
        assertEquals(
            "Divergent Fist did not fire: the punch had no target that a second impact can follow. "
                + "The hit took nothing from the Focus.",
            DivergentFistText.notFired(plan, StyleStep.LAG, 1.0F));
    }

    @Test
    void everyVerdictHasALine() {
        for (Verdict verdict : Verdict.values()) {
            String line = DivergentFistText.notFired(new Plan(verdict, 0.0F, 0.0F, 0.0F), StyleStep.ECHO, 0.0F);
            assertTrue(line.startsWith("Divergent Fist"), verdict.name());
        }
    }

    @Test
    void noLineCallsDivergentFistATechnique() {
        // Plan decision 2.10: the style and a technique are two things, in the texts too.
        for (Verdict verdict : Verdict.values()) {
            String line = DivergentFistText.notFired(new Plan(verdict, 0.0F, 0.0F, 0.0F), StyleStep.ECHO, 0.0F);
            assertFalse(line.toLowerCase(java.util.Locale.ROOT).contains("technique"), line);
        }
        for (String line : List.of(DivergentFistText.armed(StyleStep.ECHO, 0.5F, 0.5F, 20), DivergentFistText.impact("Zombie", 3.0F, 4.0F, true, false),
                DivergentFistText.timedHit("Zombie", 3.0F, 4.0F, false), DivergentFistText.stopped("Zombie", 4.0F))) {
            assertFalse(line.toLowerCase(java.util.Locale.ROOT).contains("technique"), line);
        }
    }

    @Test
    void aPunchThatFiresSaysWhatItCostAndWhenTheImpactComes() {
        assertEquals(
            "Divergent Fist fires (step echo): 50% of the Focus spent, 50% left. Second impact in 20 ticks (1.0 s).",
            DivergentFistText.armed(StyleStep.ECHO, 0.5F, 0.5F, 20));
    }

    @Test
    void theImpactLineGivesTheDamageAndTheStun() {
        assertEquals(
            "Divergent Fist second impact on Zombie: 3.9 damage dealt (4.0 before the target's armor). The target is stunned.",
            DivergentFistText.impact("Zombie", 3.94F, 4.0F, true, false));
        assertTrue(DivergentFistText.impact("Zombie", 3.0F, 4.0F, false, true).endsWith("It killed the target."));
    }

    @Test
    void theTimedHitLineSaysThatTheEnergyCameWithTheFistAndWhyThereIsNoStun() {
        assertEquals(
            "Divergent Fist timed hit on Zombie: the energy landed with the fist, 4.4 damage dealt (4.5 before the target's armor). "
                + "No stun: a timed hit gives it up.",
            DivergentFistText.timedHit("Zombie", 4.42F, 4.5F, false));
        assertTrue(DivergentFistText.timedHit("Zombie", 4.5F, 4.5F, true).endsWith("It killed the target."));
    }

    @Test
    void theStoppedLineSaysThatNothingGotThrough() {
        assertEquals(
            "Divergent Fist second impact on Zombie was stopped: 4.0 damage was sent and none got through "
                + "(blocked, immune or fully resisted). No stun.",
            DivergentFistText.stopped("Zombie", 4.0F));
    }
}
