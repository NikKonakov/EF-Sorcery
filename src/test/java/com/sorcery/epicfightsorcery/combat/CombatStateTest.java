package com.sorcery.epicfightsorcery.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * "Is this a real fight?" (roadmap step 2.2), one rule per test. The mobs are plain ids and
 * time moves only when the test calls {@code tick}, so no game is needed.
 */
class CombatStateTest {

    /** Ten seconds, the default of {@code combat.memorySeconds}. */
    private static final int MEMORY = 200;

    private static final UUID ZOMBIE = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SKELETON = UUID.fromString("00000000-0000-0000-0000-000000000002");

    /** The mobs that are alive and close. A test removes one to let it die or fall behind. */
    private final Set<UUID> near = new HashSet<>(Set.of(ZOMBIE, SKELETON));

    private final CombatState state = new CombatState();

    private boolean tick() {
        return state.tick(MEMORY, near::contains);
    }

    private void tick(int times) {
        for (int i = 0; i < times; i++) {
            tick();
        }
    }

    @Test
    void aNewPlayerIsNotInCombat() {
        assertFalse(state.inCombat());
        assertFalse(tick());
        assertEquals(0, state.opponents());
    }

    @Test
    void standingNextToAMobThatNeverAttackedIsNotCombat() {
        // The AFK case: the zombie is near the whole time and nothing happens.
        tick(1000);
        assertFalse(state.inCombat());
    }

    @Test
    void hittingAMobThatNeverAttackedIsNotCombat() {
        // The training dummy case, and the cow case.
        assertFalse(state.playerHit(ZOMBIE));
        assertFalse(tick());
    }

    @Test
    void anAttackByAMobStartsTheFight() {
        state.opponentAttacked(ZOMBIE);
        assertTrue(state.inCombat());
        assertTrue(tick());
        assertTrue(state.isFighting(ZOMBIE));
        assertFalse(state.isFighting(SKELETON));
        assertEquals(1, state.opponents());
    }

    @Test
    void theFightGoesOnForTheMemoryTimeAfterTheLastBlow() {
        state.opponentAttacked(ZOMBIE);
        tick(MEMORY);
        assertTrue(state.inCombat(), "still in combat exactly at the end of the memory time");
        tick();
        assertFalse(state.inCombat(), "out of combat one tick later");
    }

    @Test
    void anotherAttackKeepsTheFightGoing() {
        state.opponentAttacked(ZOMBIE);
        tick(150);
        state.opponentAttacked(ZOMBIE);
        tick(150);
        assertTrue(state.inCombat());
    }

    @Test
    void hittingBackKeepsTheFightGoing() {
        state.opponentAttacked(ZOMBIE);
        tick(150);
        assertTrue(state.playerHit(ZOMBIE));
        tick(150);
        assertTrue(state.inCombat());
    }

    @Test
    void theFightEndsAtOnceWhenTheMobDiesOrFallsBehind() {
        state.opponentAttacked(ZOMBIE);
        tick(5);
        near.remove(ZOMBIE);
        assertFalse(tick());
    }

    @Test
    void aMobThatCameBackHasToAttackAgain() {
        state.opponentAttacked(ZOMBIE);
        near.remove(ZOMBIE);
        tick();
        near.add(ZOMBIE);
        tick();
        assertFalse(state.inCombat());
        assertFalse(state.playerHit(ZOMBIE));
    }

    @Test
    void twoMobsAreTwoFightsAndCombatLastsUntilTheLastOneEnds() {
        state.opponentAttacked(ZOMBIE);
        state.opponentAttacked(SKELETON);
        tick();
        assertEquals(2, state.opponents());

        near.remove(ZOMBIE);
        assertTrue(tick());
        assertEquals(1, state.opponents());

        near.remove(SKELETON);
        assertFalse(tick());
    }

    @Test
    void clearEndsEveryFight() {
        state.opponentAttacked(ZOMBIE);
        state.opponentAttacked(SKELETON);
        state.clear();
        assertFalse(state.inCombat());
        assertFalse(tick());
    }

    @Test
    void oneMinuteOfFightingIsCountedAsOneMinute() {
        // What the tracker does with the answer: one tick of combat time for each tick in combat.
        int combatTicks = 0;
        for (int tick = 0; tick < 1200; tick++) {
            if (tick % 20 == 0) {
                // The zombie lands a hit once a second.
                state.opponentAttacked(ZOMBIE);
            }
            if (tick()) {
                combatTicks++;
            }
        }
        assertEquals(1200, combatTicks);
    }
}
