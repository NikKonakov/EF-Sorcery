package com.sorcery.epicfightsorcery.combat.stance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

/** Lets a fighter stand for minutes and writes down what he does. */
class IdleClockTest {

    private static final IdleClock.Times TIMES = new IdleClock.Times(4, 30.0, 3);
    private static final int ROUND = 110;
    private static final int SCENE = 70;

    /** One thing he did: from which tick on; a null scene is a stretch of the stance. */
    private record Did(int from, IdleScene scene) {}

    private static List<Did> stand(long dice, IdleClock.Times times, int ticks) {
        IdleClock clock = new IdleClock(new SplittableRandom(dice), times);
        List<Did> all = new ArrayList<>(List.of(new Did(0, null)));
        IdleScene now = null;
        int left = ROUND;
        for (int tick = 1; tick <= ticks; tick++) {
            boolean over = --left == 0;
            IdleScene next = clock.tick(over, times);
            assertTrue(over || next == now, "a scene changes only where a clip is over");
            if (over) {
                left = next == null || next.isLoop() ? ROUND : SCENE;
            }
            if (next != now) {
                all.add(new Did(tick, next));
                now = next;
            }
        }
        return all;
    }

    /** Every so many rounds something else comes, one round more or less, and never the same twice in a row. */
    private static void assertNowAndThen(IdleClock.Times times, IdleScene between, int rounds) {
        boolean fewer = false;
        boolean more = false;
        for (long dice = 0; dice < 200; dice++) {
            List<Did> all = stand(dice, times, 20 * 300);
            IdleScene last = null;
            for (int i = 1; i < all.size(); i++) {
                Did did = all.get(i);
                if (all.get(i - 1).scene() == between) {
                    int passed = (did.from() - all.get(i - 1).from()) / ROUND;
                    assertTrue(passed == rounds || passed == rounds + 1, "rounds before " + did.scene() + ": " + passed);
                    fewer |= passed == rounds;
                    more |= passed == rounds + 1;
                    assertNotEquals(last, did.scene());
                    last = did.scene();
                }
            }
        }
        assertTrue(fewer && more);
    }

    @Test
    void theFourthOrFifthRoundIsAHabitAndNeverTheSameTwice() {
        IdleClock.Times neverAway = new IdleClock.Times(4, 3600.0, 3);
        assertNowAndThen(neverAway, null, 3);
        for (long dice = 0; dice < 100; dice++) {
            assertTrue(stand(dice, neverAway, 20 * 180).stream().allMatch(did -> did.scene() == null || did.scene().isVariation()));
        }
    }

    @Test
    void afterHalfAMinuteThePlayerIsAwayAndAHabitCameBefore() {
        for (long dice = 0; dice < 200; dice++) {
            List<Did> all = stand(dice, TIMES, 20 * 60);
            assertTrue(all.get(1).scene().isVariation(), "first of all a habit");
            Did away = all.stream().filter(did -> did.scene() == IdleScene.AFK_IN).findFirst().orElseThrow();
            assertTrue(away.from() >= 20 * 30 && away.from() <= 20 * 30 + ROUND + SCENE, "he goes at tick " + away.from());
        }
    }

    @Test
    void whoeverIsAwayStaysAwayAndDoesSomethingNowAndThen() {
        for (long dice = 0; dice < 200; dice++) {
            List<Did> all = stand(dice, TIMES, 20 * 600);
            int in = 0;
            while (all.get(in).scene() != IdleScene.AFK_IN) {
                in++;
            }
            for (int i = in + 1; i < all.size(); i++) {
                IdleScene scene = all.get(i).scene();
                assertTrue((i - in) % 2 == 1 ? scene == IdleScene.AFK_LOOP : scene == IdleScene.AFK_1 || scene == IdleScene.AFK_2, "he does " + scene);
            }
        }
        assertNowAndThen(new IdleClock.Times(1, 0.0, 3), IdleScene.AFK_LOOP, 2);
    }

    @Test
    void theSameDiceShowTheSameScenes() {
        assertEquals(stand(7, TIMES, 20 * 600), stand(7, TIMES, 20 * 600));
        assertNotEquals(stand(7, TIMES, 20 * 600), stand(8, TIMES, 20 * 600));
    }

    @Test
    void whoeverLooksRoundTakesTheGuardUpAgainAndWaitsAnew() {
        IdleClock clock = new IdleClock(new SplittableRandom(1), TIMES);
        int tick = 1;
        while (clock.tick(tick % ROUND == 0, TIMES) != IdleScene.AFK_LOOP) {
            tick++;
        }
        assertEquals(IdleScene.AFK_OUT, clock.lookedRound(TIMES));
        assertEquals(IdleScene.AFK_OUT, clock.tick(false, TIMES));
        assertNull(clock.tick(true, TIMES));
        for (int since = 1; since < 20 * 30 - 5; since++) {
            IdleScene scene = clock.tick(since % ROUND == 0, TIMES);
            assertTrue(scene == null || scene.isVariation(), "away again after " + since + " ticks");
        }
    }

    @Test
    void aHabitRunsOnWhenHeLooksRound() {
        IdleClock clock = new IdleClock(new SplittableRandom(1), TIMES);
        int tick = 1;
        IdleScene scene = null;
        while (scene == null) {
            scene = clock.tick(tick++ % ROUND == 0, TIMES);
        }
        assertTrue(scene.isVariation());
        assertEquals(scene, clock.lookedRound(TIMES));
        assertFalse(clock.tick(true, TIMES) == scene);
    }
}
