package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.ce.CeModel;
import com.sorcery.epicfightsorcery.ce.CeTuning;
import com.sorcery.epicfightsorcery.ce.WeaponTuning;
import com.sorcery.epicfightsorcery.config.BalanceProfile;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.technique.DivergentFistRules;
import org.junit.jupiter.api.Test;

/** The energy display promises what a hit then does: the same rules, asked before the hit. */
class FocusBlowsTest {

    /** The default config: 1, 2, 3 and 4 impacts per full Focus, and Lag fires from 90%. */
    private static final DivergentFistRules.Tuning TUNING = new DivergentFistRules.Tuning(
        BalanceProfile.BALANCED.defaults(), 1.0F, 0.8F,
        new StyleLadderRules.Tuning(1, 2, 3, 4, 0.9F, 20, 3, 1.5F, 10, 30));
    private static final FightingStyleRules.Modifiers PLAIN = FightingStyleRules.Modifiers.PLAIN;

    private static FocusBlows fists(StyleStep step, float focus) {
        return FocusBlows.ofFists(step, focus, 1.0F, PLAIN, false, TUNING);
    }

    @Test
    void lagFiresFromNinetyPercentAndTakesEverything() {
        FocusBlows notYet = fists(StyleStep.LAG, 0.89F);
        assertEquals(0, notYet.ready());
        assertNull(notYet.next());
        assertNull(notYet.strongest());
        assertEquals("-", notYet.damageText());
        assertArrayEquals(new float[] {0.9F}, notYet.marks());

        FocusBlows ready = fists(StyleStep.LAG, 0.95F);
        assertEquals(1, ready.ready());
        assertEquals(new FocusBlows.Share(0.0F, 0.95F), ready.next());
        assertEquals("6", fists(StyleStep.LAG, 1.0F).damageText());
    }

    @Test
    void aHigherStepSplitsTheFocusAndThePunchTakesTheLastWholePart() {
        FocusBlows echo = fists(StyleStep.ECHO, 0.85F);
        assertEquals(2, echo.parts());
        assertEquals(1, echo.ready());
        assertEquals(new FocusBlows.Share(0.0F, 0.5F), echo.next());
        assertEquals("4.5", echo.damageText());

        FocusBlows mastery = fists(StyleStep.MASTERY, 1.0F);
        assertEquals(4, mastery.ready());
        assertEquals(new FocusBlows.Share(0.75F, 1.0F), mastery.next());
        assertArrayEquals(new float[] {0.25F, 0.5F, 0.75F}, mastery.marks());
        assertEquals("3", mastery.damageText());
    }

    @Test
    void fromRhythmOnTheStrongestBlowIsTheSpecialWithTheWholeFocus() {
        FocusBlows echo = FocusBlows.ofFists(StyleStep.ECHO, 1.0F, 1.0F, PLAIN, true, TUNING);
        assertEquals(echo.next(), echo.strongest());
        assertEquals("4.5", echo.damageText());

        FocusBlows mastery = FocusBlows.ofFists(StyleStep.MASTERY, 1.0F, 1.0F, PLAIN, true, TUNING);
        assertEquals(new FocusBlows.Share(0.75F, 1.0F), mastery.next());
        assertEquals(new FocusBlows.Share(0.0F, 1.0F), mastery.strongest());
        assertEquals("12", mastery.damageText());

        // One punch is left in the Focus: the special takes the same as the punch, and the bit above it.
        assertEquals(new FocusBlows.Share(0.0F, 0.3F), FocusBlows.ofFists(StyleStep.MASTERY, 0.3F, 1.0F, PLAIN, true, TUNING).strongest());
        assertNull(FocusBlows.ofFists(StyleStep.MASTERY, 0.2F, 1.0F, PLAIN, true, TUNING).strongest());
    }

    /** Plays a whole Focus through the rules of the real hit and compares the display before every punch. */
    @Test
    void theDisplayCountsAsManyBlowsAsThereAre() {
        for (StyleStep step : StyleStep.values()) {
            float focus = 1.0F;
            int parts = StyleLadderRules.impacts(step, TUNING.ladder());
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
    void anOddConfigIsCountedByTheRulesToo() {
        // Two impacts at Lag, and it fires from 30%: at 85% the second punch still has 35% to fire with.
        DivergentFistRules.Tuning odd = new DivergentFistRules.Tuning(BalanceProfile.BALANCED.defaults(), 1.0F, 0.8F,
            new StyleLadderRules.Tuning(2, 2, 3, 4, 0.3F, 20, 3, 1.5F, 10, 30));
        assertEquals(2, FocusBlows.ofFists(StyleStep.LAG, 0.85F, 1.0F, PLAIN, false, odd).ready());
        // The marked piece never reaches past what is in the Focus.
        assertEquals(0.35F, FocusBlows.ofFists(StyleStep.LAG, 0.35F, 1.0F, PLAIN, false, odd).next().to(), 0.001F);
    }

    @Test
    void styleAndArmorAreInTheDamage() {
        FightingStyleRules.Modifiers strong = new FightingStyleRules.Modifiers(1.0F, 0.8F, 1.5F);
        assertEquals("9", FocusBlows.ofFists(StyleStep.LAG, 1.0F, 1.0F, strong, false, TUNING).damageText());
        assertEquals("1.8", FocusBlows.ofFists(StyleStep.LAG, 1.0F, 0.3F, PLAIN, false, TUNING).damageText());
    }

    @Test
    void aWeaponTakesTheWholeFocusFromAnAlmostFullOne() {
        CeTuning ce = new CeTuning(7, 20, 0.7F, 0.5F, 0.25F, 1.0F, 3.0F, 100.0F, 30.0F, 0.02F, 6.0F);
        WeaponTuning weapon = new WeaponTuning(0.5F, 2);
        FocusBlows blows = FocusBlows.ofWeapon(1.0F, 1.0F, CeModel.Carrier.WEAPON, ce, weapon, TUNING);
        assertEquals(1, blows.parts());
        assertEquals(1, blows.ready());
        assertEquals(new FocusBlows.Share(0.0F, 1.0F), blows.next());
        assertEquals("3", blows.damageText());
        // One mark, where Lag has its own: the level from which the hit takes the Focus.
        assertEquals(1, blows.marks().length);
        assertEquals(DivergentFistRules.weaponFocusNeeded(TUNING), blows.marks()[0], 0.0001F);

        // Until Dec 25 a weapon took whatever was there. Now less than that level is not ready.
        FocusBlows little = FocusBlows.ofWeapon(0.4F, 1.0F, CeModel.Carrier.WEAPON, ce, weapon, TUNING);
        assertEquals(0, little.ready());
        assertNull(little.next());

        FocusBlows empty = FocusBlows.ofWeapon(0.0F, 1.0F, CeModel.Carrier.WEAPON, ce, weapon, TUNING);
        assertEquals(0, empty.ready());
        assertNull(empty.strongest());
    }

    @Test
    void largeDamageIsAWholeNumber() {
        assertEquals("13", new FocusBlows(1, 1.0F, 1, null, new FocusBlows.Share(0.0F, 1.0F), 12.6F).damageText());
        assertEquals("9.9", new FocusBlows(1, 1.0F, 1, null, new FocusBlows.Share(0.0F, 1.0F), 9.94F).damageText());
        assertEquals("10", new FocusBlows(1, 1.0F, 1, null, new FocusBlows.Share(0.0F, 1.0F), 9.96F).damageText());
    }

    @Test
    void withoutTheEnergyKeyNoBlowIsMarkedButTheDisplayStillKnowsWhatTheFocusHolds() {
        FocusBlows full = fists(StyleStep.MASTERY, 1.0F);
        FocusBlows plain = full.plain();
        assertNull(plain.strongest(), "the next blow is plain: no share of the Focus is golden");
        assertEquals("-", plain.damageText());
        assertEquals(full.ready(), plain.ready(), "how many blows the Focus pays for lights the display up, key or not");
        assertEquals(full.next(), plain.next());
        assertEquals(full.parts(), plain.parts());
    }
}
