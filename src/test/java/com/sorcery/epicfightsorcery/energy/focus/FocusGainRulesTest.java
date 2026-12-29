package com.sorcery.epicfightsorcery.energy.focus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.energy.focus.FocusGainRules.Action;
import com.sorcery.epicfightsorcery.energy.focus.FocusGainRules.Gain;
import com.sorcery.epicfightsorcery.energy.focus.FocusGainRules.Memory;
import com.sorcery.epicfightsorcery.energy.focus.FocusGainRules.Mix;
import com.sorcery.epicfightsorcery.energy.focus.FocusGainRules.Tuning;
import org.junit.jupiter.api.Test;

/**
 * What good fighting gives the Focus, one rule per test. The numbers are the ones a player sees with the
 * default config: a blow 6% of the bar, a parry 15%, a slipped blow 12%, a block 4%.
 */
class FocusGainRulesTest {

    private static final float CLOSE = 0.0001F;

    /** The default config. The mix lasts 6 seconds, 120 ticks. */
    private static final Tuning DEFAULTS = new Tuning(0.06F, 0.15F, 0.12F, 0.04F, 0.5F, 120, 2.0F, 0.25F);

    /** Ticks between two actions of a fight in these tests: 0.6 seconds. */
    private static final int STEP = 12;

    private static float fist(Action action, Memory memory, long now) {
        return FocusGainRules.gain(action, false, memory, now, DEFAULTS).amount();
    }

    @Test
    void fourBlowsThenAParryThenABlow() {
        Memory memory = new Memory();
        long now = 1000L;
        for (int blow = 0; blow < 4; blow++) {
            assertEquals(0.06F, fist(Action.BLOW, memory, now += STEP), CLOSE, "blow " + (blow + 1));
        }
        // He attacked before: the parry counts double. And he has defended now: so does the next blow.
        assertEquals(0.30F, fist(Action.PARRY, memory, now += STEP), CLOSE);
        assertEquals(0.12F, fist(Action.BLOW, memory, now + STEP), CLOSE);
    }

    @Test
    void whoOnlyParriesGetsAQuarterAndHisFirstBlowCountsDouble() {
        Memory memory = new Memory();
        long now = 1000L;
        for (int parry = 0; parry < 5; parry++) {
            assertEquals(0.0375F, fist(Action.PARRY, memory, now += STEP), CLOSE, "parry " + (parry + 1));
        }
        assertEquals(0.12F, fist(Action.BLOW, memory, now + STEP), CLOSE);
    }

    @Test
    void theMixIsOverAfterSixSeconds() {
        Memory memory = new Memory();
        fist(Action.PARRY, memory, 1000L);
        Gain inTime = FocusGainRules.gain(Action.BLOW, false, memory, 1120L, DEFAULTS);
        assertEquals(Mix.MIXED, inTime.mix(), "after exactly 6 seconds");
        assertTrue(inTime.isDoubled());
        Memory late = new Memory();
        fist(Action.PARRY, late, 1000L);
        Gain blow = FocusGainRules.gain(Action.BLOW, false, late, 1121L, DEFAULTS);
        assertEquals(Mix.PLAIN, blow.mix());
        assertFalse(blow.isDoubled());
        assertEquals(0.06F, blow.amount(), CLOSE);
        // And a defence that comes more than 6 seconds after the last blow is a defence only.
        assertEquals(Mix.DEFENCE_ONLY, FocusGainRules.gain(Action.DODGE, false, late, 1121L + 121L, DEFAULTS).mix());
    }

    @Test
    void ofTheBlowsOnOneRaisedGuardOnlyTheFirstCounts() {
        Memory memory = new Memory();
        long now = 1000L;
        memory.guardRaised();
        assertEquals(0.01F, fist(Action.BLOCK, memory, now), CLOSE);
        for (int blow = 0; blow < 4; blow++) {
            assertEquals(0.0F, fist(Action.BLOCK, memory, now += STEP), CLOSE);
        }
        // Those four are no defence for the mix either: 6 seconds after the first one the next blow is plain.
        assertEquals(Mix.PLAIN, FocusGainRules.gain(Action.BLOW, false, memory, 1121L, DEFAULTS).mix());
        memory.guardRaised();
        assertEquals(0.08F, fist(Action.BLOCK, memory, 1130L), CLOSE, "the guard raised again, after a blow");
    }

    @Test
    void ofTheBlowsSlippedInOneDodgeOnlyTheFirstCounts() {
        Memory memory = new Memory();
        memory.dodgeBegins();
        assertEquals(0.03F, fist(Action.DODGE, memory, 1000L), CLOSE);
        assertEquals(0.0F, fist(Action.DODGE, memory, 1001L), CLOSE);
        memory.dodgeBegins();
        assertEquals(0.03F, fist(Action.DODGE, memory, 1020L), CLOSE);
    }

    @Test
    void aBlowWithAWeaponGivesHalf() {
        Memory memory = new Memory();
        assertEquals(0.03F, FocusGainRules.gain(Action.BLOW, true, memory, 1000L, DEFAULTS).amount(), CLOSE);
        // A parry with a sword in the hand is a parry like any other.
        assertEquals(0.30F, FocusGainRules.gain(Action.PARRY, true, memory, 1010L, DEFAULTS).amount(), CLOSE);
    }

    @Test
    void theFocusNeverHoldsMoreThanOneBar() {
        Gain parry = new Gain(0.30F, Mix.MIXED);
        assertEquals(1.0F, FocusGainRules.after(0.9F, parry), CLOSE);
        assertEquals(0.5F, FocusGainRules.after(0.2F, parry), CLOSE);
        assertEquals(0.2F, FocusGainRules.after(0.2F, Gain.NOTHING), CLOSE);
    }

    @Test
    void theMixRunsOnlyWhileBothAreFresh() {
        Memory memory = new Memory();
        assertFalse(memory.isMixing(1000L, DEFAULTS));
        fist(Action.BLOW, memory, 1000L);
        assertFalse(memory.isMixing(1001L, DEFAULTS), "a blow alone is no mix");
        fist(Action.PARRY, memory, 1010L);
        assertTrue(memory.isMixing(1011L, DEFAULTS));
        assertTrue(memory.isMixing(1120L, DEFAULTS));
        assertFalse(memory.isMixing(1121L, DEFAULTS), "6 seconds after the blow");
    }

    @Test
    void aClockSetBackStartsNoMix() {
        Memory memory = new Memory();
        fist(Action.PARRY, memory, 5000L);
        assertEquals(Mix.PLAIN, FocusGainRules.gain(Action.BLOW, false, memory, 100L, DEFAULTS).mix());
    }

    @Test
    void oddNumbersGiveNothingInsteadOfTakingSomething() {
        Tuning odd = new Tuning(-0.06F, Float.NaN, 0.12F, 0.04F, 3.0F, 120, -2.0F, Float.NaN);
        Memory memory = new Memory();
        assertEquals(0.0F, FocusGainRules.gain(Action.BLOW, true, memory, 1000L, odd).amount(), CLOSE);
        assertEquals(0.0F, FocusGainRules.gain(Action.PARRY, false, memory, 1001L, odd).amount(), CLOSE);
        memory.dodgeBegins();
        assertEquals(0.0F, FocusGainRules.gain(Action.DODGE, false, memory, 2000L, odd).amount(), CLOSE);
        assertEquals(0.4F, FocusGainRules.after(0.4F, new Gain(Float.NaN, Mix.PLAIN)), CLOSE);
    }

    @Test
    void theMixRunsUntilTheOlderOfBlowAndDefenceIsSixSecondsAgo() {
        Memory memory = new Memory();
        assertEquals(0, memory.mixTicksLeft(1000L, DEFAULTS), "nothing happened yet");
        fist(Action.BLOW, memory, 1000L);
        assertEquals(0, memory.mixTicksLeft(1010L, DEFAULTS), "a blow alone is no mix");
        fist(Action.PARRY, memory, 1040L);
        // The blow is the older one: it was 40 ticks ago, so 80 of the 120 are left.
        assertEquals(80, memory.mixTicksLeft(1040L, DEFAULTS));
        assertEquals(0, memory.mixTicksLeft(1120L, DEFAULTS));
        assertEquals(0, memory.mixTicksLeft(1121L, DEFAULTS), "the blow is too long ago");
        // A new blow, and the parry is the older one now.
        fist(Action.BLOW, memory, 1100L);
        assertEquals(60, memory.mixTicksLeft(1100L, DEFAULTS));
    }
}
