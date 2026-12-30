package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.combat.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.core.config.BalanceProfile;
import com.sorcery.epicfightsorcery.core.config.StagePunches;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.CeTuning;
import com.sorcery.epicfightsorcery.energy.focus.WeaponTuning;
import org.junit.jupiter.api.Test;

/** The energy display promises what a hit then does: the same rules, asked before the hit. */
class FocusBlowsTest {

    /** The default config: 2, 4, 4 and 6 cells in a full Focus, and 2 for a hit with a weapon. */
    private static final DivergentFistRules.Tuning TUNING = new DivergentFistRules.Tuning(
        BalanceProfile.BALANCED.defaults(), StagePunches.same(3.75F), 1.0F, 0.8F,
        new StyleLadderRules.Tuning(2, 4, 4, 6, 0, 2, 20, 3, 1.5F, 10, 30));
    private static final FightingStyleRules.Modifiers PLAIN = FightingStyleRules.Modifiers.PLAIN;

    private static FocusBlows fists(StyleStep step, float focus) {
        return FocusBlows.ofFists(step, focus, 1.0F, PLAIN, TUNING);
    }

    @Test
    void lagHasTwoCellsAndAPunchTakesOne() {
        FocusBlows notYet = fists(StyleStep.LAG, 0.49F);
        assertEquals(0, notYet.ready());
        assertNull(notYet.next());
        assertEquals("3.8", notYet.damageText(), "what the punch adds as soon as a cell is full");
        assertArrayEquals(new float[] {0.5F}, notYet.marks());

        FocusBlows ready = fists(StyleStep.LAG, 0.95F);
        assertEquals(1, ready.ready());
        assertEquals(new FocusBlows.Share(0.0F, 0.5F), ready.next());
        assertEquals(2, fists(StyleStep.LAG, 1.0F).ready());
    }

    @Test
    void aHigherStepHasMoreCellsAndThePunchTakesTheLastFullOne() {
        FocusBlows echo = fists(StyleStep.ECHO, 0.85F);
        assertEquals(4, echo.parts());
        assertEquals(3, echo.ready());
        assertEquals(new FocusBlows.Share(0.5F, 0.75F), echo.next());
        assertArrayEquals(new float[] {0.25F, 0.5F, 0.75F}, echo.marks());

        FocusBlows mastery = fists(StyleStep.MASTERY, 1.0F);
        assertEquals(6, mastery.ready());
        assertEquals(new FocusBlows.Share(5.0F / 6.0F, 1.0F), mastery.next());
        assertEquals(echo.damageText(), mastery.damageText(), "a longer magazine does not make the single blow weaker");
    }

    /** The value is shown always, without a dash. */
    @Test
    void theDamageIsThereWhateverTheFocusHolds() {
        for (StyleStep step : StyleStep.values()) {
            for (float focus = 0.0F; focus <= 1.0F; focus += 0.05F) {
                assertEquals(fists(step, 1.0F).damageText(), fists(step, focus).damageText(), step + " at " + focus);
            }
        }
    }

    /** Plays a whole Focus through the rules of the real hit and compares the display before every punch. */
    @Test
    void theDisplayCountsAsManyBlowsAsThereAre() {
        for (StyleStep step : StyleStep.values()) {
            float focus = 1.0F;
            int parts = StyleLadderRules.cells(step, TUNING.ladder());
            for (int left = parts; left > 0; left--) {
                FocusBlows shown = fists(step, focus);
                assertEquals(left, shown.ready(), step + " at " + focus);
                DivergentFistRules.Plan hit = DivergentFistRules.planHit(step, focus, true, true, false, TUNING);
                assertTrue(hit.fires());
                assertEquals(DivergentFistRules.impactDamage(step, hit.focusSpent(), 1.0F, TUNING), shown.damage(), 0.0001F);
                focus = hit.focusLeft();
            }
            assertEquals(0, fists(step, focus).ready(), "nothing is left at " + step);
        }
    }

    @Test
    void theProfileWithMoreCellsShowsThem() {
        DivergentFistRules.Tuning canon = new DivergentFistRules.Tuning(BalanceProfile.CANON.defaults(), StagePunches.same(3.75F), 1.0F, 0.8F,
            new StyleLadderRules.Tuning(2, 4, 4, 6, BalanceProfile.CANON.defaults().extraFocusCells(), 2, 20, 3, 1.5F, 10, 30));
        FocusBlows full = FocusBlows.ofFists(StyleStep.MASTERY, 1.0F, 1.0F, PLAIN, canon);
        assertEquals(8, full.parts());
        assertEquals(8, full.ready());
        assertEquals(7, full.marks().length);
        assertEquals("4.7", full.damageText());
    }

    @Test
    void styleAndArmorAreInTheDamage() {
        FightingStyleRules.Modifiers strong = new FightingStyleRules.Modifiers(1.0F, 0.8F, 1.5F);
        assertEquals("5.6", FocusBlows.ofFists(StyleStep.LAG, 1.0F, 1.0F, strong, TUNING).damageText());
        assertEquals("1.1", FocusBlows.ofFists(StyleStep.LAG, 1.0F, 0.3F, PLAIN, TUNING).damageText());
    }

    @Test
    void aWeaponTakesTheTwoTopmostFullCells() {
        CeTuning ce = new CeTuning(7, 20, 0.7F, 0.5F, 0.25F, 1.0F, 0.03F, 100.0F, 0.3F, 0.02F, 6.0F, 1.0F);
        WeaponTuning weapon = new WeaponTuning(0.5F, 2);
        FocusBlows full = FocusBlows.ofWeapon(StyleStep.ECHO, 1.0F, 1.0F, CeModel.Carrier.WEAPON, ce, weapon, TUNING);
        assertEquals(4, full.parts());
        assertEquals(2, full.ready());
        assertEquals(new FocusBlows.Share(0.5F, 1.0F), full.next());
        assertEquals("3", full.damageText());

        FocusBlows three = FocusBlows.ofWeapon(StyleStep.ECHO, 0.8F, 1.0F, CeModel.Carrier.WEAPON, ce, weapon, TUNING);
        assertEquals(1, three.ready());
        assertEquals(new FocusBlows.Share(0.25F, 0.75F), three.next());
        assertEquals("3", three.damageText(), "the bonus is the same whatever is in the bar");

        FocusBlows little = FocusBlows.ofWeapon(StyleStep.ECHO, 0.4F, 1.0F, CeModel.Carrier.WEAPON, ce, weapon, TUNING);
        assertEquals(0, little.ready());
        assertNull(little.next());
        assertEquals("3", little.damageText());
    }

    @Test
    void largeDamageIsAWholeNumber() {
        assertEquals("13", new FocusBlows(1, 1.0F, 1, new FocusBlows.Share(0.0F, 1.0F), 12.6F).damageText());
        assertEquals("9.9", new FocusBlows(1, 1.0F, 1, new FocusBlows.Share(0.0F, 1.0F), 9.94F).damageText());
        assertEquals("10", new FocusBlows(1, 1.0F, 1, new FocusBlows.Share(0.0F, 1.0F), 9.96F).damageText());
    }
}
