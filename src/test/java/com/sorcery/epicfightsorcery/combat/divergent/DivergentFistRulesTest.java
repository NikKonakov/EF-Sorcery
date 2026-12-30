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

    /** The default style ladder: 2, 4, 4 and 6 cells in a full Focus, 2 for a hit with a weapon. */
    private static final StyleLadderRules.Tuning LADDER = ladder(BALANCED);

    /** The same with the cells of a balance profile on top. */
    private static StyleLadderRules.Tuning ladder(BalanceProfile.Numbers profile) {
        return new StyleLadderRules.Tuning(2, 4, 4, 6, profile.extraFocusCells(), 2, 5, 6, 3.0F, 1, 60);
    }

    /** The default config. */
    private static final Tuning DEFAULTS = new Tuning(
        BALANCED, // the profile: a second impact is worth one plain punch, a timed hit 1.75
        StagePunches.same(3.75F),    // the plain punch
        1.0F,     // seconds between the fist and the second impact
        0.8F,     // seconds the target is stunned
        LADDER);

    /** The default config with another profile in use. */
    private static Tuning with(BalanceProfile.Numbers profile) {
        return new Tuning(profile, StagePunches.same(3.75F), 1.0F, 0.8F, ladder(profile));
    }

    /** The default config with another delay. */
    private static Tuning withDelay(float seconds) {
        return new Tuning(BALANCED, StagePunches.same(3.75F), seconds, 0.8F, LADDER);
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
    // Lag: two cells, so two punches
    // =====================================================================

    @Test
    void atLagAFullFocusPaysForTwoPunches() {
        Plan first = plan(StyleStep.LAG, 1.0F);
        assertEquals(0.5F, first.focusSpent(), CLOSE);
        Plan second = plan(StyleStep.LAG, first.focusLeft());
        assertTrue(second.fires());
        assertEquals(0.0F, second.focusLeft(), CLOSE);
    }

    @Test
    void aCellThatLeakedALittlePaysForNothing() {
        // After its hold the Focus leaks: the cell on top is lost for a blow first, the whole ones below it stay.
        Plan first = plan(StyleStep.LAG, 0.92F);
        assertTrue(first.fires());
        assertEquals(0.5F, first.focusSpent(), CLOSE);
        assertEquals(Verdict.FOCUS_TOO_LOW, plan(StyleStep.LAG, first.focusLeft()).verdict());
    }

    @Test
    void lessThanACellFiresNothingAndIsKept() {
        Plan plan = plan(StyleStep.LAG, 0.4F);
        assertEquals(Verdict.FOCUS_TOO_LOW, plan.verdict());
        assertFalse(plan.fires());
        // Nothing is spent: the player can go on charging.
        assertEquals(0.0F, plan.focusSpent(), CLOSE);
        assertEquals(0.4F, plan.focusLeft(), CLOSE);
        // And the plan says how much would have been enough.
        assertEquals(0.5F, plan.focusNeeded(), CLOSE);
    }

    // =====================================================================
    // Every step: the price of a punch is one cell
    // =====================================================================

    @Test
    void aPunchCostsOneCell() {
        assertEquals(0.25F, plan(StyleStep.ECHO, 1.0F).focusSpent(), CLOSE);
        assertEquals(0.75F, plan(StyleStep.ECHO, 1.0F).focusLeft(), CLOSE);
        assertEquals(0.25F, plan(StyleStep.RHYTHM, 1.0F).focusSpent(), CLOSE);
        assertEquals(1.0F / 6.0F, plan(StyleStep.MASTERY, 1.0F).focusSpent(), CLOSE);
        assertEquals(5.0F / 6.0F, plan(StyleStep.MASTERY, 1.0F).focusLeft(), CLOSE);
    }

    @Test
    void oneFullFocusHoldsAsManyImpactsAsItHasCells() {
        for (Tuning tuning : new Tuning[] {DEFAULTS, with(CANON)}) {
            for (StyleStep step : StyleStep.values()) {
                float[] result = firedAndLeft(step, tuning);
                assertEquals(StyleLadderRules.cells(step, tuning.ladder()), (int) result[0], step.id());
                // No crumb of the Focus is left behind by rounding, also not by six sixths.
                assertEquals(0.0F, result[1], step.id());
            }
        }
    }

    @Test
    void aFocusBelowThePriceIsKept() {
        Plan plan = plan(StyleStep.ECHO, 0.15F);
        assertEquals(Verdict.FOCUS_TOO_LOW, plan.verdict());
        assertEquals(0.0F, plan.focusSpent(), CLOSE);
        assertEquals(0.15F, plan.focusLeft(), CLOSE);
        assertEquals(0.25F, plan.focusNeeded(), CLOSE);
        // At Mastery the same share is still less than one of its smaller cells; a sixth is enough.
        assertEquals(Verdict.FOCUS_TOO_LOW, plan(StyleStep.MASTERY, 0.15F).verdict());
        assertTrue(plan(StyleStep.MASTERY, 0.17F).fires());
    }

    @Test
    void theCellsOfAStepCanBeSetInTheConfig() {
        Tuning five = new Tuning(BALANCED, StagePunches.same(3.75F), 1.0F, 0.8F, new StyleLadderRules.Tuning(2, 5, 4, 6, 0, 2, 5, 6, 3.0F, 1, 60));
        assertEquals(0.2F, DivergentFistRules.planHit(StyleStep.ECHO, 1.0F, true, true, false, five).focusSpent(), CLOSE);
        assertEquals(5, (int) firedAndLeft(StyleStep.ECHO, five)[0]);
    }

    // =====================================================================
    // Fists only, a real target only, and once per swing
    // =====================================================================

    @Test
    void aWeaponNeverFiresAndSpendsTwoCellsAtEveryStep() {
        for (StyleStep step : StyleStep.values()) {
            Plan plan = DivergentFistRules.planHit(step, 1.0F, false, true, false, DEFAULTS);
            assertEquals(Verdict.NOT_A_FIST, plan.verdict(), step.id());
            assertEquals(2.0F, StyleLadderRules.cellsOf(step, plan.focusSpent(), DEFAULTS.ladder()), CLOSE, step.id());
        }
    }

    /** A weapon asks for the energy too, takes two cells at every step, and with less nothing is taken. */
    @Test
    void aWeaponTakesTwoCells() {
        assertEquals(1.0F, DivergentFistRules.weaponFocusNeeded(StyleStep.LAG, DEFAULTS), CLOSE, "all two of them");
        assertEquals(0.5F, DivergentFistRules.weaponFocusNeeded(StyleStep.ECHO, DEFAULTS), CLOSE);
        assertEquals(1.0F / 3.0F, DivergentFistRules.weaponFocusNeeded(StyleStep.MASTERY, DEFAULTS), CLOSE);

        Plan full = DivergentFistRules.planWeaponHit(StyleStep.ECHO, 1.0F, false, DEFAULTS);
        assertEquals(Verdict.NOT_A_FIST, full.verdict());
        assertEquals(0.5F, full.focusSpent(), CLOSE);
        assertEquals(0.5F, full.focusLeft(), CLOSE);

        Plan little = DivergentFistRules.planWeaponHit(StyleStep.ECHO, 0.45F, false, DEFAULTS);
        assertEquals(Verdict.FOCUS_TOO_LOW, little.verdict());
        assertEquals(0.0F, little.focusSpent(), CLOSE);
        assertEquals(0.45F, little.focusLeft(), CLOSE);
        assertEquals(0.5F, little.focusNeeded(), CLOSE);

        assertEquals(Verdict.EMPTY_FOCUS, DivergentFistRules.planWeaponHit(StyleStep.ECHO, 0.0F, false, DEFAULTS).verdict());
        // The second enemy of the same swing takes nothing, whatever is left.
        Plan second = DivergentFistRules.planWeaponHit(StyleStep.ECHO, 1.0F, true, DEFAULTS);
        assertEquals(Verdict.ALREADY_FIRED, second.verdict());
        assertEquals(0.0F, second.focusSpent(), CLOSE);
        assertEquals(0.0F, DivergentFistRules.planWeaponHit(StyleStep.ECHO, Float.NaN, false, DEFAULTS).focusSpent(), CLOSE);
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
        Plan tooLow = plan(StyleStep.ECHO, 0.2F);
        assertFalse(tooLow.fires());
        assertEquals(0.0F, tooLow.focusSpent(), CLOSE);
        assertEquals(0.2F, tooLow.focusLeft(), CLOSE);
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
        // A weapon needs its two cells as well: one cell stays where it is.
        assertEquals(0.0F, DivergentFistRules.planHit(StyleStep.ECHO, 0.3F, false, true, false, DEFAULTS).focusSpent(), CLOSE);
        // It spends without a mob as the target too, because its charge is damage on the hit itself.
        assertEquals(1.0F, DivergentFistRules.planHit(StyleStep.LAG, 1.0F, false, false, false, DEFAULTS).focusSpent(), CLOSE);
    }

    // =====================================================================
    // A special move
    // =====================================================================

    /** The first blow of a special move for so many cells on a mob. */
    private static Plan special(StyleStep step, int cells, float focus) {
        return DivergentFistRules.planSpecial(StyleLadderRules.price(step, cells, LADDER), focus, true, true);
    }

    @Test
    void aSpecialTakesTheCellsOfItsCardAndLeavesTheRest() {
        assertEquals(0.5F, special(StyleStep.RHYTHM, 2, 1.0F).focusSpent(), CLOSE);
        assertEquals(0.5F, special(StyleStep.RHYTHM, 2, 1.0F).focusLeft(), CLOSE);
        assertEquals(0.75F, special(StyleStep.RHYTHM, 3, 1.0F).focusSpent(), CLOSE);
        assertEquals(0.0F, special(StyleStep.RHYTHM, 4, 1.0F).focusLeft(), CLOSE);
        // Two punches at Mastery have taken two cells; Final Blow takes the other four.
        assertTrue(special(StyleStep.MASTERY, 4, 4.0F / 6.0F).fires());
        assertEquals(0.0F, special(StyleStep.MASTERY, 4, 4.0F / 6.0F).focusLeft(), CLOSE);
    }

    @Test
    void aSpecialWithoutEnoughFocusHitsWithoutEnergyAndKeepsIt() {
        assertEquals(Verdict.EMPTY_FOCUS, special(StyleStep.RHYTHM, 2, 0.0F).verdict());
        assertEquals(Verdict.FOCUS_TOO_LOW, special(StyleStep.RHYTHM, 3, 0.7F).verdict());
        assertEquals(0.7F, special(StyleStep.RHYTHM, 3, 0.7F).focusLeft(), CLOSE);
    }

    @Test
    void aSpecialSpendsItsFocusOnce() {
        Plan later = DivergentFistRules.planSpecial(0.5F, 0.5F, true, false);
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

    /** The damage that one cell brings a second after the fist. */
    private static float ofOneCell(StyleStep step, Tuning tuning) {
        return DivergentFistRules.impactDamage(step, StyleLadderRules.punch(step, tuning.ladder()), 1.0F, tuning);
    }

    @Test
    void theSecondImpactOfAPunchIsWorthThePunchItself() {
        // "1x + 1x = 2x": a plain punch deals 3.75, and so does its second impact, however long the magazine is.
        for (StyleStep step : StyleStep.values()) {
            assertEquals(3.75F, ofOneCell(step, DEFAULTS), CLOSE, step.id());
            assertEquals(3.75F * 1.25F, ofOneCell(step, with(CANON)), CLOSE, step.id());
        }
    }

    @Test
    void aTimedHitIsWorthMoreThanTheLateImpactOfTheSameCell() {
        // With the fist of 1x it comes to 2.75x in Balanced and 3x in Canon.
        assertEquals(3.75F * 1.75F, DivergentFistRules.timedHitDamage(StyleStep.ECHO, 0.25F, 1.0F, DEFAULTS), CLOSE);
        assertEquals(3.75F * 2.0F, DivergentFistRules.timedHitDamage(StyleStep.MASTERY, 0.125F, 1.0F, with(CANON)), CLOSE);
        assertEquals(0.0F, DivergentFistRules.timedHitDamage(StyleStep.ECHO, 0.0F, 1.0F, DEFAULTS), CLOSE);
    }

    @Test
    void everyCellOfASpecialIsWorthOnePunch() {
        for (int cells = 2; cells <= 4; cells++) {
            float paid = StyleLadderRules.price(StyleStep.MASTERY, cells, LADDER);
            assertEquals(3.75F * cells, DivergentFistRules.impactDamage(StyleStep.MASTERY, paid, 1.0F, DEFAULTS), CLOSE);
        }
    }

    @Test
    void aFullFocusBringsOnePunchOfEnergyForEachCell() {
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
                assertEquals(StyleLadderRules.cells(step, tuning.ladder()) * ofOneCell(step, tuning), total, 0.001F, step.id());
            }
        }
    }

    /**
     * Punches needed to kill a mob with this much health: a plain punch of 3.75 each, and one
     * full Focus that is not charged again. Armor and the second of delay are left out.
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
    void aZombieTakesThreeOrFourPunches() {
        // A zombie with 20 health. A punch with energy deals 7.5 in Balanced, so three of them are enough, and Lag has two cells.
        assertEquals(4, punchesToKill(20.0F, StyleStep.LAG, DEFAULTS));
        assertEquals(3, punchesToKill(20.0F, StyleStep.ECHO, DEFAULTS));
        assertEquals(3, punchesToKill(20.0F, StyleStep.MASTERY, DEFAULTS));
        assertEquals(3, punchesToKill(20.0F, StyleStep.LAG, with(CANON)));
        assertEquals(3, punchesToKill(20.0F, StyleStep.MASTERY, with(CANON)));
        // Without any energy it takes six punches.
        assertEquals(6, punchesToKill(20.0F, StyleStep.LAG, with(new BalanceProfile.Numbers(0, 0, 0, 1, 0.5F, 0.25F))));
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
        assertEquals(3.75F * 0.3F, DivergentFistRules.impactDamage(StyleStep.LAG, 0.5F, 0.3F, DEFAULTS), CLOSE);
        assertEquals(0.0F, DivergentFistRules.impactDamage(StyleStep.LAG, 1.0F, Float.NaN, DEFAULTS), CLOSE);
        assertEquals(0.0F, DivergentFistRules.impactDamage(StyleStep.LAG, Float.NaN, 1.0F, DEFAULTS), CLOSE);
    }

    // =====================================================================
    // A config with odd values must not break the game
    // =====================================================================

    @Test
    void oddConfigValuesAreReadAsTheNearestSaneOnes() {
        Tuning odd = new Tuning(new BalanceProfile.Numbers(-3.0F, Float.NaN, 0, 0.0F, 0.0F, 0.0F), StagePunches.same(3.75F), Float.NaN, -1.0F,
            new StyleLadderRules.Tuning(0, -4, 3, 4, 0, -2, 5, 6, 3.0F, 1, 60));
        // Cells below one: the energy is never free. There is one cell then, and a punch takes all of it.
        for (StyleStep step : new StyleStep[] {StyleStep.LAG, StyleStep.ECHO}) {
            assertEquals(Verdict.FOCUS_TOO_LOW, DivergentFistRules.planHit(step, 0.1F, true, true, false, odd).verdict());
            Plan full = DivergentFistRules.planHit(step, 1.0F, true, true, false, odd);
            assertTrue(full.fires());
            assertEquals(1.0F, full.focusSpent(), CLOSE);
        }
        assertEquals(0.25F, DivergentFistRules.weaponFocusNeeded(StyleStep.MASTERY, odd), CLOSE, "and a weapon takes one cell at least");
        // A factor that is negative or no number: the energy deals nothing.
        assertEquals(0.0F, DivergentFistRules.impactDamage(StyleStep.LAG, 1.0F, 1.0F, odd), CLOSE);
        assertEquals(0.0F, DivergentFistRules.timedHitDamage(StyleStep.LAG, 1.0F, 1.0F, odd), CLOSE);
        assertEquals(0.0F, DivergentFistRules.impactDamage(StyleStep.LAG, 1.0F, 1.0F, new Tuning(null, StagePunches.same(3.75F), 1.0F, 0.8F, LADDER)), CLOSE);
        assertEquals(0.0F, DivergentFistRules.impactDamage(StyleStep.LAG, 1.0F, 1.0F, new Tuning(BALANCED, StagePunches.same(Float.NaN), 1.0F, 0.8F, LADDER)), CLOSE);
        assertEquals(1, DivergentFistRules.delayTicks(odd));
    }

    @Test
    void aFocusAboveFullCountsAsFull() {
        Plan plan = plan(StyleStep.ECHO, 1.7F);
        assertEquals(0.25F, plan.focusSpent(), CLOSE);
        assertEquals(0.75F, plan.focusLeft(), CLOSE);
    }

    @Test
    void aSeriesOfLeapsTakesACellForEach() {
        float focus = 1.0F;
        for (int leap = 0; leap < 4; leap++) {
            Plan plan = special(StyleStep.RHYTHM, 1, focus);
            assertTrue(plan.fires());
            assertEquals(0.25F, plan.focusSpent(), CLOSE);
            focus = plan.focusLeft();
        }
        assertEquals(0.0F, focus, 0.0F);
        // Only when there is somebody the impact can follow.
        assertFalse(DivergentFistRules.planSpecial(0.25F, 1.0F, false, true).fires());
    }

    /** In the Zone a strengthened attack costs nothing: the fist is worth what the step would have paid, even with nothing in the Focus. */
    @Test
    void inTheZoneAFistFiresForNothingAndIsWorthThePriceOfTheStep() {
        assertEquals(new Plan(Verdict.FIRES, 0.25F, 0.0F, 0.0F), DivergentFistRules.planFreeHit(StyleStep.ECHO, 0.0F, true, false, DEFAULTS));
        assertEquals(new Plan(Verdict.FIRES, 1.0F / 6.0F, 0.7F, 0.0F), DivergentFistRules.planFreeHit(StyleStep.MASTERY, 0.7F, true, false, DEFAULTS));
        assertEquals(new Plan(Verdict.ALREADY_FIRED, 0.0F, 0.7F, 0.0F), DivergentFistRules.planFreeHit(StyleStep.ECHO, 0.7F, true, true, DEFAULTS));
        assertEquals(new Plan(Verdict.NO_TARGET, 0.0F, 0.7F, 0.0F), DivergentFistRules.planFreeHit(StyleStep.ECHO, 0.7F, false, false, DEFAULTS));
    }
}
