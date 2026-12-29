package com.sorcery.epicfightsorcery.combat.fist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.fist.PhaseClock.Lengths;
import com.sorcery.epicfightsorcery.combat.fist.PhaseClock.Moments;
import com.sorcery.epicfightsorcery.combat.fist.PhaseClock.Start;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Plays clips tick by tick on {@link PhaseClock} and {@link BlowPauseRules}, as Epic Fight does, and looks at a real clock. */
class PhaseClockTest {

    private static final float TICK = 0.05F;
    /** A clip is looked at once a tick, so the start and the end of a phase can each be off by one. */
    private static final float TWO_TICKS = 2.0F * TICK + 0.001F;
    private static final float PAUSE = 0.5F;

    /** A clip of a certain shape. */
    private record Clip(String name, Moments drawn, float length) {
        /** As in {@code registry/SorcerySpecials}: it stands for this long on the slow clock before it allows everything. */
        float opens() {
            return BlowPauseRules.freeAt(drawn.stands(), drawn.stands() + 0.5F);
        }
    }

    /** The two blends of {@code registry/SorcerySpecials}. */
    private static final Start BLENDS = Start.AT_ONCE.blendedIn(0.08F);
    private static final Start RUNS = Start.AT_ONCE.blendedIn(0.06F);

    /** One clip of each kind the mod has. */
    private static final List<Clip> CLIPS = List.of(
        new Clip("a long wind-up on the spot", new Moments(BLENDS, 0.900F, 0.950F, 1.100F, 1.117F, 1.760F), 2.02F),
        new Clip("a dash with hardly any drawn wind-up", new Moments(RUNS, 0.100F, 0.100F, 0.533F, 0.650F, 0.800F), 0.93F),
        new Clip("a kick after which he slides on for a while", new Moments(RUNS, 0.200F, 0.200F, 0.560F, 0.900F, 1.200F), 1.70F),
        new Clip("a drop that begins later", new Moments(BLENDS.skipping(0.120F), 0.450F, 0.620F, 0.720F, 0.740F, 0.900F), 1.55F),
        new Clip("a kick that goes on in the middle of a move", new Moments(Start.AT_ONCE, 0.0F, 0.0F, 0.490F, 0.800F, 0.950F), 1.20F),
        new Clip("the ending after a miss", new Moments(Start.AT_ONCE, 0.0F, 0.0F, 0.0F, 0.350F, 0.800F), 0.90F));

    private static final Lengths PROPOSED = new Lengths(0.80F, 0.50F, 0.40F, 0.60F, 1.10F);

    /** Real seconds, counted in ticks. */
    private record Seen(float windUp, float attack, float stood, float endlag, float stoodFree, float whole) {}

    private static Seen play(Clip clip, Lengths wanted, BlowOutcome outcome) {
        PhaseClock clock = new PhaseClock(clip.drawn, wanted, outcome, PAUSE);
        Moments drawn = clip.drawn;
        // The ticks of the blend, before the clip itself begins.
        int windUp = Math.round(drawn.start().lasts() / TICK);
        int attack = 0;
        int stood = 0;
        int endlag = 0;
        int stoodFree = 0;
        int ticks = 0;
        for (float time = drawn.start().enters(); time < clip.length && ticks < 400; ticks++) {
            float speed = clock.speed(time, TICK);
            assertTrue(speed > 0.0F, clip.name + " stops at " + time);
            BlowPauseRules pose = clock.pose(clip.length);
            boolean free = clock.askedAt(time, clip.opens()) >= clip.opens();
            windUp += time < drawn.strikes() ? 1 : 0;
            attack += time >= drawn.strikes() && time < drawn.closes() ? 1 : 0;
            stood += pose.isStanding(time) ? 1 : 0;
            endlag += time >= drawn.closes() && !free ? 1 : 0;
            stoodFree += pose.isStanding(time) && free ? 1 : 0;
            assertEquals(free, pose.hasBegun(time), clip.name + ": the clock of the clip and that of the pose differ at " + time);
            assertFalse(free && time < drawn.stands(), clip.name + ": free before he stands");
            time = pose.tick(time, time + TICK * speed, false);
        }
        assertTrue(ticks < 400, clip.name + " never ends");
        return new Seen(windUp * TICK, attack * TICK, stood * TICK, endlag * TICK, stoodFree * TICK, ticks * TICK);
    }

    @Test
    void windUpAndAttackLastAsLongAsTheConfigSays() {
        for (float seconds : new float[] {0.15F, 0.35F, 0.6F, 1.0F, 2.0F}) {
            Lengths wanted = new Lengths(seconds, seconds, 0.3F, 0.5F, 0.9F);
            for (Clip clip : CLIPS) {
                if (clip.drawn.strikes() == 0.0F) {
                    continue;
                }
                Seen seen = play(clip, wanted, BlowOutcome.MISSED);
                assertEquals(seconds, seen.windUp, TWO_TICKS, clip.name + ": wind-up");
                assertEquals(seconds, seen.attack, TWO_TICKS, clip.name + ": attack");
            }
        }
    }

    /** Epic Fight's blend: whole ticks, and what is too much of the last one is missing from the clip. */
    @Test
    void theBlendIsPartOfTheWindUp() {
        assertEquals(0.10F, RUNS.lasts(), 0.0001F);
        assertEquals(0.04F, RUNS.enters(), 0.0001F);
        assertEquals(0.10F, BLENDS.lasts(), 0.0001F);
        assertEquals(0.14F, BLENDS.skipping(0.120F).enters(), 0.0001F);
        // The leaps blend for exactly two ticks.
        assertEquals(0.10F, Start.AT_ONCE.blendedIn(0.10F).lasts(), 0.0001F);
        assertEquals(0.0F, Start.AT_ONCE.enters(), 0.0F);
    }

    /** The ram of the plain style: with somebody near it begins in the middle, and the rest of the wind-up has seconds of its own. */
    @Test
    void aClipBegunLaterHasTheSecondsThatAreLeft() {
        Moments ram = new Moments(RUNS, 0.900F, 1.000F, 1.800F, 1.917F, 2.067F);
        Lengths wanted = new Lengths(1.05F, 0.80F, 0.30F, 0.60F, 0.90F);
        PhaseClock whole = new PhaseClock(ram, wanted, BlowOutcome.MISSED, PAUSE);
        assertEquals(1.05F, whole.secondsUntil(1.000F), 0.001F);
        PhaseClock near = whole.begunLater(0.580F, 0.667F);
        assertEquals(0.70F, near.secondsUntil(1.000F), 0.001F);
        assertEquals(0.80F, near.secondsBetween(1.000F, 1.800F), 0.001F);
        // The push-off is never slowed down.
        assertEquals(0.10F, near.secondsBetween(0.900F, 1.000F), 0.001F);
        assertEquals(0.75F, whole.begunLater(0.460F, 0.714F).secondsUntil(1.000F), 0.001F);
    }

    /** Whoever loses his balance is not frozen for half a second. He still does nothing until the endlag is over. */
    @Test
    void anEndingInWhichHeStaggersOnHasNoPose() {
        Clip stagger = new Clip("he loses his balance", new Moments(Start.AT_ONCE, 0.0F, 0.0F, 0.0F, 0.880F, 0.900F, true), 0.933F);
        for (float endlag : new float[] {0.3F, 0.9F, 1.6F}) {
            Seen seen = play(stagger, new Lengths(0.0F, 0.0F, 0.3F, 0.6F, endlag), BlowOutcome.MISSED);
            assertEquals(Math.max(0.9F, endlag), seen.endlag, TWO_TICKS, "endlag " + endlag);
            // More seconds than the clip has: then he staggers more slowly.
            assertEquals(0.0F, seen.stood, 0.001F, "stands with " + endlag);
        }
    }

    /** Whatever the setting of the pause: he is seen. */
    @Test
    void withoutAPauseHeStillStandsAfterAHit() {
        for (Clip clip : CLIPS) {
            assertTrue(new PhaseClock(clip.drawn, PROPOSED, BlowOutcome.HIT, 0.0F).standSeconds() >= PhaseClock.SHORTEST_POSE, clip.name);
        }
    }

    /** The jump and the lunge keep their speed: only the part before them is shown slowly. */
    @Test
    void aLongWindUpDoesNotSlowTheReleaseDown() {
        PhaseClock clock = new PhaseClock(CLIPS.get(0).drawn, new Lengths(2.0F, 0.15F, 0.4F, 0.4F, 1.1F), BlowOutcome.MISSED, PAUSE);
        assertTrue(clock.speed(0.3F, TICK) < 0.5F);
        assertEquals(1.0F, clock.speed(0.9F, TICK), 0.001F);
    }

    /** The author's rule: after every blow he is seen standing for half a second at least, whatever it came to. */
    @Test
    void heStandsForHalfASecondAtLeast() {
        for (Lengths wanted : List.of(PROPOSED, new Lengths(0.8F, 0.5F, 0.0F, 0.0F, 0.0F), new Lengths(0.8F, 0.5F, 2.0F, 2.0F, 2.0F))) {
            for (Clip clip : CLIPS) {
                for (BlowOutcome outcome : BlowOutcome.values()) {
                    Seen seen = play(clip, wanted, outcome);
                    assertTrue(seen.stood > 0.499F, clip.name + ", " + outcome + ", " + wanted + ": he stood for " + seen.stood + " s");
                }
            }
        }
    }

    /** Endlag is the punishment: after a miss or a block he can do nothing until all of it is over, up to two seconds and more. */
    @Test
    void afterAMissHeCanDoNothingForTheWholeEndlag() {
        for (float seconds : new float[] {1.1F, 1.5F, 2.0F}) {
            for (Clip clip : CLIPS) {
                for (BlowOutcome outcome : List.of(BlowOutcome.MISSED, BlowOutcome.BLOCKED)) {
                    Seen seen = play(clip, new Lengths(0.8F, 0.5F, 0.3F, seconds, seconds), outcome);
                    assertEquals(seconds, seen.endlag, TWO_TICKS, clip.name + ", " + outcome);
                    assertEquals(0.0F, seen.stoodFree, 0.0F, clip.name + ", " + outcome + ": free in the pose");
                }
            }
        }
    }

    /** After a hit comes the pause: he stands, and may choose what follows. */
    @Test
    void afterAHitHeIsSoonFreeAndStillStands() {
        for (Clip clip : CLIPS) {
            Seen hit = play(clip, PROPOSED, BlowOutcome.HIT);
            float least = Math.max(PROPOSED.endlagHit(), clip.drawn.stands() - clip.drawn.closes());
            assertEquals(least, hit.endlag, TWO_TICKS, clip.name);
            assertEquals(PAUSE, hit.stoodFree, TWO_TICKS, clip.name);
            assertTrue(hit.endlag < play(clip, PROPOSED, BlowOutcome.MISSED).endlag, clip.name + ": a hit is no better than a miss");
        }
    }

    /** What he begins behind the held picture nobody sees: a hit frees him only when it is over. Nothing else changes. */
    @Test
    void afterAHitHeIsNotFreeBeforeThePictureMovesAgain() {
        float picture = 0.90F;
        for (Clip clip : CLIPS) {
            PhaseClock plain = new PhaseClock(clip.drawn, PROPOSED, BlowOutcome.HIT, PAUSE);
            PhaseClock waits = plain.freeAfterThePicture(picture);
            assertEquals(picture, waits.endlag(), 0.001F, clip.name);
            assertEquals(picture, play(clip, waits.wanted(), BlowOutcome.HIT).endlag, TWO_TICKS, clip.name);
            assertEquals(PAUSE, play(clip, waits.wanted(), BlowOutcome.HIT).stoodFree, TWO_TICKS, clip.name);
            assertEquals(plain.secondsUntil(clip.drawn.closes()), waits.secondsUntil(clip.drawn.closes()), 0.001F, clip.name + ": the blow");
            for (BlowOutcome other : List.of(BlowOutcome.MISSED, BlowOutcome.BLOCKED)) {
                assertEquals(plain.after(other).endlag(), waits.after(other).endlag(), 0.0F, clip.name + ", " + other);
            }
            assertEquals(plain, plain.freeAfterThePicture(0.1F), clip.name + ": a short picture");
        }
    }

    /** Whoever holds an enemy until the blow lands, or until the clip is over, asks how long that takes for real. */
    @Test
    void itKnowsHowLongAPartOfTheClipTakes() {
        for (Clip clip : CLIPS) {
            for (BlowOutcome outcome : BlowOutcome.values()) {
                PhaseClock clock = new PhaseClock(clip.drawn, PROPOSED, BlowOutcome.MISSED, PAUSE).after(outcome);
                Seen seen = play(clip, PROPOSED, outcome);
                String what = clip.name + ", " + outcome;
                assertEquals(seen.windUp + seen.attack, clock.secondsUntil(clip.drawn.closes()), TWO_TICKS, what + ": until it lands");
                assertEquals(seen.whole, clock.secondsUntil(clip.length), TWO_TICKS, what + ": the whole clip");
                assertEquals(clock.secondsUntil(clip.length) - clock.secondsUntil(clip.drawn.closes()),
                    clock.secondsBetween(clip.drawn.closes(), clip.length), 0.001F, what + ": from the blow to the end");
            }
        }
    }

    /** What the config says and what the fight log and the tests in the game are told is one number. */
    @Test
    void theEndlagItNamesIsTheOneHeWaits() {
        for (Clip clip : CLIPS) {
            for (BlowOutcome outcome : BlowOutcome.values()) {
                float named = new PhaseClock(clip.drawn, PROPOSED, outcome, PAUSE).endlag();
                assertEquals(named, play(clip, PROPOSED, outcome).endlag, TWO_TICKS, clip.name + ", " + outcome);
            }
        }
    }

    /** Final Blow, whose braking after the contact is drawn: it has to be seen, and not hidden behind the held picture. */
    private static final Moments HEAVY = new Moments(BLENDS, 1.860F, 1.920F, 2.120F, 2.520F, 2.860F);
    private static final Lengths HEAVY_LENGTHS = new Lengths(2.00F, 0.20F, 0.40F, 0.40F, 1.10F);
    private static final float IMPACT = 0.32F;

    /** Real seconds this clip spends between two of its moments. The outcome becomes known at {@code heardAt}; before that it is a miss. */
    private static float spends(PhaseClock clock, float heardAt, float from, float to) {
        int steps = 0;
        // A hundredth of a tick at a time.
        float step = TICK / 100.0F;
        for (float time = HEAVY.start().enters(); time < to; ) {
            float speed = (time >= heardAt ? clock : clock.after(BlowOutcome.MISSED)).speed(time, step);
            assertTrue(speed > 0.0F, "it stops at " + time);
            steps += time >= from ? 1 : 0;
            assertTrue(steps < 100000, "it never gets to " + to);
            time += step * speed;
        }
        return steps * step;
    }

    @Test
    void aHeavyBlowThatHitWaitsInTheImpactAndIsFreeThatMuchLater() {
        PhaseClock plain = new PhaseClock(HEAVY, HEAVY_LENGTHS, BlowOutcome.HIT, PAUSE);
        PhaseClock heavy = plain.withImpact(IMPACT);
        // The attack lands at the same moment; the wait comes after it, at a tenth of the speed.
        assertEquals(plain.secondsUntil(HEAVY.closes()), heavy.secondsUntil(HEAVY.closes()), 0.001F);
        assertEquals(2.152F, heavy.goesOnAt(), 0.001F);
        assertEquals(IMPACT, heavy.secondsBetween(HEAVY.closes(), heavy.goesOnAt()), 0.001F);
        assertEquals(IMPACT, spends(heavy, 0.0F, HEAVY.closes(), heavy.goesOnAt()), 0.01F);
        assertEquals(plain.endlag() + 0.288F, heavy.endlag(), 0.001F);
        assertEquals(plain.secondsUntil(HEAVY.stands()) + 0.288F, heavy.secondsUntil(HEAVY.stands()), 0.001F);
        assertEquals(plain.standSeconds(), heavy.standSeconds(), 0.001F);
        // A longer impact lets the clip creep no further, or he would sink into the enemy.
        PhaseClock longer = plain.withImpact(2.0F * IMPACT);
        assertEquals(heavy.goesOnAt(), longer.goesOnAt(), 0.001F);
        assertEquals(2.0F * IMPACT, longer.secondsBetween(HEAVY.closes(), longer.goesOnAt()), 0.001F);
        // The same after the clip was begun later or asked about another outcome.
        assertEquals(IMPACT, heavy.after(BlowOutcome.MISSED).after(BlowOutcome.HIT).begunLater(0.0F, 1.0F).impact(), 0.0F);
    }

    @Test
    void aMissAndABlockKnowNoImpactAndNeitherDoesASwitchedOffHitStop() {
        PhaseClock plain = new PhaseClock(HEAVY, HEAVY_LENGTHS, BlowOutcome.HIT, PAUSE);
        for (PhaseClock clock : List.of(plain.withImpact(0.0F), plain.withImpact(IMPACT).after(BlowOutcome.MISSED), plain.withImpact(IMPACT).after(BlowOutcome.BLOCKED))) {
            assertEquals(HEAVY.closes(), clock.goesOnAt(), 0.0F);
            assertEquals(0.40F, clock.secondsBetween(HEAVY.closes(), HEAVY.stands()), 0.001F);
            assertEquals(new PhaseClock(HEAVY, HEAVY_LENGTHS, clock.outcome(), PAUSE).endlag(), clock.endlag(), 0.0F);
        }
    }

    /** The news of the hit can reach a client at any moment of the clip, or never. He is never kept, and never longer than the impact. */
    @Test
    void whoHearsOfTheHitLateIsNotKept() {
        PhaseClock heavy = new PhaseClock(HEAVY, HEAVY_LENGTHS, BlowOutcome.HIT, PAUSE).withImpact(IMPACT);
        for (float heardAt = 2.0F; heardAt < 2.5F; heardAt += 0.01F) {
            float seconds = spends(heavy, heardAt, HEAVY.closes(), HEAVY.stands());
            assertTrue(seconds > 0.39F && seconds < 0.40F + 0.30F, "heard at " + heardAt + ": " + seconds + " s");
        }
    }

    /** Nobody may hear of a Black Flash too late: at any moment until he stands, he is held for the whole of it, and free as soon as after any other hit. */
    @Test
    void anImpactThatNobodyMayMissBeginsWhenItIsHeardOf() {
        for (Clip clip : CLIPS) {
            for (float heardAt = Math.max(0.0F, clip.drawn.closes() - 0.1F); heardAt <= clip.drawn.stands(); heardAt += 0.01F) {
                PhaseClock plain = new PhaseClock(clip.drawn, PROPOSED, BlowOutcome.HIT, PAUSE);
                PhaseClock held = plain.withImpact(LONG_IMPACT, heardAt);
                float from = Math.max(heardAt, clip.drawn.closes());
                float waits = untilHeIsFree(held, from) - untilHeIsFree(plain, from);
                String when = clip.name + ", heard at " + heardAt + ": ";
                assertTrue(untilHeIsFree(held, from) >= LONG_IMPACT - TICK, when + "free after " + untilHeIsFree(held, from));
                assertTrue(waits <= LONG_IMPACT + TICK, when + "held " + waits + " s longer");
                assertTrue(held.goesOnAt() <= from + 0.033F || heardAt < clip.drawn.closes(), when + "it creeps to " + held.goesOnAt());
            }
        }
        // Heard in time it is the impact of every other blow.
        PhaseClock heavy = new PhaseClock(HEAVY, HEAVY_LENGTHS, BlowOutcome.HIT, PAUSE);
        assertEquals(heavy.withImpact(IMPACT).goesOnAt(), heavy.withImpact(IMPACT, 2.0F).goesOnAt(), 0.0F);
    }

    private static final float LONG_IMPACT = 1.4F;

    private static float untilHeIsFree(PhaseClock clock, float from) {
        float seconds = 0.0F;
        for (float time = from; !clock.isFree(time); ) {
            // Where he stands his time goes so slowly that smaller steps would be lost in the rounding.
            boolean stands = time >= clock.drawn().stands();
            float step = stands ? TICK / 5.0F : TICK / 100.0F;
            time = stands ? time + step / BlowPauseRules.SLOWER : Math.min(clock.drawn().stands(), time + step * clock.speed(time, step));
            seconds += step;
            assertTrue(seconds < 100.0F, "he is never free");
        }
        return seconds;
    }

    /** An impact on a clip with hardly anything drawn after the attack, or longer than any config should have it. */
    @Test
    void anImpactFitsIntoEveryClip() {
        for (Clip clip : CLIPS) {
            for (float seconds : new float[] {0.05F, IMPACT, 1.0F}) {
                PhaseClock clock = new PhaseClock(clip.drawn, PROPOSED, BlowOutcome.HIT, PAUSE).withImpact(seconds);
                assertTrue(clock.goesOnAt() > clip.drawn.closes() && clock.goesOnAt() < clip.drawn.stands(), clip.name);
                assertEquals(seconds, clock.secondsBetween(clip.drawn.closes(), clock.goesOnAt()), 0.002F, clip.name);
            }
        }
    }

    /** A part of what he may do comes before the endlag of a hit is over: in the pose, on the way to it, and later by the impact. */
    @Test
    void aMomentAfterAHitCanLieBeforeHeIsFree() {
        for (Clip clip : CLIPS) {
            float stands = clip.drawn.stands() - clip.drawn.closes();
            for (float after : new float[] {stands / 2.0F, stands + 0.10F}) {
                Lengths wanted = new Lengths(0.80F, 0.50F, stands + 0.30F, stands + 0.60F, stands + 1.10F);
                for (float impact : new float[] {0.0F, IMPACT}) {
                    PhaseClock clock = new PhaseClock(clip.drawn, wanted, BlowOutcome.HIT, PAUSE).withImpact(impact);
                    float early = -1.0F;
                    float free = -1.0F;
                    float seconds = 0.0F;
                    for (float time = clip.drawn.closes(); free < 0.0F && seconds < 3.0F; seconds += TICK) {
                        early = early < 0.0F && clock.isPast(time, after) ? seconds : early;
                        free = clock.isFree(time) ? seconds : free;
                        time = clock.pose(clip.length).tick(time, time + clock.speed(time, TICK) * TICK, false);
                    }
                    assertEquals(after + impact, early, TWO_TICKS, clip.name + ", " + after + " after the attack, impact " + impact);
                    assertEquals(clock.endlag(), free, TWO_TICKS, clip.name);
                }
            }
            for (BlowOutcome none : List.of(BlowOutcome.MISSED, BlowOutcome.BLOCKED)) {
                assertFalse(new PhaseClock(clip.drawn, PROPOSED, none, PAUSE).isPast(clip.drawn.stands(), 0.0F), clip.name);
            }
        }
    }

    @Test
    void numbersInTheWrongOrderAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new Moments(BLENDS, 0.2F, 0.1F, 0.3F, 0.4F, 0.5F));
        assertThrows(IllegalArgumentException.class, () -> new Moments(BLENDS, 0.1F, 0.2F, 0.4F, 0.4F, 0.5F));
        // With no way back he would be free in the pose, and a miss would punish nobody.
        assertThrows(IllegalArgumentException.class, () -> new Moments(BLENDS, 0.1F, 0.2F, 0.3F, 0.5F, 0.5F));
    }

    /** A clip that may be loaded in no picture but its first: then the whole wind-up is slowed down, and it still lasts as long as the config says. */
    @Test
    void aWindUpWithoutALoadedPictureStillHasItsSeconds() {
        Moments drawn = new Moments(RUNS, 0.040F, 0.200F, 0.500F, 0.650F, 0.800F);
        PhaseClock clock = new PhaseClock(drawn, new Lengths(0.90F, 0.50F, 0.40F, 0.60F, 1.10F), BlowOutcome.HIT, PAUSE);
        assertEquals(0.90F, clock.secondsUntil(0.200F), 0.001F);
    }

    /** What is left of the clip when he is free again plays as it is drawn, however slow the way back before it was. */
    @Test
    void theRestOfTheClipRunsAtItsOwnSpeed() {
        for (Clip clip : CLIPS) {
            PhaseClock missed = new PhaseClock(clip.drawn, PROPOSED, BlowOutcome.MISSED, PAUSE);
            assertEquals(clip.length - clip.drawn.next(), missed.secondsBetween(clip.drawn.next(), clip.length), 0.001F, clip.name);
            assertEquals(1.0F, missed.speed(clip.drawn.next(), TICK), 0.001F, clip.name);
        }
    }

    /** Whoever staggers on needs the whole endlag for it, neither stands nor is held in a pose, and is back on his feet when the endlag is over. */
    @Test
    void theStaggerLastsAsLongAsTheEndlag() {
        Moments stagger = new Moments(Start.AT_ONCE, 0.0F, 0.0F, 0.200F, 0.880F, 0.900F, true);
        PhaseClock clock = new PhaseClock(stagger, new Lengths(0.0F, 0.2F, 0.3F, 0.6F, 1.6F), BlowOutcome.MISSED, PAUSE);
        assertEquals(1.6F, clock.endlag(), 0.001F);
        assertEquals(1.6F, clock.secondsBetween(0.200F, 0.900F), 0.001F);
        assertEquals(0.0F, clock.standSeconds());
        assertEquals(0.0F, clock.heldFor());
        assertEquals(0.7F, clock.after(BlowOutcome.BLOCKED).endlag(), 0.001F, "never faster than it is drawn");
        assertTrue(clock.after(BlowOutcome.HIT).standSeconds() >= PhaseClock.SHORTEST_POSE, "after a hit he stands like everybody");
    }

    /** A short impact creeps by a tenth of itself, so what is drawn after the contact is as slow as in a long one. */
    @Test
    void aShortImpactCreepsByATenthOfItself() {
        PhaseClock light = new PhaseClock(HEAVY, HEAVY_LENGTHS, BlowOutcome.HIT, PAUSE).withImpact(0.20F);
        assertEquals(HEAVY.closes() + 0.020F, light.goesOnAt(), 0.0005F);
        assertEquals(0.20F, light.secondsBetween(HEAVY.closes(), light.goesOnAt()), 0.001F);
    }

    /** The pose lies between the way to it and the way back. It belongs to the seconds that begin with it, not to those that end there. */
    @Test
    void thePoseCountsFromTheMomentHeStands() {
        PhaseClock clock = new PhaseClock(HEAVY, HEAVY_LENGTHS, BlowOutcome.HIT, PAUSE);
        float back = HEAVY.next() - HEAVY.stands();
        assertEquals(HEAVY.stands() - HEAVY.closes(), clock.secondsBetween(HEAVY.closes(), HEAVY.stands()), 0.001F);
        assertEquals(clock.standSeconds() + back, clock.secondsBetween(HEAVY.stands(), HEAVY.next()), 0.001F);
        assertEquals(back / 2.0F, clock.secondsBetween(HEAVY.stands() + back / 2.0F, HEAVY.next()), 0.001F);
    }

    /** Until the attack is over the clip answers for itself, and nothing that comes "so long after the attack" has come yet. */
    @Test
    void duringTheAttackNothingAfterItHasBegun() {
        PhaseClock clock = new PhaseClock(HEAVY, HEAVY_LENGTHS, BlowOutcome.HIT, PAUSE);
        float during = HEAVY.closes() - 0.05F;
        assertEquals(during, clock.askedAt(during, HEAVY.next()));
        assertFalse(clock.isPast(during, 0.0F));
        assertTrue(clock.isPast(HEAVY.closes(), 0.0F));
        float after = (HEAVY.stands() - HEAVY.closes()) / 2.0F;
        assertTrue(clock.isPast(HEAVY.closes() + after, after), "to the moment, whatever the clock's sum is rounded to");
    }
}
