package com.sorcery.epicfightsorcery.combat.hitstop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Proves the arithmetic of the hit-stop. The defaults of the config are checked in {@link HitStopScaleTest}. */
class HitStopRulesTest {

    private static HitStopRules.Tuning tuning(boolean enabled, float strength) {
        Map<HitKind, Float> seconds = new EnumMap<>(HitKind.class);
        seconds.put(HitKind.COMBO, 0.05F);
        seconds.put(HitKind.LAST, 0.1F);
        seconds.put(HitKind.BLACK_FLASH, 0.5F);
        seconds.put(HitKind.AIR, 0.0F);
        return new HitStopRules.Tuning(enabled, strength, seconds, 0.04F);
    }

    @Test
    void theKindTheChargeTheStyleAndTheStrengthMakeTheLength() {
        assertEquals(0.05F, HitStopRules.seconds(HitKind.COMBO, false, 1.0F, tuning(true, 1.0F)), 1.0E-6F);
        assertEquals(0.09F, HitStopRules.seconds(HitKind.COMBO, true, 1.0F, tuning(true, 1.0F)), 1.0E-6F);
        assertEquals(0.13F, HitStopRules.seconds(HitKind.LAST, false, 1.3F, tuning(true, 1.0F)), 1.0E-6F);
        assertEquals(0.28F, HitStopRules.seconds(HitKind.LAST, true, 1.0F, tuning(true, 2.0F)), 1.0E-6F);
    }

    @Test
    void switchedOffMeansNothingIsHeld() {
        assertEquals(0.0F, HitStopRules.seconds(HitKind.BLACK_FLASH, true, 1.0F, tuning(false, 1.0F)));
        assertEquals(0.0F, HitStopRules.seconds(HitKind.COMBO, true, 1.0F, tuning(true, 0.0F)));
        // 0 seconds for one kind switches that kind off, a charge does not bring it back.
        assertEquals(0.0F, HitStopRules.seconds(HitKind.AIR, true, 1.0F, tuning(true, 1.0F)));
        // A kind the config does not know, and no kind at all.
        assertEquals(0.0F, HitStopRules.seconds(HitKind.SPECIAL, false, 1.0F, tuning(true, 1.0F)));
        assertEquals(0.0F, HitStopRules.seconds(null, false, 1.0F, tuning(true, 1.0F)));
    }

    @Test
    void noHoldLooksLikeAFrozenGameAndNoneIsShorterThanAPicture() {
        assertEquals(HitStopRules.MAX_BLACK_FLASH_SECONDS, HitStopRules.seconds(HitKind.BLACK_FLASH, true, 5.0F, tuning(true, 5.0F)));
        assertEquals(HitStopRules.MAX_SECONDS, HitStopRules.seconds(HitKind.COMBO, true, 50.0F, tuning(true, 5.0F)));
        assertEquals(0.0F, HitStopRules.seconds(HitKind.COMBO, false, 1.0F, tuning(true, 0.1F)));
    }

    @Test
    void thePlaceInTheComboListSaysWhatKindOfHitItIs() {
        // Three ground hits, the sprint attack, the air attack.
        assertEquals(List.of(HitKind.COMBO, HitKind.COMBO, HitKind.LAST, HitKind.SPRINT, HitKind.AIR),
            List.of(HitStopRules.kindOf(0, 5), HitStopRules.kindOf(1, 5), HitStopRules.kindOf(2, 5),
                HitStopRules.kindOf(3, 5), HitStopRules.kindOf(4, 5)));
        // With the fourth ground hit the new clips bring, the fourth is the heavy one.
        assertEquals(HitKind.COMBO, HitStopRules.kindOf(2, 6));
        assertEquals(HitKind.LAST, HitStopRules.kindOf(3, 6));
        // In no list: a special move.
        assertEquals(HitKind.SPECIAL, HitStopRules.kindOf(-1, 5));
    }

    @Test
    void onlyTheLastStrikeOfAFlurryHasTheWeightOfTheWholeMove() {
        assertEquals(HitKind.SPECIAL, HitStopRules.ofStrike(HitKind.SPECIAL, 0, 1));
        assertEquals(HitKind.COMBO, HitStopRules.ofStrike(HitKind.SPECIAL, 0, 3));
        assertEquals(HitKind.COMBO, HitStopRules.ofStrike(HitKind.SPECIAL, 1, 3));
        assertEquals(HitKind.SPECIAL, HitStopRules.ofStrike(HitKind.SPECIAL, 2, 3));
        // Epic Fight answers "after the last one" once a clip's strikes are all over.
        assertEquals(HitKind.SPECIAL, HitStopRules.ofStrike(HitKind.SPECIAL, 3, 3));
    }

    @Test
    void theCatchUpIsShortButNeverAJerk() {
        assertEquals(0.05F, HitStopRules.catchUpSeconds(0.02F), 1.0E-6F);
        assertEquals(0.09F, HitStopRules.catchUpSeconds(0.15F), 1.0E-6F);
        assertEquals(0.15F, HitStopRules.catchUpSeconds(0.5F), 1.0E-6F);
        assertTrue(HitStopRules.catchUpSeconds(1.0F) <= 0.15F);
    }

    @Test
    void aSpecialIsHeldEquallyLongInEveryStyle() {
        HitStopRules.Tuning tuning = new HitStopRules.Tuning(true, 1.0F, Map.of(HitKind.LAST, 0.10F, HitKind.SPECIAL, 0.22F, HitKind.HEAVY, 0.32F), 0.04F);
        assertEquals(0.32F, HitStopRules.seconds(HitKind.HEAVY, false, 1.3F, tuning), 1.0E-6F);
        assertEquals(0.22F, HitStopRules.seconds(HitKind.SPECIAL, false, 0.8F, tuning), 1.0E-6F);
        assertEquals(0.08F, HitStopRules.seconds(HitKind.LAST, false, 0.8F, tuning), 1.0E-6F);
        HitStopRules.Tuning heaviest = new HitStopRules.Tuning(true, 1.0F, Map.of(HitKind.HEAVIEST, 0.40F), 0.04F);
        assertEquals(0.40F, HitStopRules.seconds(HitKind.HEAVIEST, false, 1.3F, heaviest), 1.0E-6F);
    }

    /** The setting for the strength makes every hold longer, the special's too, so it does not move the border between the two. */
    @Test
    void noOrdinaryHitIsHeldLongerThanASpecialAtAnyStrength() {
        for (float strength : new float[] {0.5F, 1.0F, 2.0F}) {
            HitStopRules.Tuning tuning = new HitStopRules.Tuning(true, strength, Map.of(HitKind.LAST, 0.10F, HitKind.SPECIAL, 0.12F), 0.0F);
            assertEquals(0.12F * strength, HitStopRules.seconds(HitKind.LAST, false, 1.5F, tuning), 1.0E-6F);
        }
    }

    @Test
    void theShudderDiesOutWithinTheHold() {
        float hold = 0.22F;
        assertEquals(0.035F, HitStopRules.shudder(0.0F, hold), 1.0E-6F);
        float before = 1.0F;
        // Once to and fro takes 0.08 seconds, so at these moments he is furthest out.
        for (float since : new float[] {0.0F, 0.08F, 0.16F}) {
            float out = HitStopRules.shudder(since, hold);
            assertTrue(out > 0.0F && out < before, "at " + since + " he is " + out + " blocks out");
            assertTrue(HitStopRules.shudder(since + 0.04F, hold) < 0.0F, "he does not come back after " + since);
            before = out;
        }
        assertEquals(0.0F, HitStopRules.shudder(hold, hold), 0.0F);
        assertEquals(0.0F, HitStopRules.shudder(-0.01F, hold), 0.0F);
        assertEquals(0.0F, HitStopRules.shudder(0.0F, 0.0F), 0.0F);
        // On the clock of a hold: ticks in place of seconds.
        assertEquals(HitStopRules.shudder(0.08F, hold), new HoldTimeline(100.0, hold).shudder(101.6), 1.0E-4F);
    }

    @Test
    void aHoldWaitsForThePictureOfTheClipAndNeverForever() {
        // The Air Kick: touched at 0.30, the leg points at the enemy at 0.35.
        assertEquals(HitStopRules.Wait.GOES_ON, HitStopRules.waits(true, 0.30F, 0.35F, 0.0F));
        assertEquals(HitStopRules.Wait.GOES_ON, HitStopRules.waits(true, 0.349F, 0.35F, 0.05F));
        assertEquals(HitStopRules.Wait.IS_OVER, HitStopRules.waits(true, 0.35F, 0.35F, 0.05F));
        // Touched after that picture: nothing to wait for.
        assertEquals(HitStopRules.Wait.IS_OVER, HitStopRules.waits(true, 0.41F, 0.35F, 0.0F));
        // Broken off on the way, by a hit he takes for example.
        assertEquals(HitStopRules.Wait.BROKEN_OFF, HitStopRules.waits(false, 0.41F, 0.35F, 0.05F));
        // A clip that stands still keeps nobody waiting.
        assertEquals(HitStopRules.Wait.IS_OVER, HitStopRules.waits(true, 0.31F, 0.35F, HitStopRules.WAITS_AT_MOST));
    }
}
