package com.sorcery.epicfightsorcery.cemoves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The dash of a Sorcerer. The direction cases matter most: a dash that goes the wrong way out of
 * a block sends the player into the mob they wanted to get away from.
 */
class DashRulesTest {

    private static final float DELTA = 0.001F;

    @Test
    void aSorcererWithAnEmptyDodgeSlotGetsTheSkill() {
        assertTrue(DashRules.shouldGiveDodgeSkill(true, true));
    }

    @Test
    void aHumanAndAFilledSlotAreLeftAlone() {
        assertFalse(DashRules.shouldGiveDodgeSkill(false, true));
        assertFalse(DashRules.shouldGiveDodgeSkill(true, false));
        assertFalse(DashRules.shouldGiveDodgeSkill(false, false));
    }

    @Test
    void theDirectionIsWorkedOutHereOnlyInALockedGuardRecoil() {
        assertTrue(DashRules.needsOwnDirection(true, true, true));
        // A Human, a dodge outside a recoil, and a recoil whose lock is over: Epic Fight's own direction stands.
        assertFalse(DashRules.needsOwnDirection(false, true, true));
        assertFalse(DashRules.needsOwnDirection(true, false, true));
        assertFalse(DashRules.needsOwnDirection(true, true, false));
    }

    @Test
    void withNoKeyTheDashGoesBackward() {
        DashRules.Direction direction = DashRules.outOfGuard(false, false, false, false, 30.0F);
        assertTrue(direction.backward());
        assertEquals(30.0F, direction.yaw(), DELTA);
    }

    @Test
    void forwardAndBackKeepTheCameraDirection() {
        DashRules.Direction forward = DashRules.outOfGuard(true, false, false, false, 30.0F);
        assertFalse(forward.backward());
        assertEquals(30.0F, forward.yaw(), DELTA);

        DashRules.Direction back = DashRules.outOfGuard(false, true, false, false, 30.0F);
        assertTrue(back.backward());
        assertEquals(30.0F, back.yaw(), DELTA);
    }

    @Test
    void leftAndRightTurnTheForwardClipAQuarter() {
        // In Minecraft a smaller yaw is a turn to the left.
        DashRules.Direction left = DashRules.outOfGuard(false, false, true, false, 30.0F);
        assertFalse(left.backward());
        assertEquals(-60.0F, left.yaw(), DELTA);

        DashRules.Direction right = DashRules.outOfGuard(false, false, false, true, 30.0F);
        assertFalse(right.backward());
        assertEquals(120.0F, right.yaw(), DELTA);
    }

    @Test
    void diagonalsTurnAnEighth() {
        // Forward and left: the forward clip, 45 degrees to the left.
        assertEquals(-15.0F, DashRules.outOfGuard(true, false, true, false, 30.0F).yaw(), DELTA);
        // Back and left: the backward clip, turned so that it travels back and to the left.
        DashRules.Direction backLeft = DashRules.outOfGuard(false, true, true, false, 30.0F);
        assertTrue(backLeft.backward());
        assertEquals(75.0F, backLeft.yaw(), DELTA);
    }

    @Test
    void oppositeKeysCancelEachOther() {
        // Left and right together are "no key": backward, as with nothing held.
        assertTrue(DashRules.outOfGuard(false, false, true, true, 0.0F).backward());
        // Forward and back together, plus left: a plain dash to the left.
        DashRules.Direction left = DashRules.outOfGuard(true, true, true, false, 0.0F);
        assertFalse(left.backward());
        assertEquals(-90.0F, left.yaw(), DELTA);
    }

    @Test
    void theAngleStaysBetweenMinus180And180() {
        assertEquals(-170.0F, DashRules.outOfGuard(false, false, false, true, 100.0F).yaw(), DELTA);
        assertEquals(170.0F, DashRules.outOfGuard(false, false, true, false, -100.0F).yaw(), DELTA);
        assertEquals(-180.0F, DashRules.wrapDegrees(180.0F), DELTA);
        assertEquals(0.0F, DashRules.wrapDegrees(720.0F), DELTA);
    }

    @Test
    void theRecoilLockIsShorterThanTheGapBetweenTwoBlockedHits() {
        // A mob in touch lands a blocked hit every 10 ticks, half a second.
        assertTrue(DashRules.GUARD_RECOIL_LOCK_SECONDS < 0.5F);
    }
}
