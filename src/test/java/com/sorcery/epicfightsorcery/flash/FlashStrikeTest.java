package com.sorcery.epicfightsorcery.flash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.special.SpecialHit;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The Black Flash itself, one rule per test, with the first values. */
class FlashStrikeTest {
    private static final float CLOSE = 0.0001F;
    private static final StrikeTuning T = StrikeTuning.START;
    /**
     * One ordinary hit of each style before armor, with the start values of the balanced profile: the numbers the bars of the
     * style window are made from ({@code book/StyleStrengths}). Written here because that class needs the running config.
     */
    private static final Map<FightingStyle, Float> PUNCH = Map.of(
        FightingStyle.DIVERGENT, 3.6F, FightingStyle.STEP_IN, 3.4F, FightingStyle.BRACED, 4.7F, FightingStyle.FOLDING, 3.2F);
    /** How long the heaviest special holds the picture in the middle set of holds, the one in use, and in the long one. */
    private static final float HEAVIEST_MIDDLE = 0.45F;
    private static final float HEAVIEST_LONG = 0.70F;

    @Test
    void theEnergyIsWorthFivePlainPunches() {
        assertEquals(5 * 3.4F, FlashStrike.extraDamage(3.4F, T), CLOSE);
    }

    @Test
    void aZombieDiesOfABlackFlashWithEveryDeliveringMoveOfEveryStyle() {
        for (FlashMove move : FlashMove.values()) {
            float punch = PUNCH.get(move.style());
            float damage = (float) move.blow().defaultDamage() * punch + FlashStrike.extraDamage(punch, T);
            assertTrue(damage > 20.0F, move.name() + ": a zombie has 20 health, the blow does " + damage);
        }
    }

    @Test
    void finalBlowWithABlackFlashTakesAboutHalfOfAnIronGolem() {
        float punch = PUNCH.get(FightingStyle.STEP_IN);
        float damage = (float) SpecialHit.FINAL_BLOW.defaultDamage() * punch + FlashStrike.extraDamage(punch, T);
        assertTrue(damage > 40.0F && damage < 60.0F, "an iron golem has 100 health, the blow does " + damage);
    }

    @Test
    void theLightestBlackFlashIsWeakerThanAPlainFinalBlow() {
        // A known weak side of the fixed extra, the author's to decide: Hammer with a Black Flash is worth 6.65 punches, a plain
        // Final Blow 9.4. What the Black Flash adds beyond damage is the hold, the flight, the mark and the Zone.
        double hammer = SpecialHit.HAMMER.defaultDamage() + T.extraHits();
        assertTrue(hammer < SpecialHit.FINAL_BLOW.defaultDamage(), "Hammer with a Black Flash: " + hammer);
    }

    @Test
    void theFirstFreezeIsNearlyTwiceFinalBlowsAndAFurtherOneStillClearlyLonger() {
        assertEquals(0.8F, FlashStrike.freezeSeconds(0, HEAVIEST_MIDDLE, T), CLOSE);
        assertEquals(0.585F, FlashStrike.freezeSeconds(1, HEAVIEST_MIDDLE, T), CLOSE);
    }

    @Test
    void withTheLongSetOfHoldsTheFreezeGrowsWithIt() {
        assertEquals(0.91F, FlashStrike.freezeSeconds(0, HEAVIEST_LONG, T), CLOSE);
        assertEquals(0.91F, FlashStrike.freezeSeconds(2, HEAVIEST_LONG, T), CLOSE);
    }

    @Test
    void theEnemyFliesFourBlocksFartherAndNeverMoreThanEight() {
        assertEquals(4.5, FlashStrike.flightBlocks(0.5, false, false, T), CLOSE);
        assertEquals(6.4, FlashStrike.flightBlocks(2.4, false, false, T), 0.001);
        assertEquals(8.0, FlashStrike.flightBlocks(6.0, false, false, T), CLOSE);
    }

    @Test
    void theLongRushThrowsTenBlocks() {
        assertEquals(10.0, FlashStrike.flightBlocks(SpecialHit.CHASE_RUSH.defaultPush(), false, true, T), CLOSE);
    }

    @Test
    void aBlowThatLeavesHimStandingThrowsHimWithABlackFlash() {
        assertTrue(SpecialHit.LIVER_BLOW.leavesHimStanding());
        assertTrue(FlashStrike.flightBlocks(SpecialHit.LIVER_BLOW.defaultPush(), false, false, T) >= 4.0);
    }

    @Test
    void aHeavyBodyOnlySlides() {
        assertEquals(1.5, FlashStrike.flightBlocks(6.0, true, false, T), CLOSE);
        assertEquals(1.5, FlashStrike.flightBlocks(4.0, true, true, T), CLOSE);
    }

    @Test
    void heLiesTwoSecondsThreeAtAWallAndLongerAfterTheLongRush() {
        assertEquals(40, FlashStrike.recoveryTicks(false, false, T));
        assertEquals(60, FlashStrike.recoveryTicks(true, false, T));
        assertEquals(60, FlashStrike.recoveryTicks(false, true, T));
        assertEquals(90, FlashStrike.recoveryTicks(true, true, T));
    }

    @Test
    void theMarkHangsTenSecondsAndHalfAsLongOnABoss() {
        assertEquals(200, FlashStrike.markTicks(false, T));
        assertEquals(100, FlashStrike.markTicks(true, T));
    }

    @Test
    void aMarkedEnemyIsAThirdSlowerAndHitsAThirdSofter() {
        assertEquals(0.67F, FlashStrike.markedSpeed(T), CLOSE);
        assertEquals(0.67F, FlashStrike.markedDamage(T), CLOSE);
    }
}
