package com.sorcery.epicfightsorcery.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SeriesPoseRulesTest {

    private static final float TICK = 0.05F;
    private static final float EXACT = 0.0005F;

    /** Plain's first punch: he stands at once. */
    private static SeriesPoseRules punch(float window, float speed) {
        return new SeriesPoseRules(0.260F, 0.260F, 0.700F, window, speed);
    }

    /** Folding's kick: the next hit may start at 0.367, he stands when the foot is down. */
    private static SeriesPoseRules kick(float window, float speed) {
        return new SeriesPoseRules(0.367F, 0.540F, 0.883F, window, speed);
    }

    /** The clip times of every tick until the clip is over. */
    private static List<Float> play(SeriesPoseRules rules) {
        List<Float> times = new ArrayList<>();
        float time = 0.0F;
        while (time < rules.length() && times.size() < 200) {
            time = rules.tick(time, time + TICK * rules.speed());
            times.add(time);
        }
        return times;
    }

    private static long ticksFromNextToTheEndOfThePose(SeriesPoseRules rules) {
        List<Float> times = play(rules);
        int first = 0;
        while (times.get(first) < rules.next()) {
            first++;
        }
        int last = times.size() - 1;
        while (!rules.isStanding(times.get(last))) {
            last--;
        }
        return last - first + 1;
    }

    @Test
    void heStandsAsLongAsTheSeriesCanGoOnWhateverTheHitAndTheSpeed() {
        for (float speed : new float[] {0.85F, 1.0F, 1.15F}) {
            for (float window : new float[] {0.8F, 1.0F, 1.5F}) {
                for (SeriesPoseRules rules : List.of(punch(window, speed), kick(window, speed))) {
                    long ticks = ticksFromNextToTheEndOfThePose(rules);
                    // A clip is looked at once a tick, so the start and the end can each be off by one.
                    assertTrue(Math.abs(ticks - window / TICK) <= 1.5F, rules + " stands for " + ticks + " ticks");
                    assertTrue(ticks < SeriesPoseRules.memoryTicks(window), rules + ": the pose outlasts the memory");
                }
            }
        }
    }

    @Test
    void thePoseDoesNotMoveAndTheClipGoesOnWhereItStopped() {
        SeriesPoseRules rules = punch(1.0F, 1.0F);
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
    void withoutAWindowTheClipRunsAsDrawn() {
        SeriesPoseRules rules = punch(0.0F, 1.0F);
        assertEquals(14, play(rules).size(), 1);
        assertFalse(rules.isStanding(0.260F));
        assertEquals(0.0F, rules.footing(0.300F));
        assertEquals(0, SeriesPoseRules.memoryTicks(0.0F));
        // A speed that makes no sense stops nobody.
        assertFalse(punch(1.0F, 0.0F).isStanding(0.260F));
    }

    @Test
    void aSpecialBeforeRhythmWaitsAsLongAsWithoutThePose() {
        for (float speed : new float[] {0.85F, 1.0F, 1.15F}) {
            for (SeriesPoseRules[] pair : new SeriesPoseRules[][] {
                    {punch(1.0F, speed), punch(0.0F, speed)}, {kick(1.0F, speed), kick(0.0F, speed)}}) {
                long with = play(pair[0]).stream().filter(pair[0]::isArmStillComingBack).count();
                long without = play(pair[1]).stream().filter(pair[1]::isArmStillComingBack).count();
                assertTrue(Math.abs(with - without) <= 1, pair[0] + ": " + with + " ticks, without the pose " + without);
            }
        }
    }

    @Test
    void theFeetComeDownInThePoseAndAreFreeAfterIt() {
        SeriesPoseRules rules = punch(1.0F, 1.0F);
        assertEquals(0.0F, rules.footing(0.200F));
        assertEquals(0.0F, rules.footing(0.260F), EXACT);
        assertTrue(rules.footing(0.26005F) > 0.2F && rules.footing(0.26005F) < 0.5F);
        assertEquals(1.0F, rules.footing(0.2605F), EXACT);
        assertEquals(1.0F, rules.footing(0.2609F), EXACT);
        assertTrue(rules.footing(0.311F) > 0.4F && rules.footing(0.311F) < 0.6F);
        assertEquals(0.0F, rules.footing(0.400F));
    }
}
