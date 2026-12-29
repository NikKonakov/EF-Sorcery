package com.sorcery.epicfightsorcery.combat.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import org.junit.jupiter.api.Test;

class PauseMotionTest {

    /** One picture at 60 a second. */
    private static final float PICTURE = 1.0F / 60.0F;
    private static final float PAUSE = 0.5F;

    /** Everything he does at this moment, in the terms of {@link PauseMotion}: parts of a way, blocks and degrees. */
    private static float[] at(PauseMotion motion, float stood) {
        return new float[] {motion.hips(stood, 1.0F), motion.chest(stood, 1.0F), motion.freeArm(stood), motion.struckArm(stood),
            motion.step(stood), motion.foot(stood), motion.sink(stood), motion.lean(stood), motion.softKnees(stood)};
    }

    /** What one picture may change at most, in the same order. More would be seen as a jump. */
    private static final float[] NO_JUMP = {0.08F, 0.08F, 0.05F, 0.02F, 0.05F, 0.3F, 0.03F, 2.0F, 0.3F};

    @Test
    void theBlowRunsIntoThePauseWithoutAJump() {
        for (FightingStyle style : FightingStyle.values()) {
            for (float value : at(PauseMotion.of(style), 0.0F)) {
                assertEquals(0.0F, value, 1.0E-5F, style + " has moved before he stands");
            }
        }
    }

    @Test
    void nothingJumpsHoweverLongHeStands() {
        for (FightingStyle style : FightingStyle.values()) {
            PauseMotion motion = PauseMotion.of(style);
            float[] before = at(motion, 0.0F);
            for (float stood = PICTURE; stood < BlowPauseRules.LONGEST; stood += PICTURE) {
                float[] now = at(motion, stood);
                for (int part = 0; part < now.length; part++) {
                    assertTrue(Math.abs(now[part] - before[part]) <= NO_JUMP[part],
                        style + " part " + part + " at " + stood + ": " + before[part] + " -> " + now[part]);
                }
                before = now;
            }
        }
    }

    @Test
    void heRunsOnIntoTheBlowFirstAndThenGathersHimself() {
        for (FightingStyle style : FightingStyle.values()) {
            PauseMotion motion = PauseMotion.of(style);
            float furthest = 0.0F;
            float lowest = 0.0F;
            for (float stood = 0.0F; stood < PAUSE; stood += PICTURE) {
                furthest = Math.min(furthest, motion.hips(stood, 1.0F));
                lowest = Math.max(lowest, motion.sink(stood));
            }
            assertTrue(furthest < -0.03F && furthest > -0.2F, style + " goes on by " + furthest);
            assertTrue(lowest > 0.02F && lowest < 0.12F, style + " sinks by " + lowest);
            // A part of the way, or the struck pose could not be read any more. Braced gives hardly any ground.
            assertTrue(motion.chest(PAUSE + 0.1F, 1.0F) > (style == FightingStyle.BRACED ? 0.05F : 0.15F) && motion.chest(PAUSE + 0.1F, 1.0F) < 0.4F, style.toString());
            assertTrue(motion.struckArm(PAUSE) < 0.1F, style + " pulls the fist back");
        }
    }

    @Test
    void theKneesAreSoftBeforeHeComesUpAgain() {
        for (FightingStyle style : FightingStyle.values()) {
            PauseMotion motion = PauseMotion.of(style);
            float up = 0.0F;
            while (motion.sink(up + PICTURE) >= motion.sink(up)) {
                up += PICTURE;
            }
            // From here the hips rise. A leg that may still be straight then would snap.
            assertTrue(motion.softKnees(up + PICTURE) > 0.8F, style + " rises at " + up);
            assertEquals(1.0F, motion.softKnees(BlowPauseRules.LONGEST), 1.0E-5F);
        }
    }

    @Test
    void whatHeHasGatheredHeKeepsWhenTheArmComesBack() {
        for (FightingStyle style : FightingStyle.values()) {
            PauseMotion motion = PauseMotion.of(style);
            assertEquals(motion.hips(BlowPauseRules.LONGEST, 1.0F), motion.hips(BlowPauseRules.LONGEST, 0.0F), 1.0E-5F);
            assertTrue(motion.hips(0.0F, 0.0F) >= 0.0F && motion.hips(0.1F, 0.0F) >= 0.0F, "the run on into the blow dies away");
        }
    }

    @Test
    void bothFeetAreDownAgainAfterTheSmallStep() {
        for (FightingStyle style : FightingStyle.values()) {
            assertEquals(0.0F, PauseMotion.of(style).foot(0.6F), 1.0E-4F);
        }
    }

    /** After a leap his knees give once, a little, and then he only comes up: no second dip, and no halt before the pose is over. */
    @Test
    void outOfALandingHeComesUpOnce() {
        PauseMotion motion = PauseMotion.LANDS;
        float height = 0.0F;
        float lowest = 0.0F;
        boolean rises = false;
        for (float stood = PICTURE; stood < 0.7F; stood += PICTURE) {
            float now = motion.rises(stood) - motion.sink(stood);
            assertTrue(Math.abs(now - height) < 0.02F, "a jump at " + stood);
            assertTrue(!rises || now > height, "he does not come up at " + stood);
            rises |= now > height;
            lowest = Math.min(lowest, now);
            height = now;
        }
        assertTrue(rises && lowest < -0.01F && lowest > -0.05F, "his knees give by " + lowest);
        assertTrue(height > 0.05F, "he comes up by " + height);
        assertEquals(0.0F, motion.foot(0.6F), 1.0E-4F);
    }

    @Test
    void aClipSaysByItsNameWhoseItIs() {
        assertEquals(FightingStyle.STEP_IN, PauseMotion.styleOf("biped/combat/compact_b_auto_1"));
        assertEquals(FightingStyle.BRACED, PauseMotion.styleOf("biped/skill/planted_b_ground_blow_wave"));
        assertEquals(FightingStyle.FOLDING, PauseMotion.styleOf("biped/skill/chase_b_up"));
        assertEquals(FightingStyle.FOLDING, PauseMotion.styleOf("biped/skill/loose_b_counter"));
        assertEquals(FightingStyle.DIVERGENT, PauseMotion.styleOf("biped/combat/divergent_fist_b_series_1"));
        assertEquals(FightingStyle.DIVERGENT, PauseMotion.styleOf("a_new_name"));
    }

    /** The tests above allow no jump and no movement at the ends. This one asks for the movement: a man who stands like a picture is what the pause is not. */
    @Test
    void everyPartOfHimMovesInThePause() {
        for (FightingStyle style : FightingStyle.values()) {
            PauseMotion motion = PauseMotion.of(style);
            float foot = 0.0F;
            float lean = 0.0F;
            for (float stood = 0.0F; stood < BlowPauseRules.LONGEST; stood += PICTURE) {
                foot = Math.max(foot, motion.foot(stood));
                lean = Math.max(lean, motion.lean(stood));
            }
            assertTrue(foot > 0.9F && foot <= 1.0001F, style + " lifts a foot for the small step: " + foot);
            assertTrue(lean > 0.5F, style + " leans on into the blow by " + lean);
            assertTrue(motion.step(PAUSE + 0.1F) > 0.05F, style + " steps");
            assertTrue(motion.freeArm(PAUSE + 0.2F) > motion.struckArm(PAUSE + 0.2F), style + " takes the free arm back first");
            assertTrue(motion.struckArm(PAUSE + 0.2F) > 0.0F, style + " and the fist only a little");
        }
    }
}
