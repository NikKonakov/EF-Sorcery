package com.sorcery.epicfightsorcery.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.special.RunUpRules.Step;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Runs up to somebody tick by tick, as the player's own client does. */
class RunUpRulesTest {

    private static final float TICK = 0.05F;
    private static final float SPRINT = 5.6F;

    /** Blocks per second in every tick of a run-up. */
    private static List<Float> speeds(float room, float seconds) {
        List<Float> speeds = new ArrayList<>();
        float speed = SPRINT;
        float gone = 0.0F;
        for (float left = seconds; left > 0.001F; left -= TICK) {
            Step step = RunUpRules.next(speed, room - gone, left, Math.min(TICK, left));
            speeds.add(step.blocks() / Math.min(TICK, left));
            gone += step.blocks();
            speed = step.speed();
        }
        assertEquals(room, gone, 0.001F, "he does not arrive");
        return speeds;
    }

    /** The author, Dec 25: he shuffled his feet and then burst forward. */
    @Test
    void theSpeedHasNoSteps() {
        for (float[] way : new float[][] {{1.9F, 0.70F}, {2.4F, 0.70F}, {2.4F, 0.75F}, {3.5F, 0.75F}, {4.7F, 0.75F}}) {
            List<Float> speeds = speeds(way[0], way[1]);
            for (int tick = 0; tick < speeds.size(); tick++) {
                float before = tick == 0 ? SPRINT : speeds.get(tick - 1);
                String what = way[0] + " blocks in " + way[1] + " s: " + speeds;
                assertTrue(speeds.get(tick) > 1.0F, what);
                assertTrue(Math.abs(speeds.get(tick) - before) < 1.4F, what);
            }
        }
    }

    @Test
    void withoutRoomHeStaysWhereHeIs() {
        assertTrue(speeds(0.0F, 0.70F).stream().allMatch(speed -> speed == 0.0F));
        assertEquals(0.0F, RunUpRules.next(SPRINT, -0.3F, 0.5F, TICK).blocks());
        // With hardly any he creeps on and never goes back.
        assertTrue(speeds(0.4F, 0.70F).stream().allMatch(speed -> speed >= 0.0F && speed < SPRINT));
    }

    /** The clip drives at more than nine blocks a second. */
    @Test
    void afterASlowRunUpHeGathersSpeed() {
        float drawn = 9.2F * TICK;
        float speed = 0.0F;
        List<Float> speeds = new ArrayList<>();
        for (int tick = 0; tick < 10; tick++) {
            Step step = RunUpRules.drives(speed, drawn, TICK);
            speed = step.speed();
            speeds.add(speed);
        }
        assertEquals(3.5F, speeds.get(0), 0.001F);
        assertEquals(4.5F, speeds.get(1), 0.001F);
        assertEquals(9.2F, speeds.get(9), 0.001F);
        // Whoever is fast already goes as drawn, and a hit that stops the picture takes nothing away.
        assertEquals(drawn, RunUpRules.drives(9.0F, drawn, TICK).blocks(), 0.0001F);
        assertEquals(7.0F, RunUpRules.drives(7.0F, 0.0F, 0.0F).speed());
    }
}
