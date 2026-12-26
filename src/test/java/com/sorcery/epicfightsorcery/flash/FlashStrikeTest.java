package com.sorcery.epicfightsorcery.flash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
        assertEquals(5 * 3.4F, FlashStrike.extraDamage(3.4F, FlashMove.Type.STARTER, T), CLOSE);
        assertEquals(5 * 3.4F, FlashStrike.extraDamage(3.4F, FlashMove.Type.EXTENDER, T), CLOSE);
    }

    @Test
    void anEnderCarriesHalfAsMuchAgain() {
        assertEquals(7.5F * 3.4F, FlashStrike.extraDamage(3.4F, FlashMove.Type.ENDER, T), CLOSE);
    }

    @Test
    void aZombieDiesOfABlackFlashWithEveryDeliveringMoveOfEveryStyle() {
        for (FlashMove move : FlashMove.values()) {
            float punch = PUNCH.get(move.style());
            float damage = (float) move.blow().defaultDamage() * punch + FlashStrike.extraDamage(punch, move.type(), T);
            assertTrue(damage > 20.0F, move.name() + ": a zombie has 20 health, the blow does " + damage);
        }
    }

    @Test
    void finalBlowWithABlackFlashTakesAboutHalfOfAnIronGolem() {
        float punch = PUNCH.get(FightingStyle.STEP_IN);
        float damage = (float) SpecialHit.FINAL_BLOW.defaultDamage() * punch + FlashStrike.extraDamage(punch, FlashMove.Type.ENDER, T);
        assertTrue(damage > 40.0F && damage < 60.0F, "an iron golem has 100 health, the blow does " + damage);
    }

    @Test
    void theLightestBlackFlashIsWeakerThanAPlainFinalBlow() {
        // A known weak side of the fixed extra, the author's to decide: Return Blow with a Black Flash is worth 7.4 punches, a
        // plain Final Blow 9.4. What the Black Flash adds beyond damage is the hold, the mark, the Zone, and the combo that goes on.
        double returnBlow = SpecialHit.RETURN_STRAIGHT.defaultDamage() + T.extraHits();
        assertTrue(returnBlow < SpecialHit.FINAL_BLOW.defaultDamage(), "Return Blow with a Black Flash: " + returnBlow);
        double hammer = SpecialHit.HAMMER.defaultDamage() + T.extraHits() * T.enderDamageFactor();
        assertTrue(hammer < SpecialHit.FINAL_BLOW.defaultDamage(), "Hammer, the lightest ender, with a Black Flash: " + hammer);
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
    void anEndersEnemyFliesFourBlocksFartherAndNeverMoreThanEight() {
        assertEquals(4.5, FlashStrike.flightBlocks(0.5, false, false, T), CLOSE);
        assertEquals(6.4, FlashStrike.flightBlocks(2.4, false, false, T), 0.001);
        assertEquals(8.0, FlashStrike.flightBlocks(6.0, false, false, T), CLOSE);
    }

    @Test
    void theLongRushThrowsTenBlocks() {
        assertEquals(10.0, FlashStrike.flightBlocks(SpecialHit.CHASE_RUSH.defaultPush(), false, true, T), CLOSE);
    }

    @Test
    void anEnderThatDrivesHimIntoTheFloorThrowsHimWithABlackFlash() {
        assertEquals(0.0, SpecialHit.HAMMER.defaultPush(), CLOSE);
        assertEquals(4.0, FlashStrike.flightBlocks(FlashMove.HAMMER, false, true, T), CLOSE);
    }

    @Test
    void anExtenderSendsHimTwoBlocksOnly() {
        assertEquals(2.0, FlashStrike.flightBlocks(FlashMove.LIVER_BLOW, false, true, T), CLOSE);
        assertEquals(2.0, FlashStrike.flightBlocks(FlashMove.KICK_FROM_BEHIND, false, true, T), CLOSE);
    }

    @Test
    void afterAStarterTheEnemyStaysWhereHeIsWhateverTheBlowThrowsOtherwise() {
        assertEquals(0.0, FlashStrike.flightBlocks(FlashMove.DROPKICK, false, true, T), CLOSE, "a plain Dropkick throws 6");
        assertEquals(0.0, FlashStrike.flightBlocks(FlashMove.BRACE_ANSWER, false, true, T), CLOSE, "a plain answer throws 5");
        assertEquals(0.0, FlashStrike.flightBlocks(FlashMove.FLYING_KICK, false, true, T), CLOSE);
        assertEquals(0.0, FlashStrike.flightBlocks(FlashMove.COUNTER_BARRAGE, false, true, T), CLOSE);
    }

    @Test
    void whereHeCouldNotFollowAnExtendersEnemyStays() {
        assertEquals(0.0, FlashStrike.flightBlocks(FlashMove.LIVER_BLOW, false, false, T), CLOSE, "an edge or lava behind the enemy");
        assertEquals(0.0, FlashStrike.flightBlocks(FlashMove.RETURN_BLOW, true, true, T), CLOSE, "a golem");
        assertEquals(6.4, FlashStrike.flightBlocks(FlashMove.FINAL_BLOW, false, false, T), 0.001, "an ender throws him wherever he stands");
    }

    @Test
    void anEnderHasNoFollowUpAnExtenderOneOnAPressAndAStarterOneByItself() {
        assertEquals(FlashStrike.FollowUp.NONE, FlashStrike.followUp(FlashMove.Type.ENDER, true));
        assertEquals(FlashStrike.FollowUp.ON_A_PRESS, FlashStrike.followUp(FlashMove.Type.EXTENDER, true));
        assertEquals(FlashStrike.FollowUp.BY_ITSELF, FlashStrike.followUp(FlashMove.Type.STARTER, true));
    }

    @Test
    void nothingFollowsABlowThatKilled() {
        for (FlashMove.Type type : FlashMove.Type.values()) {
            assertEquals(FlashStrike.FollowUp.NONE, FlashStrike.followUp(type, false), type.name());
        }
    }

    @Test
    void onlyAnEnderThrowsFarAndFellsAndOnlyAStarterBreaksTheGround() {
        assertTrue(FlashStrike.throwsFar(FlashMove.Type.ENDER));
        assertTrue(FlashStrike.fells(FlashMove.Type.ENDER));
        assertFalse(FlashStrike.throwsFar(FlashMove.Type.STARTER));
        assertFalse(FlashStrike.fells(FlashMove.Type.STARTER), "a lying enemy cannot be hit");
        assertFalse(FlashStrike.fells(FlashMove.Type.EXTENDER));
        assertTrue(FlashStrike.breaksTheGround(FlashMove.Type.STARTER));
        assertFalse(FlashStrike.breaksTheGround(FlashMove.Type.EXTENDER));
        assertFalse(FlashStrike.breaksTheGround(FlashMove.Type.ENDER));
    }

    @Test
    void theAttackKeyTakesHimThereForAsLongAsAnExtendersEnemyStands() {
        assertEquals(40, FlashStrike.followUpTicks(T));
        assertTrue(FlashStrike.pressFollowsUp(FlashMove.Type.EXTENDER, true, 0, T));
        assertTrue(FlashStrike.pressFollowsUp(FlashMove.Type.EXTENDER, true, 39, T));
        assertFalse(FlashStrike.pressFollowsUp(FlashMove.Type.EXTENDER, true, 40, T), "the enemy is up again: an ordinary attack");
        assertFalse(FlashStrike.pressFollowsUp(FlashMove.Type.ENDER, true, 5, T));
        assertFalse(FlashStrike.pressFollowsUp(FlashMove.Type.STARTER, true, 5, T), "a starter needs no press");
        assertFalse(FlashStrike.pressFollowsUp(FlashMove.Type.EXTENDER, false, 5, T), "the blow killed");
    }

    @Test
    void aStartersNextBlowComesByItselfUnlessHeLeftItOrWasStoppedOrTheEnemyIsGone() {
        assertTrue(FlashStrike.comesByItself(FlashMove.Type.STARTER, true, false, false, true));
        assertFalse(FlashStrike.comesByItself(FlashMove.Type.STARTER, true, true, false, true), "he dodged in his recovery");
        assertFalse(FlashStrike.comesByItself(FlashMove.Type.STARTER, true, false, true, true), "a blow stopped him");
        assertFalse(FlashStrike.comesByItself(FlashMove.Type.STARTER, true, false, false, false), "the enemy is out of reach");
        assertFalse(FlashStrike.comesByItself(FlashMove.Type.STARTER, false, false, false, true), "the blow killed");
        assertFalse(FlashStrike.comesByItself(FlashMove.Type.EXTENDER, true, false, false, true), "an extender waits for the key");
    }

    @Test
    void aStartersEnemyStaggersUntilTheNextBlowHasLandedAndNeverShorterThanTwoSeconds() {
        assertEquals(40, FlashStrike.staggerTicks(10, 8, T), "a quick recovery: the two seconds of every Black Flash");
        assertEquals(54, FlashStrike.staggerTicks(35, 15, T), "the Powerhouse gets up after his Dropkick first");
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
