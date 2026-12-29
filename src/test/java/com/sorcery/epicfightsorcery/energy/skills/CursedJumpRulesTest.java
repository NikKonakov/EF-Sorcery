package com.sorcery.epicfightsorcery.energy.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.core.data.JumpShown;
import com.sorcery.epicfightsorcery.energy.skills.JumpKeyState.Now;
import org.junit.jupiter.api.Test;

/** The numbers of the cursed jump, its state on the server and the jump key on the client. Each test name is one rule. */
class CursedJumpRulesTest {

    private static final double CLOSE = 0.001;

    private final CursedJumpState state = new CursedJumpState();
    private final JumpKeyState key = new JumpKeyState();

    @Test
    void theChargeGrowsWithTheTimeAndIsFullOnce() {
        assertEquals(0.0, CursedJumpRules.charge(0.3, 0.3, 0.8), CLOSE);
        assertEquals(0.5, CursedJumpRules.charge(0.7, 0.3, 0.8), CLOSE);
        assertEquals(1.0, CursedJumpRules.charge(1.1, 0.3, 0.8), CLOSE);
        assertEquals(1.0, CursedJumpRules.charge(3.0, 0.3, 0.8), CLOSE);
        assertEquals(1.0, CursedJumpRules.charge(0.3, 0.3, 0.0), CLOSE);
    }

    @Test
    void whileHeGoesDownIntoTheCrouchNothingIsCharged() {
        assertEquals(0.0, CursedJumpRules.charge(0.0, 0.3, 0.8), CLOSE);
        assertEquals(0.0, CursedJumpRules.charge(0.29, 0.3, 0.8), CLOSE);
        assertEquals(0.0, CursedJumpRules.charge(0.1, 0.3, 0.0), CLOSE);
    }

    @Test
    void letGoAtOnceHeGoesTheLowestAndFullyChargedTheHighest() {
        assertEquals(3.0, CursedJumpRules.height(0.0, 3.0, 6.0), CLOSE);
        assertEquals(4.5, CursedJumpRules.height(0.5, 3.0, 6.0), CLOSE);
        assertEquals(6.0, CursedJumpRules.height(1.0, 3.0, 6.0), CLOSE);
        assertEquals(8.0, CursedJumpRules.height(1.0, 8.0, 6.0), CLOSE, "the lowest one set above the highest");
    }

    @Test
    void ofAFallOnlyTheBlocksBelowHisPlaceCount() {
        assertEquals(0.0, CursedJumpRules.fallThatCounts(6.0, 6.0, 0.0), CLOSE);
        assertEquals(0.0, CursedJumpRules.fallThatCounts(4.0, 6.0, -2.0), CLOSE, "onto a ledge");
        assertEquals(5.0, CursedJumpRules.fallThatCounts(11.0, 6.0, 5.0), CLOSE, "off a ledge");
        assertEquals(3.0, CursedJumpRules.fallThatCounts(9.0, 6.0, 0.0), CLOSE, "thrown higher in the air");
        assertEquals(2.0, CursedJumpRules.fallThatCounts(4.0, 6.0, 2.0), CLOSE, "a low ceiling, and off a ledge");
        assertEquals(1.0, CursedJumpRules.fallThatCounts(1.0, 6.0, 30.0), CLOSE, "never more than he fell");
    }

    @Test
    void theJumpIsRememberedUntilItsFallIsOver() {
        assertFalse(this.state.hasItsFallToCome());
        assertEquals(9.0, this.state.fallThatCounts(9.0, 64.0), CLOSE);
        this.state.leaves(64.0, 6.0);
        this.state.ends();
        for (int tick = 0; tick < 200; tick++) {
            this.state.watchesTheFall(false, false, 0.0);
        }
        assertEquals(0.0, this.state.fallThatCounts(6.0, 64.0), CLOSE, "a blow in the air ended the clip and not the jump");
        for (int tick = 0; tick < 20; tick++) {
            this.state.watchesTheFall(true, false, 0.0);
        }
        assertTrue(this.state.hasItsFallToCome(), "an elbow drop settles its fall after the landing");
        for (int tick = 0; tick < 20; tick++) {
            this.state.watchesTheFall(true, false, 0.0);
        }
        assertFalse(this.state.hasItsFallToCome());
        this.state.leaves(64.0, 6.0);
        this.state.watchesTheFall(false, true, 0.0);
        assertFalse(this.state.hasItsFallToCome(), "water caught him");
    }

    @Test
    void thePriceGrowsWithTheCharge() {
        assertEquals(0.4, CursedJumpRules.priceTimes(0.0, 0.4), CLOSE);
        assertEquals(1.0, CursedJumpRules.priceTimes(1.0, 0.4), CLOSE);
    }

    @Test
    void whoeverHasLittleEnergyJumpsAsHighAsItPays() {
        assertTrue(CursedJumpRules.payable(0.39, 0.4) < 0.0);
        assertEquals(0.0, CursedJumpRules.payable(0.4, 0.4), CLOSE);
        assertEquals(1.0, CursedJumpRules.payable(7.0, 0.4), CLOSE);
        assertEquals(1.0, CursedJumpRules.payable(1.0, 1.0), CLOSE);
        double some = CursedJumpRules.payable(0.7, 0.4);
        assertEquals(0.7, CursedJumpRules.priceTimes(some, 0.4), CLOSE);
    }

    @Test
    void theFullerTheChargeTheLouderAndTheLowerThePushIsHeard() {
        assertEquals(1.0F, CursedJumpRules.pushVolume(1.0), 1.0e-6F, "the full charge has all of it");
        assertTrue(CursedJumpRules.pushVolume(0.0) > 0.0F && CursedJumpRules.pushVolume(0.0) < 0.5F, "the shortest jump has a little of it");
        for (double charge = 0.1; charge <= 1.0; charge += 0.1) {
            assertTrue(CursedJumpRules.pushVolume(charge) > CursedJumpRules.pushVolume(charge - 0.1), "louder with the charge");
            assertTrue(CursedJumpRules.pushPitch(charge) < CursedJumpRules.pushPitch(charge - 0.1), "lower with the charge");
        }
        assertTrue(CursedJumpRules.pushPitch(1.0) >= 0.5F && CursedJumpRules.pushPitch(0.0) <= 2.0F, "the game plays no sound slower than half or faster than twice");
        assertEquals(CursedJumpRules.pushVolume(1.0), CursedJumpRules.pushVolume(1.7), 1.0e-6F, "a charge is 0 to 1");
        assertEquals(CursedJumpRules.pushPitch(0.0), CursedJumpRules.pushPitch(-0.5), 1.0e-6F);
    }

    @Test
    void theSpeedTakesHimAsHighAsTheConfigSays() {
        assertEquals(0.42, CursedJumpRules.speedFor(1.2522), CLOSE, "the plain jump of the game");
        for (double height : new double[] {0.5, 3.0, 6.0, 40.0}) {
            assertEquals(height, CursedJumpRules.heightOf(CursedJumpRules.speedFor(height)), 0.01);
        }
    }

    @Test
    void heHasLandedOnlyAfterHeLeftTheGround() {
        this.state.letsGo(1.0);
        for (int tick = 0; tick < 8; tick++) {
            this.state.tick(true);
            assertFalse(this.state.hasLanded(true), "the jump has not begun yet");
        }
        assertFalse(this.state.hasLanded(false));
        assertTrue(this.state.hasLanded(true));
    }

    @Test
    void aJumpThatNeverLeavesTheGroundIsOverToo() {
        this.state.letsGo(0.0);
        for (int tick = 0; tick < 40; tick++) {
            this.state.tick(true);
        }
        assertTrue(this.state.hasLanded(true));
    }

    /** The game counts a fall from its last top, so a push would hide what he has fallen before it. */
    @Test
    void whatHeFellBeforeAPushStillCounts() {
        this.state.jumpsPlainly(100.0);
        double fallen = 0.0;
        for (int tick = 0; tick < 28; tick++) {
            this.state.watchesTheFall(false, false, ++fallen);
        }
        this.state.isLifted(1.2, fallen);
        this.state.watchesTheFall(false, false, 29.25);
        this.state.watchesTheFall(false, false, 0.0);
        this.state.watchesTheFall(false, false, 1.0);
        assertEquals(29.25 + 3.2 - 1.25 - 1.2, this.state.fallThatCounts(3.2, 70.0), 1.0e-6);
        // A second push, and then slow falling, which makes the game forget again: that one is not his push.
        this.state.isLifted(1.2, 1.0);
        this.state.watchesTheFall(false, false, 0.0);
        this.state.watchesTheFall(false, false, 5.0);
        this.state.watchesTheFall(false, false, 0.0);
        assertEquals(29.25 + 1.0 + 1.2 - 1.25 - 2.4, this.state.fallThatCounts(1.2, 80.0), 1.0e-6);
        this.state.pushes().tick(false, false);
        this.state.jumpsPlainly(50.0);
        assertEquals(1.2, this.state.fallThatCounts(1.2, 50.0), 1.0e-6, "with the next jump it is over");
    }

    /** The ticks of an earlier flight must not count for the one at an enemy. */
    @Test
    void theFlightAtAnEnemyIsCountedFromItsOwnBeginning() {
        this.state.letsGo(1.0);
        for (int tick = 0; tick < 30; tick++) {
            this.state.tick(false);
        }
        assertFalse(this.state.isNearlyThere(5), "he flies at nobody");
        this.state.letsGo(1.0);
        this.state.tick(true);
        assertFalse(this.state.isNearlyThere(5), "his feet are still on the ground");
        this.state.fliesAtHim(12);
        for (int tick = 0; tick < 6; tick++) {
            this.state.tick(false);
            assertFalse(this.state.isNearlyThere(5));
        }
        this.state.tick(false);
        assertTrue(this.state.isNearlyThere(5));
    }

    private Now hold(int ticks) {
        Now last = Now.AS_PRESSED;
        for (int tick = 0; tick < ticks; tick++) {
            last = this.key.tick(true, true, true, false);
        }
        return last;
    }

    @Test
    void withoutTheSkillKeyTheJumpIsTheGamesOwn() {
        for (int tick = 0; tick <= JumpKeyState.TAP; tick++) {
            assertEquals(Now.AS_PRESSED, this.key.tick(true, false, true, false));
        }
        assertEquals(Now.AS_PRESSED, this.key.tick(true, true, true, false), "the key was down long before the skill key");
        assertEquals(Now.AS_PRESSED, this.key.tick(true, true, true, false));
        assertEquals(Now.AS_PRESSED, this.key.tick(false, true, true, false));
    }

    /** Nobody presses two keys in the same twentieth of a second. */
    @Test
    void withTheJumpKeyALittleSoonerHeJumpsAndChargesOnTheGroundAgain() {
        assertEquals(Now.AS_PRESSED, this.key.tick(true, false, true, false));
        for (int tick = 0; tick < 12; tick++) {
            assertEquals(Now.AS_PRESSED, this.key.tick(true, true, false, false), "he is in the air");
        }
        assertEquals(Now.CHARGE, hold(JumpKeyState.TAP + 1));
    }

    @Test
    void oneTapMakesNoChargeOfTheNextJump() {
        hold(2);
        this.key.tick(false, true, true, false);
        assertEquals(Now.AS_PRESSED, this.key.tick(false, false, true, false));
        assertEquals(Now.AS_PRESSED, this.key.tick(true, false, true, false));
    }

    @Test
    void aTapIsThePlainJump() {
        assertEquals(Now.HOLD_BACK, hold(JumpKeyState.TAP));
        assertEquals(Now.JUMP, this.key.tick(false, true, true, false));
        assertEquals(Now.AS_PRESSED, this.key.tick(false, true, true, false));
    }

    @Test
    void heldItChargesAndLetGoItJumps() {
        assertEquals(Now.CHARGE, hold(JumpKeyState.TAP + 1));
        assertEquals(Now.HOLD_BACK, this.key.tick(true, true, false, false), "while he charges he is not free, and that ends nothing");
        assertEquals(Now.LET_GO, this.key.tick(false, true, true, false));
        assertEquals(Now.AS_PRESSED, this.key.tick(false, true, true, false));
    }

    @Test
    void theSkillKeyMayComeUpAndOnlyTheJumpKeyLetsHimGo() {
        hold(JumpKeyState.TAP + 5);
        for (int tick = 0; tick < 40; tick++) {
            assertEquals(Now.HOLD_BACK, this.key.tick(true, false, true, false));
        }
        assertEquals(Now.LET_GO, this.key.tick(false, false, true, false));
        assertEquals(Now.AS_PRESSED, this.key.tick(true, false, true, false));
    }

    @Test
    void theSkillKeyMayComeUpBeforeItIsClearThatHeCharges() {
        hold(1);
        for (int tick = 1; tick < JumpKeyState.TAP; tick++) {
            assertEquals(Now.HOLD_BACK, this.key.tick(true, false, true, false));
        }
        assertEquals(Now.CHARGE, this.key.tick(true, false, true, false));
    }

    @Test
    void whoeverCannotChargeAnyMoreJumpsAtOnce() {
        hold(2);
        assertEquals(Now.AS_PRESSED, this.key.tick(true, true, false, false));
    }

    /** In the air each new press is one push. The key that stays down after it is no second one, no charge on the ground and no other jump. */
    @Test
    void inTheAirANewPressIsAPush() {
        assertEquals(Now.AS_PRESSED, this.key.tick(false, true, false, true));
        assertEquals(Now.PUSH, this.key.tick(true, true, false, true));
        assertEquals(Now.HOLD_BACK, this.key.tick(true, true, false, true));
        assertEquals(Now.HOLD_BACK, this.key.tick(true, true, true, false), "he has landed with the key down");
        assertEquals(Now.HOLD_BACK, this.key.tick(false, true, true, false));
        assertEquals(Now.HOLD_BACK, this.key.tick(true, true, true, false), "a new press on the ground");
        assertEquals(Now.JUMP, this.key.tick(false, true, true, false));
    }

    @Test
    void aKeyThatIsDownAlreadyIsNoPushAndNoneComesWhenNoneIsHis() {
        assertEquals(Now.AS_PRESSED, this.key.tick(true, false, false, false));
        assertEquals(Now.AS_PRESSED, this.key.tick(true, true, false, true), "the skill key alone went down");
        assertEquals(Now.AS_PRESSED, this.key.tick(false, true, false, true));
        assertEquals(Now.AS_PRESSED, this.key.tick(true, true, false, false), "none is left");
    }

    @Test
    void rightAfterAChargedJumpTheNextPressIsAPush() {
        hold(JumpKeyState.TAP + 5);
        assertEquals(Now.LET_GO, this.key.tick(false, true, true, false));
        assertEquals(Now.PUSH, this.key.tick(true, true, false, true));
    }

    /** With the rule switched off the server lets him go as the skill key comes up. The jump key that is still down is the one of the charge. */
    @Test
    void theKeyOfTheChargeIsNoPush() {
        hold(JumpKeyState.TAP + 5);
        assertEquals(Now.HOLD_BACK, this.key.tick(true, false, false, true));
        assertEquals(Now.LET_GO, this.key.tick(false, true, false, true));
        assertEquals(Now.PUSH, this.key.tick(true, true, false, true));
    }

    @Test
    void afterACursedJumpTheJumpKeyAlonePushes() {
        hold(JumpKeyState.TAP + 5);
        this.key.tick(false, false, true, false);
        assertEquals(Now.PUSH, this.key.tick(true, false, false, true));
    }

    @Test
    void offAnEdgeRightAfterTheLandingIsAnotherFall() {
        this.state.leaves(64.0, 6.0);
        this.state.watchesTheFall(true, false, 0.0);
        this.state.watchesTheFall(true, false, 0.0);
        this.state.watchesTheFall(false, false, 0.0);
        assertTrue(this.state.hasItsFallToCome(), "his feet leave the ground a moment after the jump: that is this jump");
        this.state.watchesTheFall(true, false, 0.0);
        assertTrue(this.state.hasItsFallToCome(), "he has just landed");
        this.state.watchesTheFall(false, false, 0.0);
        assertFalse(this.state.hasItsFallToCome());
        assertEquals(5.0, this.state.fallThatCounts(5.0, 50.0), CLOSE, "all of it counts");
    }

    /** Slow falling makes the game forget what he fell. Only a push may bring that back, and only what he fell before it. */
    @Test
    void aPushOnTheWayUpHasNoFallToRemember() {
        this.state.leaves(64.0, 6.0);
        this.state.isLifted(1.2, 0.0);
        this.state.watchesTheFall(false, false, 0.0);
        this.state.watchesTheFall(false, false, 5.0);
        this.state.watchesTheFall(false, false, 0.0);
        assertEquals(10.0 - 6.0 - 1.2, this.state.fallThatCounts(10.0, 64.0), CLOSE);
    }

    /** His own game leaves the ground a little before the server sees it. */
    @Test
    void theTicksOnTheGroundAreNoPartOfTheFlightAtAnEnemy() {
        this.state.fliesAtHim(12);
        for (int tick = 0; tick < 3; tick++) {
            this.state.tick(true);
        }
        for (int tick = 0; tick < 6; tick++) {
            this.state.tick(false);
        }
        assertFalse(this.state.isNearlyThere(5));
        this.state.tick(false);
        assertTrue(this.state.isNearlyThere(5));
    }

    @Test
    void whoeverFliesAtAnEnemyHasNoPushOnTheWay() {
        this.state.jumpsPlainly(64.0);
        this.state.pushes().tick(false, false);
        assertEquals(2, this.state.pushes().left(2));
        this.state.fliesAtHim(12);
        assertEquals(0, this.state.pushes().left(2));
    }

    @Test
    void theEnemyHeAimsAtIsForgottenWithTheJump() {
        assertEquals(JumpShown.NOBODY, this.state.aimsAt());
        this.state.begins();
        this.state.aimsAt(7, 0.6F);
        assertEquals(7, this.state.aimsAt());
        assertEquals(0.6F, this.state.chargedBefore());
        this.state.ends();
        assertEquals(JumpShown.NOBODY, this.state.aimsAt());
        assertEquals(0.0F, this.state.chargedBefore());
        this.state.aimsAt(7, 0.6F);
        this.state.begins();
        assertEquals(JumpShown.NOBODY, this.state.aimsAt(), "the next jump looks for its own");
    }

    @Test
    void theSkillKeyMayComeAsLateAsATapAfterTheJumpKey() {
        for (int tick = 0; tick < JumpKeyState.TAP; tick++) {
            assertEquals(Now.AS_PRESSED, this.key.tick(true, false, true, false));
        }
        assertEquals(Now.HOLD_BACK, this.key.tick(true, true, true, false));
    }

    @Test
    void aNewPlayerObjectKnowsNothingOfTheKeyBefore() {
        hold(JumpKeyState.TAP + 5);
        this.key.reset();
        assertEquals(Now.AS_PRESSED, this.key.tick(false, false, true, false), "nobody lets go of a charge that is gone");
        assertEquals(Now.HOLD_BACK, this.key.tick(true, true, true, false));
    }
}
