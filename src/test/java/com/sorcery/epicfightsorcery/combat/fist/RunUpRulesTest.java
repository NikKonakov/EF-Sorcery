package com.sorcery.epicfightsorcery.combat.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.fist.RunUpRules.Step;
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

    /** He shuffled his feet and then burst forward. */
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

    /** The slide at 3, 3.5, 4.4, 5.7 and 7 blocks: from the run on he only gets faster. */
    @Test
    void withLongStridesHeNeverBrakes() {
        for (float[] way : new float[][] {{2.05F, 0.34F}, {2.55F, 0.34F}, {3.45F, 0.45F}, {4.75F, 0.62F}, {6.05F, 0.85F}}) {
            float speed = SPRINT;
            float gone = 0.0F;
            float before = SPRINT;
            for (float left = way[1]; left > 0.001F; left -= TICK) {
                float tick = Math.min(TICK, left);
                Step step = RunUpRules.quickens(speed, way[0] - gone, left, tick);
                assertTrue(step.blocks() / tick > before - 0.05F && step.blocks() / tick < 13.1F,
                    way[0] + " blocks: " + before + " and then " + step.blocks() / tick + " blocks per second");
                before = step.blocks() / tick;
                gone += step.blocks();
                speed = step.speed();
            }
            assertEquals(way[0], gone, 0.001F, "he does not arrive");
        }
        assertEquals(0.0F, RunUpRules.quickens(SPRINT, 0.0F, 0.3F, TICK).blocks());
        assertTrue(RunUpRules.quickens(SPRINT, 1.0F, 0.34F, TICK).blocks() > 0.0F);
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

    /** Up to somebody with a jump at the end: how fast he is in every tick, the floor first. */
    private static List<Float> leaps(float room, float floor, float air) {
        List<Float> speeds = new ArrayList<>();
        float speed = SPRINT;
        float gone = 0.0F;
        for (float passed = 0.0F; passed < floor + air - 0.001F; passed += TICK) {
            float tick = Math.min(TICK, floor + air - passed);
            Step step = RunUpRules.leaps(speed, room - gone, floor - passed, air - Math.max(0.0F, passed - floor), tick);
            speeds.add(step.blocks() / tick);
            gone += step.blocks();
            speed = step.speed();
        }
        assertEquals(room, gone, 0.01F, "he does not arrive");
        return speeds;
    }

    /** The way a zombie walks towards him belongs to the zombie. Whoever stands or walks away changes nothing. */
    @Test
    void theRoomIsWhatIsLeftWhenTheBlowArrives() {
        assertEquals(3.0F, RunUpRules.roomAtTheBlow(3.0F, 0.0F, 0.8F), 0.001F);
        assertEquals(3.0F - 2.3F * 0.8F, RunUpRules.roomAtTheBlow(3.0F, 2.3F, 0.5F + 0.3F), 0.001F);
        // The other would come all the way. He still does not stand still, but goes no further than there is room now.
        assertTrue(RunUpRules.roomAtTheBlow(1.5F, 2.3F, 1.0F) > 1.0F);
        assertEquals(0.4F, RunUpRules.roomAtTheBlow(0.4F, 2.3F, 1.0F), 0.001F);
        assertEquals(-0.2F, RunUpRules.roomAtTheBlow(-0.2F, 2.3F, 0.0F), 0.001F);
    }

    /** With an enemy near he hung in the air on the spot, and with a far one he jumped off at twice the speed of his run. */
    @Test
    void inTheAirTheSpeedStaysAsItWasAtTheTakeOff() {
        // The dropkick at 3, 4, 5, 6, 8.5 and 11 blocks: the room, and the seconds on the floor and in the air.
        for (float[] way : new float[][] {{1.95F, 0.165F}, {2.95F, 0.165F}, {3.95F, 0.165F}, {4.95F, 0.315F}, {7.45F, 0.585F}, {9.95F, 1.015F}}) {
            List<Float> speeds = leaps(way[0], way[1], 0.285F);
            String what = way[0] + " blocks: " + speeds;
            int inTheAir = (int) Math.ceil(way[1] / TICK);
            for (int tick = 1; tick < speeds.size(); tick++) {
                if (tick >= inTheAir) {
                    assertEquals(speeds.get(speeds.size() - 1), speeds.get(tick), 0.02F, what);
                } else {
                    assertTrue(Math.abs(speeds.get(tick) - speeds.get(tick - 1)) < 1.4F, what);
                }
            }
            assertTrue(speeds.get(speeds.size() - 1) > 2.0F, what);
        }
    }

    @Test
    void withHardlyAnyRoomHeStillGoesForwardInTheAir() {
        List<Float> speeds = leaps(0.95F, 0.165F, 0.285F);
        assertTrue(speeds.stream().allMatch(speed -> speed > 0.55F), speeds.toString());
        assertTrue(leaps(0.3F, 0.165F, 0.285F).stream().allMatch(speed -> speed >= 0.0F));
        assertTrue(leaps(0.0F, 0.165F, 0.285F).stream().allMatch(speed -> speed == 0.0F));
        // Somebody who steps back in the last moment is not chased through the air.
        assertEquals(4.0F * TICK, RunUpRules.leaps(4.0F, 9.0F, 0.0F, 0.3F, TICK).blocks(), 0.0001F);
    }

    @Test
    void whoFliesNeverGetsFaster() {
        assertEquals(new Step(4.0F * TICK, 4.0F), RunUpRules.glides(4.0F, 9.0F * TICK, TICK));
        assertEquals(1.0F, RunUpRules.glides(4.0F, 1.0F * TICK, TICK).speed(), 0.001F);
        assertEquals(4.0F, RunUpRules.glides(4.0F, 0.0F, 0.0F).speed());
    }

    @Test
    void theBoundAndTheLeapShareTheRoomTheFootLeavesThem() {
        // Four blocks left, one of them over the foot, and half a second in the air: a third of it before the foot, the rest after it.
        float room = 4.0F;
        float speed = RunUpRules.flies(room, 1.0F, 0.5F, RunUpRules.BOUNDS_WITH);
        assertEquals(6.0F, speed, 1.0E-4F);
        room -= speed * 0.2F + 1.0F;
        assertEquals(speed, RunUpRules.flies(room, 0.0F, 0.3F, speed), 1.0E-4F, "the same after the foot, so that he ends at the enemy");
        assertEquals(RunUpRules.BOUNDS_WITH, RunUpRules.flies(9.0F, 1.0F, 0.5F, RunUpRules.BOUNDS_WITH), "no bound is faster than that");
        assertTrue(RunUpRules.flies(0.0F, 1.0F, 0.5F, 9.0F) > 0.0F, "and without any room he does not hang in the air on the spot");
    }

    @Test
    void aFootThatStandsGoesAsDrawnUnlessThereIsNoRoomForIt() {
        assertEquals(-0.07F, RunUpRules.onTheFoot(-0.07F, 0.35F, 2.0F, 0.35F, 0.1F), "he sways back as drawn");
        // Half a block of room, a fifth of it for the leap: he comes 0.05 blocks less far, in ten equal pieces.
        assertEquals(0.095F, RunUpRules.onTheFoot(0.10F, 0.35F, 0.51F, 0.35F, 0.1F), 1.0E-4F);
        assertEquals(0.0F, RunUpRules.onTheFoot(0.35F, 0.35F, 0.0F, 0.35F, 1.0F), 1.0E-4F, "with nobody's room he ends where he began, and not behind it");
    }

    /** With little room he slows down in the middle, but he keeps walking there: never slower than 1.3 blocks a second, and never back. */
    @Test
    void withLittleRoomHeIsSlowInTheMiddleAndNeverGoesBack() {
        for (float speed : new float[] {SPRINT, 10.0F}) {
            float even = 1.6F;
            float seconds = 0.6F;
            assertEquals(1.3F, RunUpRules.next(speed, even * seconds, seconds, seconds / 2.0F).speed(), 0.001F, "half way, from " + speed);
        }
    }

    /** The last piece may be longer than the time that is left: he stands at the enemy and not in him. */
    @Test
    void aPieceLongerThanTheTimeLeftEndsAtTheEnemy() {
        RunUpRules.Step last = RunUpRules.next(SPRINT, 0.2F, 0.03F, TICK);
        assertEquals(0.2F, last.blocks(), 0.0001F);
        assertEquals(RunUpRules.HITS_WITH, last.speed(), 0.0001F);
        assertEquals(new RunUpRules.Step(0.2F, 4.0F), RunUpRules.next(4.0F, 0.2F, 0.0F, TICK), "no time is left: what is missing at once, at the speed he has");
        assertEquals(new RunUpRules.Step(0.2F, 4.0F), RunUpRules.quickens(4.0F, 0.2F, 0.0F, TICK), "and the same with long strides");
    }

    /** Floor and air together are the room, however fast he comes and however little it is. */
    @Test
    void theRunOnTheFloorAndTheFlightAreTheRoomTogether() {
        for (float speed : new float[] {2.0F, SPRINT, 9.0F}) {
            for (float room : new float[] {0.15F, 0.8F, 2.0F}) {
                float floor = 0.3F;
                float air = 0.4F;
                if (speed == 2.0F && room == 2.0F) {
                    continue; // further than he gets from so slow a start
                }
                RunUpRules.Step takesOff = RunUpRules.leaps(speed, room, floor, air, floor);
                assertEquals(room, takesOff.blocks() + takesOff.speed() * air, 0.001F, speed + " blocks a second, " + room + " blocks");
            }
        }
        assertEquals(3.0F, RunUpRules.leaps(3.0F, 0.5F, 0.0F, 0.0F, TICK).speed(), 0.0001F, "in the air with no time left the speed stays");
    }
}
