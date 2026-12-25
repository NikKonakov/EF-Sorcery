package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** How the combat icon appears, rests, blinks and burns down, without a game window. */
class CombatIconMotionTest {

    private static final float TINY = 0.0001F;
    private static final int FRAME = 10;
    /** From the first frame of a fight until the skulls stand in their places, and until the eyes burn steadily. */
    private static final int OPENS_MILLIS = CombatIconMotion.FADES_IN_MILLIS + CombatIconMotion.OPENS_MILLIS;
    private static final int COMES_MILLIS = OPENS_MILLIS + CombatIconMotion.FLARES_MILLIS + FRAME;
    private static final int GOES_MILLIS = CombatIconMotion.BLINKING_MILLIS + CombatIconMotion.BURNS_MILLIS;
    /** The clock does not start at zero in the game either. */
    private static final long START = 1_000_000L;

    private final CombatIconMotion motion = new CombatIconMotion();
    private boolean gently;
    private long now = START;

    CombatIconMotionTest() {
        this.motion.update(false, false, this.now);
    }

    private void play(boolean fighting, int millis) {
        for (int time = 0; time < millis; time += FRAME) {
            this.now += FRAME;
            this.motion.update(fighting, this.gently, this.now);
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
        assertEquals(CombatIconMotion.FULL, this.motion.look());
    }

    @Test
    void aSlowFirstFrameDoesNotSkipTheStart() {
        this.now += 900;
        this.motion.update(true, false, this.now);
        assertTrue(this.motion.isShown());
        assertTrue(this.motion.look().opacity() < 0.5F);
        assertEquals(0.0F, this.motion.look().spread(), TINY);
    }

    @Test
    void theSkullsMoveOnlyWhileTheIconIsSolidAndTheEyesLightUpLast() {
        this.play(true, CombatIconMotion.FADES_IN_MILLIS / 2);
        assertEquals(0.0F, this.motion.look().spread(), TINY);
        for (int time = 0; time < COMES_MILLIS; time += FRAME) {
            this.play(true, FRAME);
            CombatIconMotion.Look look = this.motion.look();
            assertTrue(look.opacity() > 1.0F - TINY || look.spread() < TINY, "see-through and moving: " + look);
            assertTrue(look.spread() > 1.0F - TINY || look.light() + look.flare() < TINY, "the eyes light up on hidden skulls: " + look);
        }
    }

    @Test
    void theEyesFlareUpOnceWhenTheFightBeginsAndThenBurnSteadily() {
        this.play(true, OPENS_MILLIS);
        assertEquals(0.0F, this.motion.look().flare(), TINY);
        this.play(true, CombatIconMotion.FLARES_UP_MILLIS + FRAME);
        float before = this.motion.look().flare();
        assertTrue(before > 0.9F, "it shoots up: " + before);
        for (int time = 0; time < 60_000; time += FRAME) {
            this.play(true, FRAME);
            assertTrue(this.motion.look().flare() <= before, "it flares again at " + time + " ms");
            before = this.motion.look().flare();
            if (time > CombatIconMotion.FLARES_MILLIS) {
                assertEquals(0.0F, before, TINY);
                assertEquals(1.0F, this.motion.look().light(), TINY);
            }
        }
        // Not when it is over.
        while (this.motion.isShown()) {
            this.play(false, FRAME);
            assertEquals(0.0F, this.motion.look().flare(), TINY);
        }
    }

    @Test
    void theEyesBurnSteadilyForTheWholeFightWhileTheIconCalmsDown() {
        this.play(true, CombatIconMotion.SOLID_MILLIS);
        assertEquals(CombatIconMotion.FULL, this.motion.look());
        for (int time = 0; time < 60_000; time += FRAME) {
            this.play(true, FRAME);
            assertEquals(1.0F, this.motion.look().light(), TINY, time + " ms");
        }
        assertEquals(CombatIconMotion.CALM_OPACITY, this.motion.look().opacity(), TINY);
        assertEquals(0.0F, this.motion.look().burnt(), TINY);
    }

    @Test
    void afterTheFightTheEyesBlinkSlowerAndSlowerAndThenItBurnsDown() {
        this.play(true, 10_000);
        int closed = 0;
        int changedAt = 0;
        int lastPart = 0;
        boolean dark = false;
        for (int time = FRAME; time <= CombatIconMotion.BLINKING_MILLIS; time += FRAME) {
            this.play(false, FRAME);
            CombatIconMotion.Look look = this.motion.look();
            assertEquals(0.0F, look.burnt(), TINY, "it burns while it still blinks");
            if (dark ? look.light() > 1.0F - TINY : look.light() < TINY) {
                dark = !dark;
                if (dark) {
                    closed++;
                    assertTrue(time - changedAt > lastPart, "blink " + closed + " is not slower than the one before");
                    lastPart = time - changedAt;
                }
                changedAt = dark ? time : changedAt;
            }
        }
        assertTrue(closed >= 3, "blinks: " + closed);
        assertEquals(0.0F, this.motion.look().light(), TINY, "the eyes are out when it begins to burn");
        assertEquals(1.0F, this.motion.look().opacity(), TINY, "solid again: the ash is made of the whole icon");

        this.play(false, CombatIconMotion.BURNS_MILLIS / 2);
        assertEquals(0.5F, this.motion.look().burnt(), 0.02F);
        assertEquals(0.0F, this.motion.look().light(), TINY);
        this.play(false, CombatIconMotion.BURNS_MILLIS / 2 + FRAME);
        assertFalse(this.motion.isShown());
    }

    @Test
    void aNewFightWhileTheEyesBlinkLetsThemBurnAgainAtOnce() {
        this.play(true, 10_000);
        while (this.motion.look().light() > TINY) {
            this.play(false, FRAME);
        }
        this.play(true, CombatIconMotion.LIGHTS_MILLIS);
        assertEquals(1.0F, this.motion.look().light(), TINY);
        assertTrue(this.motion.look().flare() > 0.5F, "they catch fire again");
        this.play(true, CombatIconMotion.FLARES_MILLIS);
        assertEquals(CombatIconMotion.FULL, this.motion.look());
        // And the next end begins its blinking from the start.
        this.play(false, CombatIconMotion.BLINKING_MILLIS);
        assertEquals(0.0F, this.motion.look().burnt(), TINY);
    }

    @Test
    void aNewFightWhileItBurnsGathersTheAshAndThenLightsTheEyes() {
        this.play(true, 10_000);
        this.play(false, CombatIconMotion.BLINKING_MILLIS + CombatIconMotion.BURNS_MILLIS * 3 / 4);
        float before = this.motion.look().burnt();
        while (this.motion.look().burnt() > 0.0F) {
            this.play(true, FRAME);
            assertTrue(this.motion.look().burnt() < before);
            assertTrue(this.motion.look().burnt() <= TINY || this.motion.look().light() < TINY, "eyes in the ash");
            before = this.motion.look().burnt();
        }
        this.play(true, CombatIconMotion.FLARES_UP_MILLIS);
        assertTrue(this.motion.look().flare() > 0.7F, "the eyes catch fire once the ash has gathered");
        this.play(true, CombatIconMotion.FLARES_MILLIS);
        assertEquals(CombatIconMotion.FULL, this.motion.look());
    }

    @Test
    void aFightThatEndsBeforeTheAshHasGatheredLeavesNoneOfItHangingInTheAir() {
        this.play(true, 10_000);
        this.play(false, CombatIconMotion.BLINKING_MILLIS + CombatIconMotion.BURNS_MILLIS / 2);
        this.play(true, 50);
        float before = this.motion.look().burnt();
        assertTrue(before > 0.2F);
        while (before > 0.0F) {
            this.play(false, FRAME);
            assertTrue(this.motion.look().burnt() < before, "it stands still at " + before);
            before = this.motion.look().burnt();
        }
        this.play(false, GOES_MILLIS);
        assertFalse(this.motion.isShown());
    }

    @Test
    void afterALongFrameOnlyTheTimeAfterTheBlinkingBurns() {
        this.play(true, 10_000);
        this.play(false, CombatIconMotion.BLINKING_MILLIS - 200);
        this.now += 1000;
        this.motion.update(false, false, this.now);
        assertEquals(800.0F / CombatIconMotion.BURNS_MILLIS, this.motion.look().burnt(), 0.02F);
    }

    @Test
    void aFightThatEndsAtOnceStillEndsWithAWholeIcon() {
        this.play(true, FRAME);
        this.play(false, CombatIconMotion.BLINKING_MILLIS);
        assertEquals(1.0F, this.motion.look().opacity(), TINY);
        assertEquals(1.0F, this.motion.look().spread(), TINY);
        this.play(false, CombatIconMotion.BURNS_MILLIS + FRAME);
        assertFalse(this.motion.isShown());
    }

    @Test
    void whoAskedForFewerFlashesSeesTheEyesGoOutOnceAndSlowly() {
        this.gently = true;
        this.play(true, 1000);
        float before = this.motion.look().light();
        assertEquals(1.0F, before, TINY);
        for (int time = 0; time < CombatIconMotion.BLINKING_MILLIS; time += FRAME) {
            this.play(false, FRAME);
            assertTrue(this.motion.look().light() <= before, "it blinks");
            before = this.motion.look().light();
            if (time == CombatIconMotion.BLINKING_MILLIS / 2 / FRAME * FRAME) {
                assertEquals(0.5F, before, 0.05F, "slowly");
            }
        }
        assertEquals(0.0F, before, TINY);
        this.play(false, CombatIconMotion.BURNS_MILLIS + FRAME);
        assertFalse(this.motion.isShown());
    }

    @Test
    void nothingJumpsFromFrameToFrame() {
        CombatIconMotion.Look before = this.motion.look();
        boolean[] fights = {true, false, true, false, true, false};
        int[] lengths = {8000, 300, 6000, CombatIconMotion.BLINKING_MILLIS + 900, 3000, GOES_MILLIS - FRAME};
        for (int part = 0; part < fights.length; part++) {
            for (int time = 0; time < lengths[part]; time += FRAME) {
                this.play(fights[part], FRAME);
                CombatIconMotion.Look look = this.motion.look();
                String when = "part " + part + ", " + time + " ms";
                assertEquals(before.opacity(), look.opacity(), 0.15F, when);
                assertEquals(before.spread(), look.spread(), 0.1F, when);
                assertEquals(before.light(), look.light(), 0.2F, when);
                assertEquals(before.flare(), look.flare(), 0.21F, when);
                assertEquals(before.burnt(), look.burnt(), 0.04F, when);
                before = look;
            }
        }
        assertTrue(before.burnt() > 0.98F, "the last frame before it is gone is nearly empty");
    }

    @Test
    void itLastsAsLongAtEveryFrameRate() {
        for (int frame : new int[] {4, 7, 16, 33, 100}) {
            CombatIconMotion other = new CombatIconMotion();
            long time = START;
            other.update(false, false, time);
            for (int millis = 0; millis < 5000; millis += frame) {
                time += frame;
                other.update(true, false, time);
            }
            int gone = 0;
            while (other.isShown()) {
                time += frame;
                gone += frame;
                other.update(false, false, time);
            }
            assertEquals(GOES_MILLIS, gone, 2.0F * frame, "frames of " + frame + " ms");
        }
    }

    @Test
    void aSecondQuestionInTheSameFrameChangesNothing() {
        this.play(true, 100);
        CombatIconMotion.Look look = this.motion.look();
        this.motion.update(true, false, this.now);
        assertEquals(look, this.motion.look());
    }

    @Test
    void afterAPauseNothingBurnsLateAndAFightFoundThenBeginsWithASolidIcon() {
        this.play(true, 1000);
        // F1 for a minute, and the fight ended meanwhile.
        this.now += 60_000;
        this.motion.update(false, false, this.now);
        assertFalse(this.motion.isShown());
        // The same after a few seconds only, which is less than the whole end takes: no half burnt icon.
        this.play(true, 1000);
        this.now += 3000;
        this.motion.update(false, false, this.now);
        assertFalse(this.motion.isShown());
        // F1 again, and a new fight began meanwhile.
        this.now += 60_000;
        this.motion.update(true, false, this.now);
        this.play(true, COMES_MILLIS);
        assertEquals(CombatIconMotion.FULL, this.motion.look());
        // The same when the first thing it ever hears is a fight.
        CombatIconMotion fresh = new CombatIconMotion();
        fresh.update(true, false, START);
        assertFalse(fresh.isShown());
    }

    @Test
    void theArrangingScreenGetsTheWholeIconAndAnEndingOneNeverFlashes() {
        assertEquals(CombatIconMotion.FULL, this.motion.lookAt(false, false, this.now));
        this.play(true, 1000);
        while (this.motion.look().burnt() < 1.0F - 1.5F * FRAME / CombatIconMotion.BURNS_MILLIS) {
            this.play(false, FRAME);
        }
        assertTrue(this.motion.isShown());
        // The clock moves on between "is it shown?" and drawing it, and that was the last moment.
        assertEquals(0.0F, this.motion.lookAt(false, false, this.now + 2 * FRAME).opacity(), TINY);
        assertEquals(CombatIconMotion.FULL, this.motion.lookAt(false, false, this.now + 3 * FRAME));
    }
}
