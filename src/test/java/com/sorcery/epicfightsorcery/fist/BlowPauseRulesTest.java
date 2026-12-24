package com.sorcery.epicfightsorcery.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class BlowPauseRulesTest {

    private static final float TICK = 0.05F;
    private static final float EXACT = 0.0005F;

    private static BlowPauseRules rules(float stands, float next, float length, float chosen) {
        return new BlowPauseRules(stands, BlowPauseRules.freeAt(stands, next), length, BlowPauseRules.secondsOf(chosen, stands, next));
    }

    /** Plain's first punch: he stands at once. */
    private static BlowPauseRules punch(float chosen) {
        return rules(0.260F, 0.260F, 0.700F, chosen);
    }

    /** Folding's kick: the next hit may start at 0.367, he stands when the foot is down. */
    private static BlowPauseRules kick(float chosen) {
        return rules(0.540F, 0.367F, 0.883F, chosen);
    }

    /** Step-in's hit in the air: he stands at 0.44, and something else may follow from 0.60. */
    private static BlowPauseRules airHit(float chosen) {
        return rules(0.440F, 0.600F, 0.930F, chosen);
    }

    /** The clip times of every tick until the clip is over. */
    private static List<Float> play(BlowPauseRules rules, float speed) {
        List<Float> times = new ArrayList<>();
        float time = 0.0F;
        while (time < rules.length() && times.size() < 200) {
            time = rules.tick(time, time + TICK * speed, false);
            times.add(time);
        }
        return times;
    }

    private static long count(BlowPauseRules rules, float speed, Predicate<Float> question) {
        return play(rules, speed).stream().filter(question).count();
    }

    @Test
    void thePauseIsAsLongAsChosenWhateverTheHitAndTheSpeed() {
        for (float speed : new float[] {0.85F, 1.0F, 1.15F}) {
            for (float chosen : new float[] {0.5F, 1.0F, 1.5F}) {
                for (BlowPauseRules rules : List.of(punch(chosen), kick(chosen), airHit(chosen))) {
                    assertEquals(chosen / TICK, count(rules, speed, rules::isStanding), 1.0F, rules + " at speed " + speed);
                }
            }
        }
        // Never longer than the longest, or the clip would never be busy again.
        assertEquals(BlowPauseRules.LONGEST, BlowPauseRules.secondsOf(99.0F, 0.4F, 0.6F));
        assertTrue(BlowPauseRules.busyAgainFrom(0.4F) > 0.4F + BlowPauseRules.LONGEST / BlowPauseRules.SLOWER);
    }

    @Test
    void thePauseNeverDelaysWhatMayFollow() {
        for (float chosen : new float[] {0.0F, 0.5F}) {
            // The times in the clip without a pause: 0.26, 0.367 and 0.60 s.
            assertEquals(0.260F / TICK, count(punch(chosen), 1.0F, time -> time < punch(chosen).free()) + 1, 1.0F);
            assertEquals(0.367F / TICK, count(kick(chosen), 1.0F, time -> time < kick(chosen).free()) + 1, 1.0F);
            assertEquals(0.600F / TICK, count(airHit(chosen), 1.0F, time -> time < airHit(chosen).free()) + 1, 1.0F);
        }
    }

    @Test
    void thePoseDoesNotMoveAndTheClipGoesOnWhereItStopped() {
        BlowPauseRules rules = punch(0.5F);
        List<Float> times = play(rules, 1.0F);
        for (int tick = 1; tick < times.size(); tick++) {
            float before = times.get(tick - 1);
            if (rules.isStanding(before)) {
                assertTrue(before >= 0.260F && before < 0.2606F, "stands at " + before);
            }
            assertTrue(times.get(tick) > before && times.get(tick) - before < TICK + EXACT, before + " -> " + times.get(tick));
        }
        // 0.26 s to the pose, half a second in it and 0.44 s for the way back.
        assertEquals(1.20F / TICK, times.size(), 1.5F);
    }

    @Test
    void inTheAirTheClockWaitsForTheFloorButNotBeforeHeIsFree() {
        BlowPauseRules rules = airHit(0.5F);
        float time = rules.stands();
        for (int tick = 0; tick < 40; tick++) {
            time = rules.tick(time, time + TICK, true);
        }
        assertTrue(rules.isStandingFree(time) && time < rules.free() + EXACT / 4.0F, "after two seconds in the air he is at " + time);
        long left = 0;
        while (rules.isStanding(time)) {
            time = rules.tick(time, time + TICK, false);
            left++;
        }
        // 0.50 s less the 0.16 s before he was free.
        assertEquals(0.34F / TICK, left, 1.5F);
    }

    @Test
    void aMovementKeyWaitsFromTheMomentHeIsFreeToTheEndOfThePause() {
        BlowPauseRules rules = kick(0.5F);
        assertFalse(rules.holdsTheLegs(0.360F));
        assertTrue(rules.holdsTheLegs(0.400F));
        assertEquals(0.5F / TICK, count(rules, 1.0F, time -> time >= rules.stands() && rules.holdsTheLegs(time)), 1.0F);
        assertFalse(rules.holdsTheLegs(0.700F), "the arm comes back, he may walk");
        assertEquals(0, count(kick(0.0F), 1.0F, kick(0.0F)::holdsTheLegs));
    }

    @Test
    void aSpecialMayEndTheSeriesFromThePauseOn() {
        assertFalse(kick(0.5F).hasBegun(0.400F), "the foot is still in the air");
        assertTrue(kick(0.5F).hasBegun(0.540F));
        assertTrue(kick(0.5F).hasBegun(0.800F), "the pause is over, the arm comes back");
        assertFalse(airHit(0.5F).hasBegun(0.4401F), "he stands, but nothing may follow yet");
        assertTrue(airHit(0.5F).hasBegun(airHit(0.5F).free()));
        assertTrue(punch(0.0F).hasBegun(0.300F), "also when nobody wants a pause");
    }

    @Test
    void withoutAPauseTheClipRunsAsDrawn() {
        BlowPauseRules rules = punch(0.0F);
        assertEquals(14, play(rules, 1.0F).size(), 1);
        assertFalse(rules.isStanding(0.260F));
        assertEquals(0.0F, rules.footing(0.300F));
        assertEquals(0.0F, rules.lean(0.300F));
    }

    @Test
    void theFeetComeDownInThePoseAndAreFreeAfterIt() {
        BlowPauseRules rules = punch(0.5F);
        assertEquals(0.0F, rules.footing(0.200F));
        assertEquals(0.0F, rules.footing(0.260F), EXACT);
        assertTrue(rules.footing(0.26005F) > 0.2F && rules.footing(0.26005F) < 0.5F);
        assertEquals(1.0F, rules.footing(0.2602F), EXACT);
        assertEquals(1.0F, rules.footing(0.2604F), EXACT);
        assertTrue(rules.footing(0.3105F) > 0.4F && rules.footing(0.3105F) < 0.6F);
        assertEquals(0.0F, rules.footing(0.400F));
    }

    @Test
    void theChestFollowsThroughThenBreathesAndLetsGo() {
        BlowPauseRules rules = punch(1.0F);
        assertEquals(0.0F, rules.lean(0.260F), EXACT);
        // Most of the way in a tenth of a second, and then never still and never far.
        assertTrue(rules.lean(0.2601F) > 2.5F);
        for (float time = 0.2602F; time < 0.2610F; time += 0.0001F) {
            assertTrue(rules.lean(time) > 2.0F && rules.lean(time) < 6.0F, "leans " + rules.lean(time));
        }
        assertTrue(Math.abs(rules.lean(0.2604F) - rules.lean(0.2609F)) > 0.5F);
        assertEquals(0.0F, rules.lean(0.400F));
    }
}
