package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** How the combat icon appears, rests and fades, without a game window. */
class CombatIconMotionTest {

    private static final float TINY = 0.0001F;
    private static final int FRAME = 10;
    /** The clock does not start at zero in the game either. */
    private static final long START = 1_000_000L;

    private final CombatIconMotion motion = new CombatIconMotion();
    private long now = START;

    CombatIconMotionTest() {
        this.motion.update(false, this.now);
    }

    private void play(boolean fighting, int millis) {
        for (int time = 0; time < millis; time += FRAME) {
            this.now += FRAME;
            this.motion.update(fighting, this.now);
        }
    }

    @Test
    void outOfAFightThereIsNothing() {
        this.play(false, 5000);
        assertFalse(this.motion.isShown());
    }

    @Test
    void itIsFullyThereSoonAfterTheFightStarts() {
        this.play(true, FRAME);
        assertTrue(this.motion.isShown(), "it appears with the first frame of the fight");
        this.play(true, CombatIconMotion.COMES_MILLIS);
        assertEquals(1.0F, this.motion.look().opacity(), TINY);
        assertEquals(1.0F, this.motion.look().spread(), TINY);
        assertTrue(this.motion.look().light() > 0.6F);
    }

    @Test
    void theSkullsAreOutBeforeTheEyesLightUp() {
        this.play(true, CombatIconMotion.COMES_MILLIS / 2);
        assertEquals(0.0F, this.motion.look().light(), 0.02F);
        assertTrue(this.motion.look().spread() > 0.4F);
    }

    @Test
    void itCalmsDownButStaysEasyToSee() {
        this.play(true, CombatIconMotion.SOLID_MILLIS);
        assertEquals(1.0F, this.motion.look().opacity(), TINY);
        this.play(true, CombatIconMotion.CALMS_MILLIS + FRAME);
        for (int second = 0; second < 60; second++) {
            this.play(true, 1000);
            assertEquals(CombatIconMotion.CALM_OPACITY, this.motion.look().opacity(), TINY);
            assertTrue(this.motion.look().light() >= CombatIconMotion.WEAKEST_LIGHT - TINY);
        }
    }

    @Test
    void afterTheFightTheEyesGoOutFirstAndThenItIsGone() {
        this.play(true, 1000);
        this.play(false, CombatIconMotion.GOES_MILLIS / 2);
        assertTrue(this.motion.isShown());
        assertEquals(0.0F, this.motion.look().light(), 0.02F);
        assertTrue(this.motion.look().opacity() > 0.5F);
        this.play(false, CombatIconMotion.GOES_MILLIS / 2 + FRAME);
        assertFalse(this.motion.isShown());
    }

    @Test
    void aNewFightWhileItFadesBringsItBackSolidAndWithoutAJump() {
        this.play(true, 10_000);
        this.play(false, CombatIconMotion.GOES_MILLIS / 2);
        float before = this.motion.look().opacity();
        this.play(true, FRAME);
        assertEquals(before, this.motion.look().opacity(), 0.1F);
        this.play(true, 2 * CombatIconMotion.COMES_MILLIS);
        assertEquals(1.0F, this.motion.look().opacity(), TINY);
    }

    @Test
    void nothingJumpsFromFrameToFrame() {
        CombatIconMotion.Look before = this.motion.look();
        boolean[] fights = {true, false, true, false};
        int[] lengths = {8000, 300, 6000, 2000};
        for (int part = 0; part < fights.length; part++) {
            for (int time = 0; time < lengths[part]; time += FRAME) {
                this.play(fights[part], FRAME);
                CombatIconMotion.Look look = this.motion.look();
                String when = "part " + part + ", " + time + " ms";
                assertEquals(before.opacity(), look.opacity(), 0.1F, when);
                assertEquals(before.spread(), look.spread(), 0.1F, when);
                assertEquals(before.light(), look.light(), 0.12F, when);
                before = look;
            }
        }
    }

    @Test
    void afterAPauseItIsWhereItWouldBeByNow() {
        this.play(true, 1000);
        // F1 for a minute, and the fight ended meanwhile: no late fading.
        this.now += 60_000;
        this.motion.update(false, this.now);
        assertFalse(this.motion.isShown());
        // A second question in the same frame changes nothing.
        this.play(true, 100);
        CombatIconMotion.Look look = this.motion.look();
        this.motion.update(true, this.now);
        assertEquals(look, this.motion.look());
    }
}
