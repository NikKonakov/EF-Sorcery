package com.sorcery.epicfightsorcery.technique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.config.BalanceProfile;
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

    private static final BalanceProfile.Numbers BALANCED = BalanceProfile.BALANCED.defaults();
    private static final BalanceProfile.Numbers CANON = BalanceProfile.CANON.defaults();

    /** The default config. */
    private static final Tuning DEFAULTS = new Tuning(
        0.9F,  // Spark: how full the Focus must be
        1.0F,  // Spark: the share of the Focus one technique costs; 1 is all of it
        0.5F,  // Control: the share of the Focus one technique costs
        BALANCED, // the profile: energy damage per full Focus 6 at Spark (the step Lag), 8 at Control (Echo)
        1.0F,  // seconds between the fist and the second impact
        0.8F,  // seconds the target is stunned
        5,     // kills by the technique that open Control
        60);   // minutes of real combat at Spark that also open it

    /** The default config with another profile in use. */
    private static Tuning with(BalanceProfile.Numbers profile) {
        return new Tuning(0.9F, 1.0F, 0.5F, profile, 1.0F, 0.8F, 5, 60);
    }

    private static Plan plan(TechniqueStage stage, float focus) {
        return DivergentFistRules.planHit(stage, focus, true, false, DEFAULTS);
    }

    // =====================================================================
    // Before the first stage: a fist takes nothing from the Focus
    // =====================================================================

    @Test
    void withoutAStageAFistHitKeepsTheFocusAndNothingFires() {
        Plan plan = plan(TechniqueStage.NONE, 1.0F);
        assertEquals(Verdict.NO_STAGE, plan.verdict());
        assertFalse(plan.fires());
        // The fist gets no damage from the Focus any more, so spending it would burn it for nothing.
        assertEquals(0.0F, plan.focusSpent(), CLOSE);
        assertEquals(1.0F, plan.focusLeft(), CLOSE);
    }

    @Test
    void anEmptyFocusSpendsNothingAtAnyStage() {
        for (TechniqueStage stage : TechniqueStage.values()) {
            Plan plan = plan(stage, 0.0F);
            assertEquals(Verdict.EMPTY_FOCUS, plan.verdict(), stage.id());
            assertEquals(0.0F, plan.focusSpent(), CLOSE);
            assertEquals(0.0F, plan.focusLeft(), CLOSE);
        }
    }

    // =====================================================================
    // Spark: the whole force of the hit
    // =====================================================================

    @Test
    void atSparkAFullFocusFiresTheTechniqueAndIsSpentWhole() {
        Plan plan = plan(TechniqueStage.SPARK, 1.0F);
        assertTrue(plan.fires());
        assertEquals(1.0F, plan.focusSpent(), CLOSE);
        assertEquals(0.0F, plan.focusLeft(), CLOSE);
    }

    @Test
    void theSparkPriceCanBeSetLowerInTheConfig() {
        // Not the default: every stage's price is a config value (the author's word of 2026-12-21).
        Tuning halfPrice = new Tuning(0.9F, 0.5F, 0.5F, BALANCED, 1.0F, 0.8F, 5, 60);
        Plan plan = DivergentFistRules.planHit(TechniqueStage.SPARK, 1.0F, true, false, halfPrice);
        assertTrue(plan.fires());
        assertEquals(0.5F, plan.focusSpent(), CLOSE);
        assertEquals(0.5F, plan.focusLeft(), CLOSE);
        // What is left is below Spark's threshold of 90%: the next hit does not fire and keeps it.
        assertEquals(Verdict.FOCUS_TOO_LOW,
            DivergentFistRules.planHit(TechniqueStage.SPARK, plan.focusLeft(), true, false, halfPrice).verdict());
    }

    @Test
    void atSparkAFocusThatLeakedALittleStillCounts() {
        // After its hold the Focus leaks 2% a second; 90% is still "full".
        Plan plan = plan(TechniqueStage.SPARK, 0.92F);
        assertTrue(plan.fires());
        assertEquals(0.92F, plan.focusSpent(), CLOSE);
        assertEquals(0.0F, plan.focusLeft(), CLOSE);
    }

    @Test
    void atSparkAHalfFullFocusFiresNothingAndIsKept() {
        Plan plan = plan(TechniqueStage.SPARK, 0.5F);
        assertEquals(Verdict.FOCUS_TOO_LOW, plan.verdict());
        assertFalse(plan.fires());
        // Nothing is spent: the player can go on charging to full.
        assertEquals(0.0F, plan.focusSpent(), CLOSE);
        assertEquals(0.5F, plan.focusLeft(), CLOSE);
        // And the plan says how much would have been enough.
        assertEquals(0.9F, plan.focusNeeded(), CLOSE);
    }

    // =====================================================================
    // Control: the same technique for a part of the Focus
    // =====================================================================

    @Test
    void atControlTheTechniqueCostsHalfOfTheFocus() {
        Plan plan = plan(TechniqueStage.CONTROL, 1.0F);
        assertTrue(plan.fires());
        assertEquals(0.5F, plan.focusSpent(), CLOSE);
        assertEquals(0.5F, plan.focusLeft(), CLOSE);
    }

    @Test
    void atControlOneFullFocusHoldsTwoTechniques() {
        float focus = 1.0F;
        int fired = 0;
        // The upper bound keeps a broken rule from looping for ever.
        for (int hit = 0; hit < 20; hit++) {
            Plan plan = plan(TechniqueStage.CONTROL, focus);
            if (!plan.fires()) {
                break;
            }
            fired++;
            focus = plan.focusLeft();
        }
        assertEquals(2, fired);
        // No crumb of the Focus is left behind by rounding.
        assertEquals(0.0F, focus);
    }

    @Test
    void atControlAFocusBelowThePriceIsKept() {
        Plan plan = plan(TechniqueStage.CONTROL, 0.15F);
        assertEquals(Verdict.FOCUS_TOO_LOW, plan.verdict());
        assertEquals(0.0F, plan.focusSpent(), CLOSE);
        assertEquals(0.15F, plan.focusLeft(), CLOSE);
        assertEquals(0.5F, plan.focusNeeded(), CLOSE);
    }

    @Test
    void theStagesAfterControlWorkLikeControlUntilTheyAreBuilt() {
        for (TechniqueStage stage : new TechniqueStage[] {TechniqueStage.MASTERY, TechniqueStage.MAXIMUM}) {
            Plan plan = plan(stage, 1.0F);
            assertTrue(plan.fires(), stage.id());
            assertEquals(0.5F, plan.focusSpent(), CLOSE);
        }
    }

    // =====================================================================
    // Fists only, and once per swing
    // =====================================================================

    @Test
    void aWeaponNeverFiresTheTechniqueAndSpendsTheWholeFocus() {
        for (TechniqueStage stage : TechniqueStage.values()) {
            Plan plan = DivergentFistRules.planHit(stage, 1.0F, false, false, DEFAULTS);
            assertEquals(Verdict.NOT_A_FIST, plan.verdict(), stage.id());
            assertEquals(1.0F, plan.focusSpent(), CLOSE);
        }
    }

    @Test
    void aSwingThatHitsSeveralMobsFiresOnTheFirstOnly() {
        // The second mob of the same swing: the technique has fired this tick already.
        Plan plan = DivergentFistRules.planHit(TechniqueStage.CONTROL, 0.8F, true, true, DEFAULTS);
        assertEquals(Verdict.ALREADY_FIRED, plan.verdict());
        // The rest of the Focus stays for the next swing instead of being dumped on mob two.
        assertEquals(0.0F, plan.focusSpent(), CLOSE);
        assertEquals(0.8F, plan.focusLeft(), CLOSE);
    }

    @Test
    void aFistHitThatDoesNotFireKeepsTheFocus() {
        // Plan decision 1.12, the three cases. Below the price:
        Plan tooLow = plan(TechniqueStage.CONTROL, 0.3F);
        assertFalse(tooLow.fires());
        assertEquals(0.0F, tooLow.focusSpent(), CLOSE);
        assertEquals(0.3F, tooLow.focusLeft(), CLOSE);
        // A second mob of the same swing:
        Plan secondMob = DivergentFistRules.planHit(TechniqueStage.SPARK, 1.0F, true, true, DEFAULTS);
        assertFalse(secondMob.fires());
        assertEquals(0.0F, secondMob.focusSpent(), CLOSE);
        assertEquals(1.0F, secondMob.focusLeft(), CLOSE);
        // Another player as the target: the game plans such a hit as "no stage", whatever the stage is.
        Plan onAPlayer = DivergentFistRules.planHit(TechniqueStage.NONE, 1.0F, true, false, DEFAULTS);
        assertFalse(onAPlayer.fires());
        assertEquals(0.0F, onAPlayer.focusSpent(), CLOSE);
        assertEquals(1.0F, onAPlayer.focusLeft(), CLOSE);
        // A weapon in the same three places still spends, because its charge is damage on the hit itself.
        assertEquals(0.3F, DivergentFistRules.planHit(TechniqueStage.CONTROL, 0.3F, false, false, DEFAULTS).focusSpent(), CLOSE);
        assertEquals(1.0F, DivergentFistRules.planHit(TechniqueStage.NONE, 1.0F, false, false, DEFAULTS).focusSpent(), CLOSE);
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
        assertEquals(6, DivergentFistRules.delayTicks(new Tuning(0.9F, 1.0F, 0.5F, BALANCED, 0.3F, 0.8F, 5, 60)));
        assertEquals(30, DivergentFistRules.delayTicks(new Tuning(0.9F, 1.0F, 0.5F, BALANCED, 1.5F, 0.8F, 5, 60)));
    }

    @Test
    void theSecondImpactIsNeverInTheSameTickAsTheFist() {
        Tuning instant = new Tuning(0.9F, 1.0F, 0.5F, BALANCED, 0.0F, 0.6F, 5, 60);
        assertEquals(1, DivergentFistRules.delayTicks(instant));
    }

    @Test
    void theImpactIsTheEnergyOfTheStageTimesTheFocusThePunchSpent() {
        // Plan section 5: impact damage = energyDamage(step) x Focus spent x armor strength.
        // Balanced. Spark has the numbers of the step Lag: one impact of 6 for a full Focus.
        assertEquals(6.0F, DivergentFistRules.impactDamage(TechniqueStage.SPARK, 1.0F, 1.0F, DEFAULTS), CLOSE);
        // Control has the numbers of Echo: a full Focus is worth 8, in two impacts of 4.
        assertEquals(4.0F, DivergentFistRules.impactDamage(TechniqueStage.CONTROL, 0.5F, 1.0F, DEFAULTS), CLOSE);
        // Canon: 10 at Spark, two impacts of 7 at Control.
        assertEquals(10.0F, DivergentFistRules.impactDamage(TechniqueStage.SPARK, 1.0F, 1.0F, with(CANON)), CLOSE);
        assertEquals(7.0F, DivergentFistRules.impactDamage(TechniqueStage.CONTROL, 0.5F, 1.0F, with(CANON)), CLOSE);
        // A Focus that leaked a little before the punch gives a little less.
        assertEquals(5.52F, DivergentFistRules.impactDamage(TechniqueStage.SPARK, 0.92F, 1.0F, DEFAULTS), CLOSE);
        // The stages after Control use Control's numbers until they are built; no stage, no technique.
        assertEquals(4.0F, DivergentFistRules.impactDamage(TechniqueStage.MASTERY, 0.5F, 1.0F, DEFAULTS), CLOSE);
        assertEquals(0.0F, DivergentFistRules.impactDamage(TechniqueStage.NONE, 1.0F, 1.0F, DEFAULTS), CLOSE);
    }

    @Test
    void theEnergyOfAFullFocusIsTheSameHoweverManyImpactsCarryIt() {
        for (Tuning tuning : new Tuning[] {DEFAULTS, with(CANON)}) {
            float focus = 1.0F;
            float total = 0.0F;
            for (int hit = 0; hit < 20; hit++) {
                Plan plan = DivergentFistRules.planHit(TechniqueStage.CONTROL, focus, true, false, tuning);
                if (!plan.fires()) {
                    break;
                }
                total += DivergentFistRules.impactDamage(TechniqueStage.CONTROL, plan.focusSpent(), 1.0F, tuning);
                focus = plan.focusLeft();
            }
            assertEquals(DivergentFistRules.energyDamage(TechniqueStage.CONTROL, tuning), total, CLOSE);
        }
    }

    /**
     * Punches needed to kill a mob with this much health: a plain punch of 3.75 each, and one
     * full Focus that is not charged again. Armor and the second of delay are left out, as in
     * the table of the plan's section 5.
     */
    private static int punchesToKill(float health, TechniqueStage stage, Tuning tuning) {
        float focus = 1.0F;
        float dealt = 0.0F;
        for (int punches = 1; punches <= 100; punches++) {
            dealt += 3.75F;
            Plan plan = DivergentFistRules.planHit(stage, focus, true, false, tuning);
            if (plan.fires()) {
                dealt += DivergentFistRules.impactDamage(stage, plan.focusSpent(), 1.0F, tuning);
                focus = plan.focusLeft();
            }
            if (dealt >= health) {
                return punches;
            }
        }
        return Integer.MAX_VALUE;
    }

    @Test
    void aZombieTakesAsManyPunchesAsThePlansTableSays() {
        // Plan section 5, a zombie with 20 health. Spark stands for the step Lag, Control for Echo.
        assertEquals(4, punchesToKill(20.0F, TechniqueStage.SPARK, DEFAULTS));
        assertEquals(4, punchesToKill(20.0F, TechniqueStage.CONTROL, DEFAULTS));
        assertEquals(3, punchesToKill(20.0F, TechniqueStage.SPARK, with(CANON)));
        assertEquals(2, punchesToKill(20.0F, TechniqueStage.CONTROL, with(CANON)));
        // Without the technique it takes six punches: the energy is worth one or two.
        assertEquals(6, punchesToKill(20.0F, TechniqueStage.NONE, DEFAULTS));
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
        // An energy damage of 0 in the profile makes the technique a pure stun: no damage is sent, and it lands.
        assertTrue(DivergentFistRules.impactLanded(0.0F, true, 0.0F, false));
        assertTrue(DivergentFistRules.impactLanded(Float.NaN, true, 0.0F, false));
    }

    @Test
    void noSecondImpactFollowsAPunchThatTookNothingOrKilled() {
        assertTrue(DivergentFistRules.impactCanFollow(3.0F, true));
        // The punch took nothing.
        assertFalse(DivergentFistRules.impactCanFollow(0.0F, true));
        assertFalse(DivergentFistRules.impactCanFollow(Float.NaN, true));
        // The punch finished the target by itself.
        assertFalse(DivergentFistRules.impactCanFollow(3.0F, false));
    }

    @Test
    void aDueImpactStrikesOrGivesTheFocusBackOrIsLost() {
        assertEquals(DivergentFistRules.Due.STRIKE, DivergentFistRules.whenDue(true, true));
        // The target died or left during the wait: the Focus was not used, so it goes back.
        assertEquals(DivergentFistRules.Due.FOCUS_BACK, DivergentFistRules.whenDue(true, false));
        // The player died during the wait: nothing comes back, with or without a target.
        assertEquals(DivergentFistRules.Due.LOST, DivergentFistRules.whenDue(false, true));
        assertEquals(DivergentFistRules.Due.LOST, DivergentFistRules.whenDue(false, false));
    }

    @Test
    void theSecondImpactDoesNotStunATargetThatLiesKnockedDown() {
        assertTrue(DivergentFistRules.impactStuns(true, false, false));
        // Knocked down by the charged dash punch: the flinch would get it up early.
        assertFalse(DivergentFistRules.impactStuns(true, false, true));
        // A dead target and an impact that did not land are never stunned.
        assertFalse(DivergentFistRules.impactStuns(true, true, false));
        assertFalse(DivergentFistRules.impactStuns(false, false, false));
    }

    @Test
    void aShareGivenBackNeverLiftsTheFocusAboveFull() {
        assertEquals(1.0F, DivergentFistRules.focusGivenBack(0.0F, 1.0F), CLOSE);
        assertEquals(0.7F, DivergentFistRules.focusGivenBack(0.5F, 0.2F), CLOSE);
        // The player charged again during the wait.
        assertEquals(1.0F, DivergentFistRules.focusGivenBack(0.9F, 0.2F), CLOSE);
        // Nothing to give back.
        assertEquals(0.4F, DivergentFistRules.focusGivenBack(0.4F, 0.0F), CLOSE);
        assertEquals(0.4F, DivergentFistRules.focusGivenBack(0.4F, -1.0F), CLOSE);
        assertEquals(0.4F, DivergentFistRules.focusGivenBack(0.4F, Float.NaN), CLOSE);
    }

    @Test
    void heavyArmorWeakensTheSecondImpactLikeAllCursedEnergy() {
        // 0.3 is the strength of cursed energy in a full diamond set.
        assertEquals(1.8F, DivergentFistRules.impactDamage(TechniqueStage.SPARK, 1.0F, 0.3F, DEFAULTS), CLOSE);
        assertEquals(0.0F, DivergentFistRules.impactDamage(TechniqueStage.SPARK, 1.0F, Float.NaN, DEFAULTS), CLOSE);
        assertEquals(0.0F, DivergentFistRules.impactDamage(TechniqueStage.SPARK, Float.NaN, 1.0F, DEFAULTS), CLOSE);
    }

    // =====================================================================
    // How the two stages are reached
    // =====================================================================

    @Test
    void theFirstFullFocusFistHitEarnsSpark() {
        assertTrue(DivergentFistRules.earnsSpark(TechniqueStage.NONE, 1.0F, true, DEFAULTS));
        assertFalse(DivergentFistRules.earnsSpark(TechniqueStage.NONE, 0.5F, true, DEFAULTS), "half a Focus is not the whole force");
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
        Tuning odd = new Tuning(-1.0F, Float.NaN, 5.0F,
            new BalanceProfile.Numbers(-3.0F, Float.NaN, 0.0F, 0.0F, 0.0F, 0.0F), Float.NaN, -1.0F, 5, 60);
        // A Spark threshold below zero: any Focus that is not empty fires.
        Plan atSpark = DivergentFistRules.planHit(TechniqueStage.SPARK, 0.1F, true, false, odd);
        assertTrue(atSpark.fires());
        // A Spark price that is no number, or not above zero: the technique is never free, it takes everything.
        assertEquals(0.1F, atSpark.focusSpent(), CLOSE);
        assertEquals(0.0F, atSpark.focusLeft(), CLOSE);
        Tuning freeSpark = new Tuning(0.9F, 0.0F, 0.5F, BALANCED, 1.0F, 0.8F, 5, 60);
        assertEquals(1.0F, DivergentFistRules.planHit(TechniqueStage.SPARK, 1.0F, true, false, freeSpark).focusSpent(), CLOSE);
        // A Control price above the whole Focus: it costs the whole Focus.
        Plan plan = DivergentFistRules.planHit(TechniqueStage.CONTROL, 1.0F, true, false, odd);
        assertTrue(plan.fires());
        assertEquals(1.0F, plan.focusSpent(), CLOSE);
        // An energy damage that is negative or no number: the impact deals nothing.
        assertEquals(0.0F, DivergentFistRules.impactDamage(TechniqueStage.SPARK, 1.0F, 1.0F, odd), CLOSE);
        assertEquals(0.0F, DivergentFistRules.impactDamage(TechniqueStage.CONTROL, 1.0F, 1.0F, odd), CLOSE);
        assertEquals(0.0F, DivergentFistRules.impactDamage(TechniqueStage.SPARK, 1.0F, 1.0F,
            new Tuning(0.9F, 1.0F, 0.5F, null, 1.0F, 0.8F, 5, 60)), CLOSE);
        assertEquals(1, DivergentFistRules.delayTicks(odd));
    }

    @Test
    void aFocusAboveFullCountsAsFull() {
        Plan plan = plan(TechniqueStage.CONTROL, 1.7F);
        assertEquals(0.5F, plan.focusSpent(), CLOSE);
        assertEquals(0.5F, plan.focusLeft(), CLOSE);
    }
}
