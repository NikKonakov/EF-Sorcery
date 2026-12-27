package com.sorcery.epicfightsorcery.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.energy.JumpKeyState.Now;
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
            this.state.watchesTheFall(false, false);
        }
        assertEquals(0.0, this.state.fallThatCounts(6.0, 64.0), CLOSE, "a blow in the air ended the clip and not the jump");
        for (int tick = 0; tick < 20; tick++) {
            this.state.watchesTheFall(true, false);
        }
        assertTrue(this.state.hasItsFallToCome(), "an elbow drop settles its fall after the landing");
        for (int tick = 0; tick < 20; tick++) {
            this.state.watchesTheFall(true, false);
        }
        assertFalse(this.state.hasItsFallToCome());
        this.state.leaves(64.0, 6.0);
        this.state.watchesTheFall(false, true);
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
            this.state.tick();
            assertFalse(this.state.hasLanded(true), "the jump has not begun yet");
        }
        assertFalse(this.state.hasLanded(false));
        assertTrue(this.state.hasLanded(true));
    }

    @Test
    void aJumpThatNeverLeavesTheGroundIsOverToo() {
        this.state.letsGo(0.0);
        for (int tick = 0; tick < 40; tick++) {
            this.state.tick();
        }
        assertTrue(this.state.hasLanded(true));
    }

    private Now hold(int ticks) {
        Now last = Now.AS_PRESSED;
        for (int tick = 0; tick < ticks; tick++) {
            last = this.key.tick(true, true, true);
        }
        return last;
    }

    @Test
    void withoutTheSkillKeyTheJumpIsTheGamesOwn() {
        for (int tick = 0; tick <= JumpKeyState.TAP; tick++) {
            assertEquals(Now.AS_PRESSED, this.key.tick(true, false, true));
        }
        assertEquals(Now.AS_PRESSED, this.key.tick(true, true, true), "the key was down long before the skill key");
        assertEquals(Now.AS_PRESSED, this.key.tick(true, true, true));
        assertEquals(Now.AS_PRESSED, this.key.tick(false, true, true));
    }

    /** Nobody presses two keys in the same twentieth of a second. */
    @Test
    void withTheJumpKeyALittleSoonerHeJumpsAndChargesOnTheGroundAgain() {
        assertEquals(Now.AS_PRESSED, this.key.tick(true, false, true));
        for (int tick = 0; tick < 12; tick++) {
            assertEquals(Now.AS_PRESSED, this.key.tick(true, true, false), "he is in the air");
        }
        assertEquals(Now.CHARGE, hold(JumpKeyState.TAP + 1));
    }

    @Test
    void oneTapMakesNoChargeOfTheNextJump() {
        hold(2);
        this.key.tick(false, true, true);
        assertEquals(Now.AS_PRESSED, this.key.tick(false, false, true));
        assertEquals(Now.AS_PRESSED, this.key.tick(true, false, true));
    }

    @Test
    void aTapIsThePlainJump() {
        assertEquals(Now.HOLD_BACK, hold(JumpKeyState.TAP));
        assertEquals(Now.JUMP, this.key.tick(false, true, true));
        assertEquals(Now.AS_PRESSED, this.key.tick(false, true, true));
    }

    @Test
    void heldItChargesAndLetGoItJumps() {
        assertEquals(Now.CHARGE, hold(JumpKeyState.TAP + 1));
        assertEquals(Now.HOLD_BACK, this.key.tick(true, true, false), "while he charges he is not free, and that ends nothing");
        assertEquals(Now.LET_GO, this.key.tick(false, true, true));
        assertEquals(Now.AS_PRESSED, this.key.tick(false, true, true));
    }

    @Test
    void theSkillKeyMayComeUpFirstAndNoSecondJumpFollows() {
        hold(JumpKeyState.TAP + 5);
        assertEquals(Now.LET_GO, this.key.tick(true, false, true));
        assertEquals(Now.HOLD_BACK, this.key.tick(true, false, true));
        assertEquals(Now.HOLD_BACK, this.key.tick(false, false, true));
        assertEquals(Now.AS_PRESSED, this.key.tick(true, false, true));
    }

    @Test
    void whoeverCannotChargeAnyMoreJumpsAtOnce() {
        hold(2);
        assertEquals(Now.AS_PRESSED, this.key.tick(true, true, false));
    }
}
