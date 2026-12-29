package com.sorcery.epicfightsorcery.combat.divergent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules.Plan;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules.Tuning;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules.Verdict;
import com.sorcery.epicfightsorcery.combat.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.core.config.BalanceProfile;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import org.junit.jupiter.api.Test;

/**
 * The rules of Divergent Fist at the four steps of the style ladder, one rule per test (build
 * plan {@code docs/archive/divergent-fist-v0.1.md}, sections 5 and 8). Read this file before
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

    /** The default style ladder: 1, 2, 3 and 4 second impacts per full Focus, Lag fires from 90%. */
    private static final StyleLadderRules.Tuning LADDER = new StyleLadderRules.Tuning(1, 2, 3, 4, 0.9F, 5, 6, 3.0F, 1, 60);

    /** The default config. */
    private static final Tuning DEFAULTS = new Tuning(
        BALANCED, // the profile: energy damage per full Focus 6 at Lag, 9 at Echo, 10 at Rhythm, 12 at Mastery
        1.0F,     // seconds between the fist and the second impact
        0.8F,     // seconds the target is stunned
        LADDER);

    /** The default config with another profile in use. */
    private static Tuning with(BalanceProfile.Numbers profile) {
        return new Tuning(profile, 1.0F, 0.8F, LADDER);
    }

    /** The default config with another delay. */
    private static Tuning withDelay(float seconds) {
        return new Tuning(BALANCED, seconds, 0.8F, LADDER);
    }

    /** A bare-hand punch on a mob, the first of its swing. */
    private static Plan plan(StyleStep step, float focus) {
        return DivergentFistRules.planHit(step, focus, true, true, false, DEFAULTS);
    }

    /** How many punches in a row fire from one full Focus that is not charged again, and what is left after them. */
    private static float[] firedAndLeft(StyleStep step, Tuning tuning) {
        float focus = 1.0F;
        int fired = 0;
        // The upper bound keeps a broken rule from looping for ever.
        for (int hit = 0; hit < 20; hit++) {
            Plan plan = DivergentFistRules.planHit(step, focus, true, true, false, tuning);
            if (!plan.fires()) {
                break;
            }
            fired++;
            focus = plan.focusLeft();
        }
        return new float[] {fired, focus};
    }

    // =====================================================================
    // Every Sorcerer starts at Lag: no step has to be earned first
    // =====================================================================

    @Test
    void anEmptyFocusSpendsNothingAtAnyStep() {
        for (StyleStep step : StyleStep.values()) {
            Plan plan = plan(step, 0.0F);
            assertEquals(Verdict.EMPTY_FOCUS, plan.verdict(), step.id());
            assertEquals(0.0F, plan.focusSpent(), CLOSE);
            assertEquals(0.0F, plan.focusLeft(), CLOSE);
        }
    }

    @Test
    void aFullFocusFiresAtEveryStep() {
        // Plan decision 2.3: every move works from Lag. No step is a gate.
        for (StyleStep step : StyleStep.values()) {
            assertTrue(plan(step, 1.0F).fires(), step.id());
        }
    }

    // =====================================================================
    // Lag: the whole Focus in one punch
    // =====================================================================

    @Test
    void atLagAFullFocusIsSpentWhole() {
        Plan plan = plan(StyleStep.LAG, 1.0F);
        assertTrue(plan.fires());
        assertEquals(1.0F, plan.focusSpent(), CLOSE);
        assertEquals(0.0F, plan.focusLeft(), CLOSE);
    }

    @Test
    void atLagAFocusThatLeakedALittleStillCounts() {
        // After its hold the Focus leaks 2% a second; 90% is still "full" (plan section 8, rule 14).
        Plan plan = plan(StyleStep.LAG, 0.92F);
        assertTrue(plan.fires());
        assertEquals(0.92F, plan.focusSpent(), CLOSE);
        assertEquals(0.0F, plan.focusLeft(), CLOSE);
    }

    @Test
    void atLagAHalfFullFocusFiresNothingAndIsKept() {
        Plan plan = plan(StyleStep.LAG, 0.5F);
        assertEquals(Verdict.FOCUS_TOO_LOW, plan.verdict());
        assertFalse(plan.fires());
        // Nothing is spent: the player can go on charging to full.
        assertEquals(0.0F, plan.focusSpent(), CLOSE);
        assertEquals(0.5F, plan.focusLeft(), CLOSE);
        // And the plan says how much would have been enough.
        assertEquals(0.9F, plan.focusNeeded(), CLOSE);
    }

    // =====================================================================
    // Echo, Rhythm, Mastery: the price of a punch is one share
    // =====================================================================

    @Test
    void aPunchCostsOneFullFocusDividedByTheImpactsOfTheStep() {
        assertEquals(0.5F, plan(StyleStep.ECHO, 1.0F).focusSpent(), CLOSE);
        assertEquals(0.5F, plan(StyleStep.ECHO, 1.0F).focusLeft(), CLOSE);
        assertEquals(1.0F / 3.0F, plan(StyleStep.RHYTHM, 1.0F).focusSpent(), CLOSE);
        assertEquals(0.25F, plan(StyleStep.MASTERY, 1.0F).focusSpent(), CLOSE);
        assertEquals(0.75F, plan(StyleStep.MASTERY, 1.0F).focusLeft(), CLOSE);
    }

    @Test
    void oneFullFocusHoldsOneTwoThreeAndFourImpacts() {
        // Plan decision 2.2.
        int expected = 1;
        for (StyleStep step : StyleStep.values()) {
            float[] result = firedAndLeft(step, DEFAULTS);
            assertEquals(expected, (int) result[0], step.id());
            // No crumb of the Focus is left behind by rounding, also not by three thirds.
            assertEquals(0.0F, result[1], step.id());
            // Black Flash holds as many as Mastery.
            expected = Math.min(4, expected + 1);
        }
    }

    @Test
    void aFocusBelowThePriceIsKept() {
        Plan plan = plan(StyleStep.ECHO, 0.15F);
        assertEquals(Verdict.FOCUS_TOO_LOW, plan.verdict());
        assertEquals(0.0F, plan.focusSpent(), CLOSE);
        assertEquals(0.15F, plan.focusLeft(), CLOSE);
        assertEquals(0.5F, plan.focusNeeded(), CLOSE);
        // At Mastery the same Focus is still too little; a quarter is enough.
        assertEquals(Verdict.FOCUS_TOO_LOW, plan(StyleStep.MASTERY, 0.15F).verdict());
        assertTrue(plan(StyleStep.MASTERY, 0.25F).fires());
    }

    @Test
    void theImpactsOfAStepCanBeSetInTheConfig() {
        // Five impacts at Echo, as the old Control stage once had.
        Tuning five = new Tuning(BALANCED, 1.0F, 0.8F, new StyleLadderRules.Tuning(1, 5, 3, 4, 0.9F, 5, 6, 3.0F, 1, 60));
        Plan plan = DivergentFistRules.planHit(StyleStep.ECHO, 1.0F, true, true, false, five);
        assertEquals(0.2F, plan.focusSpent(), CLOSE);
        assertEquals(5, (int) firedAndLeft(StyleStep.ECHO, five)[0]);
    }

    // =====================================================================
    // Fists only, a real target only, and once per swing
    // =====================================================================

    @Test
    void aWeaponNeverFiresAndSpendsTheWholeFocus() {
        for (StyleStep step : StyleStep.values()) {
            Plan plan = DivergentFistRules.planHit(step, 1.0F, false, true, false, DEFAULTS);
            assertEquals(Verdict.NOT_A_FIST, plan.verdict(), step.id());
            assertEquals(1.0F, plan.focusSpent(), CLOSE);
        }
    }

    /** The new rules of the Focus: the whole bar, an almost full one is enough, and with less nothing is taken. */
    @Test
    void aWeaponTakesTheWholeFocusOnlyFromAnAlmostFullOne() {
        float needed = DivergentFistRules.weaponFocusNeeded(DEFAULTS);
        assertEquals(DivergentFistRules.focusNeeded(StyleStep.LAG, DEFAULTS), needed, CLOSE);

        Plan full = DivergentFistRules.planWeaponHit(1.0F, false, DEFAULTS);
        assertEquals(Verdict.NOT_A_FIST, full.verdict());
        assertEquals(1.0F, full.focusSpent(), CLOSE);
        assertEquals(0.0F, full.focusLeft(), CLOSE);

        Plan almost = DivergentFistRules.planWeaponHit(needed, false, DEFAULTS);
        assertEquals(needed, almost.focusSpent(), CLOSE);
        assertEquals(0.0F, almost.focusLeft(), CLOSE);

        Plan little = DivergentFistRules.planWeaponHit(needed - 0.05F, false, DEFAULTS);
        assertEquals(Verdict.FOCUS_TOO_LOW, little.verdict());
        assertEquals(0.0F, little.focusSpent(), CLOSE);
        assertEquals(needed - 0.05F, little.focusLeft(), CLOSE);
        assertEquals(needed, little.focusNeeded(), CLOSE);

        assertEquals(Verdict.EMPTY_FOCUS, DivergentFistRules.planWeaponHit(0.0F, false, DEFAULTS).verdict());
        // The second enemy of the same swing takes nothing, whatever is left.
        Plan second = DivergentFistRules.planWeaponHit(1.0F, true, DEFAULTS);
        assertEquals(Verdict.ALREADY_FIRED, second.verdict());
        assertEquals(0.0F, second.focusSpent(), CLOSE);
        assertEquals(0.0F, DivergentFistRules.planWeaponHit(Float.NaN, false, DEFAULTS).focusSpent(), CLOSE);
    }

    @Test
    void aSwingThatHitsSeveralMobsFiresOnTheFirstOnly() {
        // The second mob of the same swing: Divergent Fist has fired this tick already.
        Plan plan = DivergentFistRules.planHit(StyleStep.ECHO, 0.8F, true, true, true, DEFAULTS);
        assertEquals(Verdict.ALREADY_FIRED, plan.verdict());
        // The rest of the Focus stays for the next swing instead of being dumped on mob two.
        assertEquals(0.0F, plan.focusSpent(), CLOSE);
        assertEquals(0.8F, plan.focusLeft(), CLOSE);
    }

    @Test
    void aFistHitThatDoesNotFireKeepsTheFocus() {
        // Plan decision 1.12, the three cases. Below the price:
        Plan tooLow = plan(StyleStep.ECHO, 0.3F);
        assertFalse(tooLow.fires());
        assertEquals(0.0F, tooLow.focusSpent(), CLOSE);
        assertEquals(0.3F, tooLow.focusLeft(), CLOSE);
        // A second mob of the same swing:
        Plan secondMob = DivergentFistRules.planHit(StyleStep.LAG, 1.0F, true, true, true, DEFAULTS);
        assertFalse(secondMob.fires());
        assertEquals(0.0F, secondMob.focusSpent(), CLOSE);
        assertEquals(1.0F, secondMob.focusLeft(), CLOSE);
        // Another player as the target, or no target at all: no second impact can follow.
        Plan onAPlayer = DivergentFistRules.planHit(StyleStep.LAG, 1.0F, true, false, false, DEFAULTS);
        assertEquals(Verdict.NO_TARGET, onAPlayer.verdict());
        assertFalse(onAPlayer.fires());
        assertEquals(0.0F, onAPlayer.focusSpent(), CLOSE);
        assertEquals(1.0F, onAPlayer.focusLeft(), CLOSE);
        // A weapon in the same places still spends, because its charge is damage on the hit itself.
        assertEquals(0.3F, DivergentFistRules.planHit(StyleStep.ECHO, 0.3F, false, true, false, DEFAULTS).focusSpent(), CLOSE);
        assertEquals(1.0F, DivergentFistRules.planHit(StyleStep.LAG, 1.0F, false, false, false, DEFAULTS).focusSpent(), CLOSE);
    }

    // =====================================================================
    // A special move
    // =====================================================================

    /** The first blow of a special move on a mob. */
    private static Plan special(StyleStep step, float focus) {
        return DivergentFistRules.planSpecial(step, focus, true, true, DEFAULTS);
    }

    @Test
    void aSpecialTakesOneShareUntilEchoAndFromRhythmOnEverything() {
        assertEquals(1.0F, special(StyleStep.LAG, 1.0F).focusSpent(), CLOSE);
        assertEquals(0.5F, special(StyleStep.ECHO, 1.0F).focusSpent(), CLOSE);
        assertEquals(0.5F, special(StyleStep.ECHO, 1.0F).focusLeft(), CLOSE);
        assertEquals(1.0F, special(StyleStep.RHYTHM, 1.0F).focusSpent(), CLOSE);
        assertEquals(0.0F, special(StyleStep.RHYTHM, 1.0F).focusLeft(), CLOSE);
        // Two punches at Mastery have taken a half; the special takes the other half in one blow.
        assertEquals(0.5F, special(StyleStep.MASTERY, 0.5F).focusSpent(), CLOSE);
        assertEquals(0.0F, special(StyleStep.MASTERY, 0.5F).focusLeft(), CLOSE);
    }

    @Test
    void aSpecialWithoutEnoughFocusHitsWithoutEnergyAndKeepsIt() {
        assertEquals(Verdict.EMPTY_FOCUS, special(StyleStep.LAG, 0.0F).verdict());
        assertEquals(Verdict.FOCUS_TOO_LOW, special(StyleStep.LAG, 0.5F).verdict());
        assertEquals(0.5F, special(StyleStep.LAG, 0.5F).focusLeft(), CLOSE);
        assertEquals(Verdict.FOCUS_TOO_LOW, special(StyleStep.MASTERY, 0.1F).verdict());
    }

    @Test
    void aSpecialSpendsItsFocusOnce() {
        Plan later = DivergentFistRules.planSpecial(StyleStep.ECHO, 0.5F, true, false, DEFAULTS);
        assertEquals(Verdict.ALREADY_FIRED, later.verdict());
        assertEquals(0.5F, later.focusLeft(), CLOSE);
    }

    // =====================================================================
    // The second impact
    // =====================================================================

    @Test
    void theSecondImpactComesOneSecondAfterTheFist() {
        // The author's word, after playing it: at 0.3 seconds the impact fell together
        // with the punch. One second is 20 game ticks.
        assertEquals(20, DivergentFistRules.delayTicks(DEFAULTS));
    }

    @Test
    void theDelayFollowsTheConfiguredSeconds() {
        assertEquals(6, DivergentFistRules.delayTicks(withDelay(0.3F)));
        assertEquals(30, DivergentFistRules.delayTicks(withDelay(1.5F)));
    }

    @Test
    void theSecondImpactIsNeverInTheSameTickAsTheFist() {
        assertEquals(1, DivergentFistRules.delayTicks(withDelay(0.0F)));
    }

    @Test
    void theImpactIsTheEnergyOfTheStepTimesTheFocusThePunchSpent() {
        // Plan section 5: impact damage = energyDamage(step) x Focus spent x armor strength.
        // Balanced: Lag spends 1.0, impact 6. Echo spends 0.5, impact 4.5.
        // Mastery spends 0.25, impact 3.
        assertEquals(6.0F, DivergentFistRules.impactDamage(StyleStep.LAG, 1.0F, 1.0F, DEFAULTS), CLOSE);
        assertEquals(4.5F, DivergentFistRules.impactDamage(StyleStep.ECHO, 0.5F, 1.0F, DEFAULTS), CLOSE);
        assertEquals(10.0F / 3.0F, DivergentFistRules.impactDamage(StyleStep.RHYTHM, 1.0F / 3.0F, 1.0F, DEFAULTS), CLOSE);
        assertEquals(3.0F, DivergentFistRules.impactDamage(StyleStep.MASTERY, 0.25F, 1.0F, DEFAULTS), CLOSE);
        // Canon: 10 at Lag, two impacts of 7 at Echo, three of 6 at Rhythm, four of 5.5 at Mastery.
        assertEquals(10.0F, DivergentFistRules.impactDamage(StyleStep.LAG, 1.0F, 1.0F, with(CANON)), CLOSE);
        assertEquals(7.0F, DivergentFistRules.impactDamage(StyleStep.ECHO, 0.5F, 1.0F, with(CANON)), CLOSE);
        assertEquals(6.0F, DivergentFistRules.impactDamage(StyleStep.RHYTHM, 1.0F / 3.0F, 1.0F, with(CANON)), CLOSE);
        assertEquals(5.5F, DivergentFistRules.impactDamage(StyleStep.MASTERY, 0.25F, 1.0F, with(CANON)), CLOSE);
        // A Focus that leaked a little before the punch gives a little less.
        assertEquals(5.52F, DivergentFistRules.impactDamage(StyleStep.LAG, 0.92F, 1.0F, DEFAULTS), CLOSE);
    }

    @Test
    void theEnergyOfAFullFocusIsTheSameHoweverManyImpactsCarryIt() {
        for (Tuning tuning : new Tuning[] {DEFAULTS, with(CANON)}) {
            for (StyleStep step : StyleStep.values()) {
                float focus = 1.0F;
                float total = 0.0F;
                for (int hit = 0; hit < 20; hit++) {
                    Plan plan = DivergentFistRules.planHit(step, focus, true, true, false, tuning);
                    if (!plan.fires()) {
                        break;
                    }
                    total += DivergentFistRules.impactDamage(step, plan.focusSpent(), 1.0F, tuning);
                    focus = plan.focusLeft();
                }
                assertEquals(DivergentFistRules.energyDamage(step, tuning), total, CLOSE, step.id());
            }
        }
    }

    /**
     * Punches needed to kill a mob with this much health: a plain punch of 3.75 each, and one
     * full Focus that is not charged again. Armor and the second of delay are left out, as in
     * the table of the plan's section 5.
     */
    private static int punchesToKill(float health, StyleStep step, Tuning tuning) {
        float focus = 1.0F;
        float dealt = 0.0F;
        for (int punches = 1; punches <= 100; punches++) {
            dealt += 3.75F;
            Plan plan = DivergentFistRules.planHit(step, focus, true, true, false, tuning);
            if (plan.fires()) {
                dealt += DivergentFistRules.impactDamage(step, plan.focusSpent(), 1.0F, tuning);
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
        // Plan section 5, a zombie with 20 health: Balanced 4, 3, 3, 3 and Canon 3, 2, 3, 3.
        // Echo in Balanced was 4 punches while its energy was 8; with 9 the third punch kills.
        assertEquals(4, punchesToKill(20.0F, StyleStep.LAG, DEFAULTS));
        assertEquals(3, punchesToKill(20.0F, StyleStep.ECHO, DEFAULTS));
        assertEquals(3, punchesToKill(20.0F, StyleStep.RHYTHM, DEFAULTS));
        assertEquals(3, punchesToKill(20.0F, StyleStep.MASTERY, DEFAULTS));
        assertEquals(3, punchesToKill(20.0F, StyleStep.LAG, with(CANON)));
        assertEquals(2, punchesToKill(20.0F, StyleStep.ECHO, with(CANON)));
        assertEquals(3, punchesToKill(20.0F, StyleStep.RHYTHM, with(CANON)));
        assertEquals(3, punchesToKill(20.0F, StyleStep.MASTERY, with(CANON)));
        // Without any energy it takes six punches.
        assertEquals(6, punchesToKill(20.0F, StyleStep.LAG, with(new BalanceProfile.Numbers(0, 0, 0, 0, 0.5F, 0.25F))));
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
        assertEquals(1.8F, DivergentFistRules.impactDamage(StyleStep.LAG, 1.0F, 0.3F, DEFAULTS), CLOSE);
        assertEquals(0.0F, DivergentFistRules.impactDamage(StyleStep.LAG, 1.0F, Float.NaN, DEFAULTS), CLOSE);
        assertEquals(0.0F, DivergentFistRules.impactDamage(StyleStep.LAG, Float.NaN, 1.0F, DEFAULTS), CLOSE);
    }

    // =====================================================================
    // A config with odd values must not break the game
    // =====================================================================

    @Test
    void oddConfigValuesAreReadAsTheNearestSaneOnes() {
        Tuning odd = new Tuning(new BalanceProfile.Numbers(-3.0F, Float.NaN, 0.0F, 0.0F, 0.0F, 0.0F), Float.NaN, -1.0F,
            new StyleLadderRules.Tuning(0, -4, 3, 4, -1.0F, 5, 6, 3.0F, 1, 60));
        // A Lag threshold that is not above zero, and impacts below one: the energy is never
        // free. One impact per Focus, which needs and takes the whole Focus.
        Plan atLag = DivergentFistRules.planHit(StyleStep.LAG, 0.1F, true, true, false, odd);
        assertEquals(Verdict.FOCUS_TOO_LOW, atLag.verdict());
        Plan fullAtLag = DivergentFistRules.planHit(StyleStep.LAG, 1.0F, true, true, false, odd);
        assertTrue(fullAtLag.fires());
        assertEquals(1.0F, fullAtLag.focusSpent(), CLOSE);
        Plan fullAtEcho = DivergentFistRules.planHit(StyleStep.ECHO, 1.0F, true, true, false, odd);
        assertTrue(fullAtEcho.fires());
        assertEquals(1.0F, fullAtEcho.focusSpent(), CLOSE);
        // A Lag threshold that is no number is read the same way.
        Tuning noNumber = new Tuning(BALANCED, 1.0F, 0.8F, new StyleLadderRules.Tuning(1, 2, 3, 4, Float.NaN, 5, 6, 3.0F, 1, 60));
        assertEquals(1.0F, DivergentFistRules.focusNeeded(StyleStep.LAG, noNumber), CLOSE);
        // An energy damage that is negative or no number: the impact deals nothing.
        assertEquals(0.0F, DivergentFistRules.impactDamage(StyleStep.LAG, 1.0F, 1.0F, odd), CLOSE);
        assertEquals(0.0F, DivergentFistRules.impactDamage(StyleStep.ECHO, 1.0F, 1.0F, odd), CLOSE);
        assertEquals(0.0F, DivergentFistRules.impactDamage(StyleStep.LAG, 1.0F, 1.0F, new Tuning(null, 1.0F, 0.8F, LADDER)), CLOSE);
        assertEquals(1, DivergentFistRules.delayTicks(odd));
    }

    @Test
    void aFocusAboveFullCountsAsFull() {
        Plan plan = plan(StyleStep.ECHO, 1.7F);
        assertEquals(0.5F, plan.focusSpent(), CLOSE);
        assertEquals(0.5F, plan.focusLeft(), CLOSE);
    }

    @Test
    void aLeapOfTheChaseTakesItsOwnPartAtEveryStep() {
        float third = 1.0F / 3.0F;
        Plan first = DivergentFistRules.planPart(third, 1.0F, true, true);
        assertTrue(first.fires());
        assertEquals(third, first.focusSpent(), 0.001F);
        Plan second = DivergentFistRules.planPart(third, first.focusLeft(), true, true);
        Plan last = DivergentFistRules.planPart(third, second.focusLeft(), true, true);
        assertEquals(third, last.focusSpent(), 0.001F);
        assertEquals(0.0F, last.focusLeft(), 0.0F);
        // With less left it takes the rest, and with nothing left it carries nothing.
        assertEquals(0.2F, DivergentFistRules.planPart(third, 0.2F, true, true).focusSpent(), 0.001F);
        assertFalse(DivergentFistRules.planPart(third, 0.0F, true, true).fires());
        // Once per leap, and only when there is somebody the impact can follow.
        assertFalse(DivergentFistRules.planPart(third, 1.0F, true, false).fires());
        assertFalse(DivergentFistRules.planPart(third, 1.0F, false, true).fires());
    }

    /** In the Zone a strengthened attack costs nothing: the fist is worth what the step would have paid, even with nothing in the Focus. */
    @Test
    void inTheZoneAFistFiresForNothingAndIsWorthThePriceOfTheStep() {
        assertEquals(new Plan(Verdict.FIRES, 0.5F, 0.0F, 0.0F), DivergentFistRules.planFreeHit(StyleStep.ECHO, 0.0F, true, false, DEFAULTS));
        assertEquals(new Plan(Verdict.FIRES, 0.25F, 0.7F, 0.0F), DivergentFistRules.planFreeHit(StyleStep.MASTERY, 0.7F, true, false, DEFAULTS));
        assertEquals(new Plan(Verdict.ALREADY_FIRED, 0.0F, 0.7F, 0.0F), DivergentFistRules.planFreeHit(StyleStep.ECHO, 0.7F, true, true, DEFAULTS));
        assertEquals(new Plan(Verdict.NO_TARGET, 0.0F, 0.7F, 0.0F), DivergentFistRules.planFreeHit(StyleStep.ECHO, 0.7F, false, false, DEFAULTS));
    }
}
