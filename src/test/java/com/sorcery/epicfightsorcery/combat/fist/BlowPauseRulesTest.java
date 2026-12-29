package com.sorcery.epicfightsorcery.combat.fist;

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
        assertFalse(kick(0.5F).isOver(0.540F), "he stands in it");
        assertTrue(kick(0.5F).isOver(0.800F));
        assertFalse(airHit(0.5F).hasBegun(0.4401F), "he stands, but nothing may follow yet");
        assertTrue(airHit(0.5F).hasBegun(airHit(0.5F).free()));
        assertTrue(punch(0.0F).hasBegun(0.300F), "also when nobody wants a pause");
    }

    /** The last hit of a series: Plain's side kick, drawn with its foot out from 0.45. */
    private static BlowPauseRules lastHit(float chosen, float endlag) {
        return new BlowPauseRules(0.450F, BlowPauseRules.freeAt(0.450F, 0.450F), 0.900F,
            BlowPauseRules.secondsOf(Math.max(chosen, endlag), 0.450F, 0.450F), endlag);
    }

    @Test
    void theEndlagOfTheLastHitIsTheFirstPartOfThePauseAndDoesNotMakeItLonger() {
        BlowPauseRules rules = lastHit(0.5F, 0.4F);
        assertEquals(0.5F / TICK, count(rules, 1.0F, rules::isStanding), 1.0F);
        assertEquals(0.4F / TICK, count(rules, 1.0F, time -> rules.isStanding(time) && rules.isInEndlag(time)), 1.0F);
        assertEquals(0.1F / TICK, count(rules, 1.0F, rules::isStandingFree), 1.0F);
        assertTrue(rules.isInEndlag(0.300F), "from the blow on, not only from the pose");
        assertFalse(rules.isInEndlag(0.500F), "the leg comes back");
        assertTrue(rules.hasBegun(0.450F), "the special that follows may come at once");
        // Longer than the pause: he stands until it is over and is free then.
        BlowPauseRules longer = lastHit(0.0F, 0.8F);
        assertEquals(0.8F / TICK, count(longer, 1.0F, longer::isStanding), 1.0F);
        assertEquals(0, count(longer, 1.0F, longer::isStandingFree));
        // None: as every other hit.
        BlowPauseRules none = lastHit(0.5F, 0.0F);
        assertEquals(0, count(none, 1.0F, none::isInEndlag));
        assertEquals(0.5F / TICK, count(none, 1.0F, none::isStandingFree), 1.0F);
    }

    @Test
    void withoutAPauseTheClipRunsAsDrawn() {
        BlowPauseRules rules = punch(0.0F);
        assertEquals(14, play(rules, 1.0F).size(), 1);
        assertFalse(rules.isStanding(0.260F));
        assertEquals(0.0F, rules.footing(0.300F));
        assertEquals(0.0F, rules.letsGo(0.300F));
        assertEquals(0.0F, rules.stoodFor(0.300F));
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
    void theMovementOfThePauseKnowsHowLongHeStandsAndDiesAwayAfterIt() {
        BlowPauseRules rules = punch(1.0F);
        assertEquals(0.0F, rules.letsGo(0.250F));
        assertEquals(0.0F, rules.stoodFor(0.260F), EXACT);
        assertEquals(1.0F, rules.letsGo(0.260F), EXACT);
        assertEquals(0.4F, rules.stoodFor(0.2604F), 0.001F);
        assertEquals(1.0F, rules.letsGo(0.2609F), EXACT);
        // The arm comes back: he has stood for the whole pause, and what is left of the movement goes without a jump.
        float before = 1.0F;
        for (float time = 0.262F; time < 0.480F; time += TICK / 3.0F) {
            assertEquals(1.0F, rules.stoodFor(time), EXACT);
            assertTrue(rules.letsGo(time) <= before && before - rules.letsGo(time) < 0.15F, "at " + time);
            before = rules.letsGo(time);
        }
        assertEquals(0.0F, rules.letsGo(0.470F));
    }

    /**
     * The clock adds up ticks, and the sum may be a hair short of the moment it stands for. That hair must not cost him another tick: not at the
     * moment he is free, and not at the one in which the pause or the endlag is over.
     */
    @Test
    void aHairOfRoundingCostsNoTick() {
        float hair = 0.00001F;
        BlowPauseRules air = airHit(0.5F);
        float free = air.free();
        float goesOn = air.stands() + air.seconds() / BlowPauseRules.SLOWER;
        assertTrue(air.isStandingFree(free - hair));
        assertTrue(air.hasBegun(free - hair));
        assertTrue(air.holdsTheLegs(free - hair));
        for (float moment : new float[] {goesOn - hair, goesOn}) {
            assertTrue(air.isOver(moment));
            assertFalse(air.isStanding(moment));
            assertFalse(air.holdsTheLegs(moment));
        }
        float early = goesOn - 10.0F * hair;
        assertTrue(air.isStanding(early) && air.holdsTheLegs(early) && !air.isOver(early));
        float endlagOver = 0.44F + 0.5F / BlowPauseRules.SLOWER;
        assertFalse(BlowPauseRules.isInEndlag(endlagOver - hair, 0.44F, 0.5F));
        assertTrue(BlowPauseRules.isInEndlag(endlagOver - 10.0F * hair, 0.44F, 0.5F));
    }

    /** The clock stops at the pose when a tick would carry it to or past it, and never when the clip has no pause. */
    @Test
    void theClockStopsAtThePoseItReaches() {
        BlowPauseRules hit = punch(0.5F);
        assertEquals(hit.stands(), hit.tick(0.22F, 0.27F, false));
        assertEquals(hit.stands(), hit.tick(0.21F, hit.stands(), false));
        assertEquals(0.25F, hit.tick(0.20F, 0.25F, false));
        assertEquals(0.27F, punch(0.0F).tick(0.22F, 0.27F, false), "a pause of no length");
    }
}
