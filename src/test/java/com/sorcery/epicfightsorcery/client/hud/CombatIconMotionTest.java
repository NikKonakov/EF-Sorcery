package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** How the combat icon appears, rests and fades, without a game window. */
class CombatIconMotionTest {

    private static final float TINY = 0.0001F;
    private static final int FRAME = 10;
    private static final int COMES_MILLIS = CombatIconMotion.FADES_IN_MILLIS + CombatIconMotion.OPENS_MILLIS;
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
        this.play(true, COMES_MILLIS);
        assertEquals(1.0F, this.motion.look().opacity(), TINY);
        assertEquals(1.0F, this.motion.look().spread(), TINY);
        assertTrue(this.motion.look().light() > 0.6F);
    }

    @Test
    void theSkullsMoveOnlyWhileTheIconIsSolid() {
        this.play(true, CombatIconMotion.FADES_IN_MILLIS / 2);
        assertEquals(0.0F, this.motion.look().spread(), TINY);
        for (int time = 0; time < COMES_MILLIS; time += FRAME) {
            this.play(true, FRAME);
            CombatIconMotion.Look look = this.motion.look();
            assertTrue(look.opacity() > 1.0F - TINY || look.spread() < TINY, "see-through and moving: " + look);
            assertTrue(look.spread() > 0.4F || look.light() < TINY, "the eyes light up on hidden skulls: " + look);
        }
        // Afterwards it fades as it stands.
        for (int time = 0; time < CombatIconMotion.FADES_OUT_MILLIS - FRAME; time += FRAME) {
            this.play(false, FRAME);
            assertEquals(1.0F, this.motion.look().spread(), TINY);
        }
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
        this.play(false, CombatIconMotion.FADES_OUT_MILLIS / 2);
        assertTrue(this.motion.isShown());
        assertEquals(0.0F, this.motion.look().light(), 0.02F);
        assertTrue(this.motion.look().opacity() > 0.4F);
        this.play(false, CombatIconMotion.FADES_OUT_MILLIS / 2 + FRAME);
        assertFalse(this.motion.isShown());
    }

    @Test
    void aNewFightWhileItFadesBringsItBackSolidAndWithoutAJump() {
        this.play(true, 10_000);
        this.play(false, CombatIconMotion.FADES_OUT_MILLIS / 2);
        float before = this.motion.look().opacity();
        this.play(true, FRAME);
        assertEquals(before, this.motion.look().opacity(), 0.15F);
        this.play(true, 2 * COMES_MILLIS);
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
                assertEquals(before.opacity(), look.opacity(), 0.15F, when);
                // Once the icon is gone the skulls go back behind the middle one, unseen.
                if (this.motion.isShown()) {
                    assertEquals(before.spread(), look.spread(), 0.1F, when);
                }
                assertEquals(before.light(), look.light(), 0.15F, when);
                before = look;
            }
        }
    }

    @Test
    void aSecondQuestionInTheSameFrameChangesNothing() {
        this.play(true, 100);
        CombatIconMotion.Look look = this.motion.look();
        this.motion.update(true, this.now);
        assertEquals(look, this.motion.look());
    }

    @Test
    void afterAPauseNothingFadesLateAndAFightFoundThenBeginsWithASolidIcon() {
        this.play(true, 1000);
        // F1 for a minute, and the fight ended meanwhile.
        this.now += 60_000;
        this.motion.update(false, this.now);
        assertFalse(this.motion.isShown());
        // F1 again, and a new fight began meanwhile.
        this.now += 60_000;
        this.motion.update(true, this.now);
        this.play(true, COMES_MILLIS);
        assertEquals(1.0F, this.motion.look().opacity(), TINY);
        // The same when the first thing it ever hears is a fight.
        CombatIconMotion fresh = new CombatIconMotion();
        fresh.update(true, START);
        assertFalse(fresh.isShown());
    }

    @Test
    void theArrangingScreenGetsTheWholeIconAndAnEndingOneNeverFlashes() {
        assertEquals(CombatIconMotion.FULL, this.motion.lookAt(false, this.now));
        this.play(true, 1000);
        this.play(false, CombatIconMotion.FADES_OUT_MILLIS - FRAME);
        assertTrue(this.motion.isShown());
        // The clock moves on between "is it shown?" and drawing it, and that was the last moment.
        assertEquals(0.0F, this.motion.lookAt(false, this.now + FRAME).opacity(), TINY);
        assertEquals(CombatIconMotion.FULL, this.motion.lookAt(false, this.now + 2 * FRAME));
    }
}
