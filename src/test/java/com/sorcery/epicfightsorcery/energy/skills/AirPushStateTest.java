package com.sorcery.epicfightsorcery.energy.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The pushes off the air: how many he has, what takes them and what gives them back. */
class AirPushStateTest {

    private static final int MOST = 2;
    private static final int LONG = 40;

    private final AirPushState pushes = new AirPushState();

    private void ticks(int count, boolean onGround) {
        for (int tick = 0; tick < count; tick++) {
            this.pushes.tick(onGround, false);
        }
    }

    private void jumpsUp() {
        assertTrue(this.pushes.jumps());
        ticks(3, false);
    }

    @Test
    void aJumpGivesTwoAndTheGroundGivesThemBack() {
        ticks(LONG, true);
        assertEquals(0, this.pushes.left(MOST), "he stands");
        jumpsUp();
        assertEquals(2, this.pushes.left(MOST));
        assertTrue(this.pushes.takesOne(MOST));
        assertTrue(this.pushes.isWithTheRightLeg());
        assertFalse(this.pushes.takesOne(MOST), "the first leg is not down yet");
        ticks(AirPushState.BETWEEN_TWO, false);
        assertTrue(this.pushes.takesOne(MOST));
        assertFalse(this.pushes.isWithTheRightLeg());
        ticks(LONG, false);
        assertFalse(this.pushes.takesOne(MOST), "there is no third one");
        ticks(1, true);
        assertEquals(0, this.pushes.left(MOST));
        jumpsUp();
        assertEquals(2, this.pushes.left(MOST));
    }

    @Test
    void aFallOffAnEdgeGivesNone() {
        ticks(LONG, false);
        assertFalse(this.pushes.takesOne(MOST));
    }

    /** Out of a jump onto a ladder or into water, and then off it: that is a fall. */
    @Test
    void whateverCatchesHimEndsTheJump() {
        jumpsUp();
        this.pushes.tick(false, true);
        ticks(3, false);
        assertEquals(0, this.pushes.left(MOST));
    }

    /** The throw comes a moment after the blow and looks like a jump to the game. */
    @Test
    void aBlowTakesThemAndItsThrowGivesNone() {
        jumpsUp();
        this.pushes.areTaken();
        assertEquals(0, this.pushes.left(MOST));
        ticks(LONG, false);
        assertEquals(0, this.pushes.left(MOST), "in the air they do not come back");

        ticks(LONG, true);
        this.pushes.areTaken();
        ticks(2, true);
        jumpsUp();
        assertEquals(0, this.pushes.left(MOST), "thrown by the blow");
        ticks(LONG, true);
        jumpsUp();
        assertEquals(2, this.pushes.left(MOST));
    }

    /** The cursed jump tells it first, and the game a second time once the client has left the ground. */
    @Test
    void theSameJumpCountsOnce() {
        assertTrue(this.pushes.jumps());
        ticks(2, true);
        assertFalse(this.pushes.jumps());
        ticks(1, false);
        assertTrue(this.pushes.takesOne(MOST));
        assertEquals(1, this.pushes.left(MOST));
    }

    @Test
    void whoeverJumpsAgainWithoutATickOnTheGroundHasThemAll() {
        jumpsUp();
        assertTrue(this.pushes.takesOne(MOST));
        jumpsUp();
        assertEquals(2, this.pushes.left(MOST));
    }

    @Test
    void aJumpThatNeverLeavesTheGroundIsForgotten() {
        this.pushes.jumps();
        ticks(LONG, true);
        assertEquals(0, this.pushes.left(MOST));
    }
}
