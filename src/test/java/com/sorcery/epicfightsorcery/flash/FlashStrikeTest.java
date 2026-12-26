package com.sorcery.epicfightsorcery.flash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.special.SpecialHit;
import org.junit.jupiter.api.Test;

/** The Black Flash itself, one rule per test, with the first values. */
class FlashStrikeTest {
    private static final float CLOSE = 0.0001F;
    private static final StrikeTuning T = StrikeTuning.START;
    /** One plain punch of the Brawler before armor: 3.75 times his factor of 0.9. */
    private static final float BRAWLER_PUNCH = 3.375F;

    @Test
    void theEnergyIsWorthFivePlainPunches() {
        assertEquals(5 * BRAWLER_PUNCH, FlashStrike.extraDamage(BRAWLER_PUNCH, T), CLOSE);
    }

    @Test
    void aZombieDiesOfABlackFlashWithTheLightestDeliveringBlow() {
        float damage = (float) SpecialHit.LIVER_BLOW.defaultDamage() * BRAWLER_PUNCH + FlashStrike.extraDamage(BRAWLER_PUNCH, T);
        assertTrue(damage > 20.0F, "a zombie has 20 health, the blow does " + damage);
    }

    @Test
    void finalBlowWithABlackFlashTakesAboutHalfOfAnIronGolem() {
        float damage = (float) SpecialHit.FINAL_BLOW.defaultDamage() * BRAWLER_PUNCH + FlashStrike.extraDamage(BRAWLER_PUNCH, T);
        assertTrue(damage > 40.0F && damage < 60.0F, "an iron golem has 100 health, the blow does " + damage);
    }

    @Test
    void theFirstFreezeIsLongerThanFinalBlowsAndAFurtherOneShorter() {
        assertEquals(0.8F, FlashStrike.freezeSeconds(0, T), CLOSE);
        assertEquals(0.5F, FlashStrike.freezeSeconds(1, T), CLOSE);
        assertTrue(FlashStrike.freezeSeconds(0, T) > 0.45F * 1.5F, "Final Blow's own freeze is 0.45 s");
    }

    @Test
    void theEnemyFliesFourBlocksFartherAndNeverMoreThanTen() {
        assertEquals(4.5, FlashStrike.flightBlocks(0.5, false, T), CLOSE);
        assertEquals(6.4, FlashStrike.flightBlocks(2.4, false, T), 0.001);
        assertEquals(10.0, FlashStrike.flightBlocks(6.0, false, T), CLOSE);
    }

    @Test
    void aHeavyBodyOnlySlides() {
        assertEquals(1.5, FlashStrike.flightBlocks(6.0, true, T), CLOSE);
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
