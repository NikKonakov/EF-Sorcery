package com.sorcery.epicfightsorcery.energy.skills;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** What goes on after the skill key has come up. Each test name is one rule. */
class StartedSkillStateTest {

    private static final int LATELY = 10;
    private static final String JAB = "jab";
    private static final String HOOK = "hook";

    private final StartedSkillState state = new StartedSkillState();
    private long now = 100;

    private void guard(boolean keyOn, boolean isUp) {
        this.state.tick(this.now++, keyOn, isUp, null, false, 0.0F);
    }

    private void blow(boolean keyOn, String clip, boolean blends, float seconds) {
        this.state.tick(this.now++, keyOn, false, clip, blends, seconds);
    }

    @Test
    void onePressFeedsTheGuardUntilItComesDown() {
        guard(false, true);
        assertFalse(this.state.feedsHisGuard());
        guard(true, true);
        for (int tick = 0; tick < 200; tick++) {
            guard(false, true);
        }
        assertTrue(this.state.feedsHisGuard());
        guard(false, false);
        guard(false, true);
        assertFalse(this.state.feedsHisGuard(), "the next guard asks anew");
    }

    @Test
    void aGuardThatGoesUpAgainWithinATickAsksAnewToo() {
        guard(true, true);
        this.state.guardGoesUp(false);
        guard(false, true);
        assertFalse(this.state.feedsHisGuard());
        this.state.guardGoesUp(true);
        guard(false, true);
        assertTrue(this.state.feedsHisGuard(), "the key came up in the tick in which the guard went up");
    }

    @Test
    void aBlowPiercesWithTheKeyAtAnyTimeInIt() {
        blow(true, JAB, true, 0.05F);
        blow(false, JAB, false, 0.0F);
        blow(false, JAB, false, 0.05F);
        assertTrue(this.state.pierces(JAB), "the key was on while he went over into it");
        assertFalse(this.state.pierces(HOOK));
        blow(false, HOOK, true, 0.05F);
        assertFalse(this.state.pierces(HOOK), "the next blow asks anew");
        blow(true, HOOK, false, 0.1F);
        blow(false, HOOK, false, 0.15F);
        assertTrue(this.state.pierces(HOOK));
    }

    @Test
    void theSameBlowOnceMoreIsAnother() {
        blow(true, JAB, false, 0.3F);
        blow(false, JAB, true, 0.05F);
        assertFalse(this.state.pierces(JAB));
        blow(true, JAB, false, 0.3F);
        blow(false, JAB, false, 0.0F);
        assertFalse(this.state.pierces(JAB), "begun again with no way over");
    }

    @Test
    void theKeyIsRememberedForAMomentAndThenAllIsForgotten() {
        assertTrue(this.state.isOver(this.now, LATELY));
        guard(true, false);
        long pressed = this.now - 1;
        assertTrue(this.state.wasTheKeyOn(pressed + LATELY, LATELY));
        assertFalse(this.state.isOver(pressed + LATELY, LATELY));
        assertFalse(this.state.wasTheKeyOn(pressed + LATELY + 1, LATELY));
        assertTrue(this.state.isOver(pressed + LATELY + 1, LATELY));
    }

    /** A blow that is held still on the screen has the same second for several ticks. */
    @Test
    void aBlowThatStandsStillIsTheSameBlow() {
        blow(true, JAB, false, 0.3F);
        blow(false, JAB, false, 0.3F);
        assertTrue(this.state.pierces(JAB));
    }

    @Test
    void aBlowBegunAgainOnTheWayOverIntoItIsAnother() {
        blow(true, JAB, true, 0.05F);
        blow(false, JAB, true, 0.02F);
        assertFalse(this.state.pierces(JAB));
    }
}
