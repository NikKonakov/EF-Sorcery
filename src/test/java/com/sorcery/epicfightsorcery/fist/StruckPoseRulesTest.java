package com.sorcery.epicfightsorcery.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class StruckPoseRulesTest {

    private static final float TICK = 0.05F;
    private static final float EXACT = 0.0005F;

    private static StruckPoseRules series(float next, float stands, float length, float window, float speed) {
        return new StruckPoseRules(stands, StruckPoseRules.freeAt(stands, next), length,
            StruckPoseRules.secondsInASeries(window, stands, next, speed), speed);
    }

    /** Plain's first punch: he stands at once. */
    private static StruckPoseRules punch(float window, float speed) {
        return series(0.260F, 0.260F, 0.700F, window, speed);
    }

    /** Folding's kick: the next hit may start at 0.367, he stands when the foot is down. */
    private static StruckPoseRules kick(float window, float speed) {
        return series(0.367F, 0.540F, 0.883F, window, speed);
    }

    /** Step-in's hit in the air: he stands at 0.44, and something else may follow from 0.60. */
    private static StruckPoseRules airHit(float chosen) {
        return new StruckPoseRules(0.440F, StruckPoseRules.freeAt(0.440F, 0.600F), 0.930F,
            StruckPoseRules.secondsAfterABlow(chosen, 0.440F, 0.600F), 1.0F);
    }

    /** The clip times of every tick until the clip is over. */
    private static List<Float> play(StruckPoseRules rules) {
        List<Float> times = new ArrayList<>();
        float time = 0.0F;
        while (time < rules.length() && times.size() < 200) {
            time = rules.tick(time, time + TICK * rules.speed(), false);
            times.add(time);
        }
        return times;
    }

    private static long count(StruckPoseRules rules, Predicate<Float> question) {
        return play(rules).stream().filter(question).count();
    }

    @Test
    void heStandsUntilTheSeriesIsOverWhateverTheHitAndTheSpeed() {
        for (float speed : new float[] {0.85F, 1.0F, 1.15F}) {
            for (float window : new float[] {0.8F, 1.0F, 1.5F}) {
                for (StruckPoseRules rules : List.of(punch(window, speed), kick(window, speed))) {
                    // From the first tick in which the next hit may start to the last one in the pose.
                    long ticks = count(rules, time -> time >= rules.free() && (time < rules.stands() || rules.isStanding(time)));
                    // A clip is looked at once a tick, so the start and the end can each be off by one.
                    assertTrue(Math.abs(ticks - window / TICK) <= 1.5F, rules + " stands for " + ticks + " ticks");
                    assertTrue(ticks + 5 < StruckPoseRules.memoryTicks(window), rules + ": the pose outlasts the memory");
                }
            }
        }
    }

    @Test
    void anotherBlowStandsForTheChosenTimeAndFreesHimWhenItWouldHaveWithoutAPose() {
        assertEquals(0.7F / TICK, count(airHit(0.7F), airHit(0.7F)::isStanding), 1.0F);
        for (float chosen : new float[] {0.0F, 0.7F}) {
            StruckPoseRules rules = airHit(chosen);
            // 0.60 s without a pose.
            assertEquals(0.600F / TICK, count(rules, time -> time < rules.free()) + 1, 1.0F);
        }
        // Never longer than the longest, or the clip would never be busy again.
        assertEquals(StruckPoseRules.LONGEST, StruckPoseRules.secondsAfterABlow(99.0F, 0.4F, 0.6F));
        assertEquals(StruckPoseRules.LONGEST, StruckPoseRules.secondsInASeries(99.0F, 0.4F, 0.4F, 1.0F));
        assertTrue(StruckPoseRules.busyAgainFrom(0.4F) > 0.4F + StruckPoseRules.LONGEST / StruckPoseRules.SLOWER);
    }

    @Test
    void thePoseDoesNotMoveAndTheClipGoesOnWhereItStopped() {
        StruckPoseRules rules = punch(1.0F, 1.0F);
        List<Float> times = play(rules);
        for (int tick = 1; tick < times.size(); tick++) {
            float before = times.get(tick - 1);
            if (rules.isStanding(before)) {
                assertTrue(before >= 0.260F && before < 0.2611F, "stands at " + before);
            }
            assertTrue(times.get(tick) > before && times.get(tick) - before < TICK + EXACT, before + " -> " + times.get(tick));
        }
        // 0.26 s to the pose, a second in it and 0.44 s for the way back.
        assertEquals(1.70F / TICK, times.size(), 1.5F);
    }

    @Test
    void inTheAirTheClockWaitsForTheFloorButNotBeforeHeIsFree() {
        StruckPoseRules rules = airHit(0.7F);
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
        // 0.70 s less the 0.16 s before he was free.
        assertEquals(0.54F / TICK, left, 1.5F);
    }

    @Test
    void aMovementKeyWaitsOnTheWayToThePoseAndForItsFirstPart() {
        StruckPoseRules rules = kick(1.0F, 1.0F);
        assertFalse(rules.holdsTheLegs(0.360F, 0.5F));
        assertTrue(rules.holdsTheLegs(0.400F, 0.5F));
        assertEquals(0.5F / TICK, count(rules, time -> time >= rules.stands() && rules.holdsTheLegs(time, 0.5F)), 1.0F);
        assertFalse(rules.holdsTheLegs(0.700F, 3.0F), "the arm comes back, he may walk");
        assertEquals(0, count(rules, time -> rules.holdsTheLegs(time, 0.0F)));
        assertEquals(0, count(kick(0.0F, 1.0F), time -> kick(0.0F, 1.0F).holdsTheLegs(time, 0.5F)));
    }

    @Test
    void withoutAWindowTheClipRunsAsDrawn() {
        StruckPoseRules rules = punch(0.0F, 1.0F);
        assertEquals(14, play(rules).size(), 1);
        assertFalse(rules.isStanding(0.260F));
        assertEquals(0.0F, rules.footing(0.300F));
        assertEquals(0.0F, rules.lean(0.300F));
        assertEquals(0, StruckPoseRules.memoryTicks(0.0F));
        // A speed that makes no sense stops nobody.
        assertFalse(punch(1.0F, 0.0F).isStanding(0.260F));
    }

    @Test
    void aSpecialBeforeRhythmWaitsAsLongAsWithoutThePose() {
        for (float speed : new float[] {0.85F, 1.0F, 1.15F}) {
            for (StruckPoseRules[] pair : new StruckPoseRules[][] {
                    {punch(1.0F, speed), punch(0.0F, speed)}, {kick(1.0F, speed), kick(0.0F, speed)}}) {
                long with = count(pair[0], pair[0]::isArmStillComingBack);
                long without = count(pair[1], pair[1]::isArmStillComingBack);
                assertTrue(Math.abs(with - without) <= 1, pair[0] + ": " + with + " ticks, without the pose " + without);
            }
        }
    }

    @Test
    void theFeetComeDownInThePoseAndAreFreeAfterIt() {
        StruckPoseRules rules = punch(1.0F, 1.0F);
        assertEquals(0.0F, rules.footing(0.200F));
        assertEquals(0.0F, rules.footing(0.260F), EXACT);
        assertTrue(rules.footing(0.26005F) > 0.2F && rules.footing(0.26005F) < 0.5F);
        assertEquals(1.0F, rules.footing(0.2605F), EXACT);
        assertEquals(1.0F, rules.footing(0.2609F), EXACT);
        assertTrue(rules.footing(0.311F) > 0.4F && rules.footing(0.311F) < 0.6F);
        assertEquals(0.0F, rules.footing(0.400F));
    }

    @Test
    void theChestFollowsThroughThenBreathesAndLetsGo() {
        StruckPoseRules rules = punch(1.0F, 1.0F);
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
