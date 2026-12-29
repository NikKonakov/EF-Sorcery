package com.sorcery.epicfightsorcery.combat.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Who was thrown off the floor by a blow and who has left it by himself. Plain arithmetic, no Minecraft needed. */
class AirborneStateTest {

    private static final int NONE = -1;
    private static final double FLOOR = 64.0;

    private final AirborneState state = new AirborneState();
    private int now;
    private int struckAt = NONE;
    private int late;
    private boolean special;

    /** One tick on: is he on the floor, and how high? */
    private boolean tick(boolean onTheFloor, double height) {
        this.now++;
        // The game counts ten ticks in which he is red.
        int since = this.struckAt == NONE || this.now - this.struckAt >= 10 ? NONE : this.now - this.struckAt;
        this.state.see(onTheFloor, FLOOR + height, this.now, since, this.late, this.special);
        return this.state.isThrown();
    }

    private void stand(int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            assertFalse(tick(true, 0.0), "thrown, and on the floor");
        }
    }

    private void struck() {
        this.struckAt = this.now;
    }

    @Test
    void aBlowThatLiftsHimHasThrownHimUntilHeLands() {
        stand(3);
        struck();
        for (double height : new double[] {0.4, 0.7, 0.9, 1.0, 1.0, 0.9, 0.7, 0.5, 0.2}) {
            assertTrue(tick(false, height), "at " + height);
        }
        stand(1);
    }

    @Test
    void aJumpIsHisOwnAlsoWhenHeIsStruckInIt() {
        stand(3);
        assertFalse(tick(false, 0.42));
        struck();
        assertFalse(tick(false, 0.75));
        assertFalse(tick(false, 1.0));
    }

    @Test
    void theJumpAfterTheLandingIsHisOwn() {
        stand(1);
        struck();
        assertTrue(tick(false, 0.1));
        stand(1);
        assertFalse(tick(false, 0.42), "the blow that threw him counts for the jump after it too");
    }

    /** Struck at the end of a jump, and off again at once: the blow met him in the air and lifts nobody any more. */
    @Test
    void whoeverJumpsOnAfterABlowInTheAirHasJumped() {
        stand(1);
        assertFalse(tick(false, 0.42));
        struck();
        assertFalse(tick(false, 0.2));
        stand(1);
        assertFalse(tick(false, 0.42));
    }

    @Test
    void aNewBlowThrowsHimAnew() {
        stand(1);
        struck();
        assertTrue(tick(false, 0.4));
        stand(1);
        struck();
        assertTrue(tick(false, 0.4));
    }

    @Test
    void aJumpAWhileAfterABlowIsHisOwn() {
        stand(1);
        struck();
        stand(AirborneState.LIFTED_WITHIN);
        assertFalse(tick(false, 0.42));
    }

    /** Two ticks on the floor after the blow: the third is the last in which a rise is still the blow's. */
    @Test
    void theLastTickInWhichABlowLifts() {
        stand(1);
        struck();
        stand(AirborneState.LIFTED_WITHIN - 1);
        assertTrue(tick(false, 0.42));
    }

    /** The blow and the first look at him in the air may fall into one tick. */
    @Test
    void aBlowOfThisTickHasLiftedHim() {
        this.state.see(true, FLOOR, 5, NONE, 0, false);
        this.state.see(false, FLOOR, 6, 0, 0, false);
        assertTrue(this.state.isThrown(), "only just off the floor");
        this.state.see(false, FLOOR + 0.4, 6, 0, 0, false);
        assertTrue(this.state.isThrown());
    }

    /** The server hears of it later: the blow goes to his client first, and what he does comes back. */
    @Test
    void aSlowConnectionGetsMoreTime() {
        this.late = 4;
        stand(1);
        struck();
        stand(AirborneState.LIFTED_WITHIN + 2);
        assertTrue(tick(false, 0.4));
    }

    @Test
    void overAnEdgeHeWasPushedWhileHeIsRedAndWalksLater() {
        stand(1);
        struck();
        stand(6);
        assertTrue(tick(false, -0.08), "pushed over the edge");
        stand(1);
        stand(10);
        assertFalse(tick(false, -0.08), "he walked over the edge");
    }

    /** A push along the floor loses the floor for a tick and finds it again, and then he slides over the edge. */
    @Test
    void theEdgeAfterALostTickIsStillThePush() {
        stand(1);
        struck();
        assertTrue(tick(false, 0.0));
        stand(3);
        assertTrue(tick(false, -0.08));
    }

    /** The server reckons him off the floor and down again before his client has said a word; then the client's rise comes. */
    @Test
    void whatTheServerReckonsDoesNotUseUpTheBlow() {
        this.late = 4;
        stand(1);
        struck();
        assertTrue(tick(false, 0.0));
        assertTrue(tick(false, 0.0));
        stand(2);
        assertTrue(tick(false, 0.36));
        assertTrue(tick(false, 0.7));
    }

    @Test
    void withinTheServersOwnTickNothingIsSeen() {
        stand(1);
        struck();
        this.state.close(true);
        assertFalse(tick(false, 0.42), "it was seen");
        this.state.close(false);
        stand(1);
        assertTrue(tick(false, 0.42), "what was not seen has changed something");
    }

    @Test
    void aSpecialOfHisOwnLiftsHim() {
        stand(1);
        struck();
        this.special = true;
        assertFalse(tick(false, 0.5));
        this.special = false;
        assertFalse(tick(false, 1.5), "still in the air of his own special");
    }

    /** In one tick the server may ask three times: after a packet, after a click and at the end of the tick. */
    @Test
    void askingTwiceChangesNothing() {
        this.state.see(true, FLOOR, 5, 0, 0, false);
        this.state.see(true, FLOOR, 5, 0, 0, false);
        this.state.see(false, FLOOR + 0.4, 6, 1, 0, false);
        this.state.see(false, FLOOR + 0.4, 6, 1, 0, false);
        assertTrue(this.state.isThrown());
        assertEquals(3, AirborneState.LIFTED_WITHIN);
    }
}
