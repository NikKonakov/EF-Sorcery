package com.sorcery.epicfightsorcery.combat.rules;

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

    /** Ten seconds, the default of {@code combat.lingerAfterKillSeconds}. */
    private static final int LINGER = 200;

    /** Is a mob that is after the player close by? A test switches it on and off. */
    private boolean threat;

    /** How often the state asked for {@link #threat}: the game's answer costs a search for mobs. */
    private int threatAsked;

    private final CombatState state = new CombatState();

    private boolean tick() {
        return state.tick(MEMORY, near::contains, () -> {
            threatAsked++;
            return threat;
        });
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
    void theFightEndsAtOnceWhenTheMobFallsBehind() {
        state.opponentAttacked(ZOMBIE);
        tick(5);
        near.remove(ZOMBIE);
        assertFalse(tick());
    }

    // ---- After a kill, and mobs that are still after the player (the author's play-test of M2) ----

    @Test
    void afterAKillCombatLastsALittleLonger() {
        state.opponentAttacked(ZOMBIE);
        tick(5);
        state.opponentDied(ZOMBIE, LINGER);
        near.remove(ZOMBIE);
        assertTrue(state.inCombat(), "in combat right after the kill, before the next tick");
        tick(LINGER);
        assertTrue(state.inCombat(), "still in combat exactly at the end of the linger time");
        tick();
        assertFalse(state.inCombat(), "out of combat one tick later");
    }

    @Test
    void theTimeAfterAKillIsNotAnOpenFight() {
        state.opponentAttacked(ZOMBIE);
        assertTrue(state.inOpenFight());
        state.opponentDied(ZOMBIE, LINGER);
        near.remove(ZOMBIE);
        tick();
        assertTrue(state.inCombat());
        // Combat time for the technique ladder counts open fights only.
        assertFalse(state.inOpenFight());
        assertEquals(0, state.opponents());
        assertFalse(state.isFighting(ZOMBIE));
    }

    @Test
    void theDeathOfAMobThePlayerWasNotFightingChangesNothing() {
        state.opponentDied(SKELETON, LINGER);
        assertFalse(state.inCombat());
        assertFalse(tick());

        // And with a fight open, the other fight simply goes on.
        state.opponentAttacked(ZOMBIE);
        state.opponentDied(SKELETON, LINGER);
        assertEquals(1, state.opponents());
    }

    @Test
    void aSecondKillStartsTheLingerTimeAgain() {
        state.opponentAttacked(ZOMBIE);
        state.opponentAttacked(SKELETON);
        state.opponentDied(ZOMBIE, LINGER);
        near.remove(ZOMBIE);
        tick(150);
        state.opponentDied(SKELETON, LINGER);
        near.remove(SKELETON);
        tick(150);
        assertTrue(state.inCombat(), "300 ticks after the first kill, 150 after the second");
        tick(51);
        assertFalse(state.inCombat());
    }

    @Test
    void aMobThatIsAfterThePlayerKeepsCombatGoingAfterTheKill() {
        state.opponentAttacked(ZOMBIE);
        state.opponentDied(ZOMBIE, LINGER);
        near.remove(ZOMBIE);
        threat = true;
        tick(2000);
        assertTrue(state.inCombat(), "another mob is still coming");
        assertFalse(state.inOpenFight(), "but it has not attacked, so no fight is open");

        // It gives up or dies: combat ends within one check, half a second.
        threat = false;
        tick(CombatState.THREAT_CHECK_TICKS + 1);
        assertFalse(state.inCombat());
    }

    @Test
    void aMobThatIsAfterThePlayerKeepsCombatGoingWhenTheFightGoesQuiet() {
        // The player backs off and the zombie follows without landing a hit: no blows for
        // longer than the memory time, but it is still coming.
        state.opponentAttacked(ZOMBIE);
        threat = true;
        tick(MEMORY + 300);
        assertTrue(state.inCombat());
        assertFalse(state.inOpenFight());

        threat = false;
        tick(CombatState.THREAT_CHECK_TICKS + 1);
        assertFalse(state.inCombat());
    }

    @Test
    void aMobThatIsAfterThePlayerKeepsCombatGoingWhenTheOpponentFallsBehind() {
        state.opponentAttacked(ZOMBIE);
        tick(5);
        threat = true;
        near.remove(ZOMBIE);
        assertTrue(tick());
    }

    @Test
    void aMobThatIsAfterThePlayerStartsNothingByItself() {
        // Combat still starts only with an attack that reaches the player.
        threat = true;
        tick(1000);
        assertFalse(state.inCombat());
    }

    @Test
    void theSearchForMobsRunsOnlyWhenItCanChangeTheAnswer() {
        // At peace: never.
        tick(100);
        assertEquals(0, threatAsked);

        // In an open fight: never, the fight itself is the answer.
        state.opponentAttacked(ZOMBIE);
        tick(100);
        assertEquals(0, threatAsked);

        // After the kill: once every THREAT_CHECK_TICKS, not every tick.
        state.opponentDied(ZOMBIE, LINGER);
        near.remove(ZOMBIE);
        tick(100);
        assertTrue(threatAsked >= 100 / CombatState.THREAT_CHECK_TICKS - 1 && threatAsked <= 100 / CombatState.THREAT_CHECK_TICKS + 1,
            "asked " + threatAsked + " times in 100 ticks");
    }

    @Test
    void anAttackDuringTheLingerTimeOpensAFightAgain() {
        state.opponentAttacked(ZOMBIE);
        state.opponentDied(ZOMBIE, LINGER);
        near.remove(ZOMBIE);
        tick(50);
        state.opponentAttacked(SKELETON);
        assertTrue(state.inOpenFight());
        tick(MEMORY + 1);
        // The linger time of the kill is long over; the new fight ended by itself after its memory time.
        assertFalse(state.inOpenFight());
        assertFalse(state.inCombat());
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

    // ---------------------------------------------------------------
    // A clean fight: no health lost since the mob's first attack (the style ladder's step Mastery)
    // ---------------------------------------------------------------

    @Test
    void aFightIsCleanUntilThePlayerLosesHealth() {
        state.opponentAttacked(ZOMBIE);
        tick(5);
        assertTrue(state.isCleanFight(ZOMBIE), "the attack was blocked: nothing was lost");

        state.playerLostHealth();

        assertFalse(state.isCleanFight(ZOMBIE));
        state.opponentAttacked(ZOMBIE);
        state.playerHit(ZOMBIE);
        assertFalse(state.isCleanFight(ZOMBIE), "more blows do not make it clean again");
    }

    @Test
    void aMobThatNeverAttackedHasNoCleanFight() {
        state.playerHit(ZOMBIE);

        assertFalse(state.isCleanFight(ZOMBIE), "a kill from behind is not a fight");
    }

    @Test
    void healthLostToAnythingSpoilsEveryOpenFightAndNoLaterOne() {
        state.opponentAttacked(ZOMBIE);
        state.playerLostHealth();
        // The skeleton joins after the health was lost: its fight starts clean.
        state.opponentAttacked(SKELETON);

        assertFalse(state.isCleanFight(ZOMBIE));
        assertTrue(state.isCleanFight(SKELETON));
    }

    @Test
    void whenCleanFightsStartOverAnOpenFightIsNoLongerCleanAndGoesOn() {
        // The style ladder calls this when a step opens: the fight began before the new goal did.
        state.opponentAttacked(ZOMBIE);
        state.cleanFightsStartOver();

        assertFalse(state.isCleanFight(ZOMBIE));
        assertTrue(state.isFighting(ZOMBIE), "the fight itself is not over");
        // A mob that attacks from now on has a clean fight.
        state.opponentAttacked(SKELETON);
        assertTrue(state.isCleanFight(SKELETON));
    }

    @Test
    void aFightThatIsNotCleanSaysWhy() {
        assertEquals(CombatState.Clean.NO_FIGHT, state.cleanOf(ZOMBIE), "a mob that never attacked");
        state.opponentAttacked(ZOMBIE);
        assertEquals(CombatState.Clean.CLEAN, state.cleanOf(ZOMBIE));
        assertEquals(1, state.cleanFights());

        state.cleanFightsStartOver();
        assertEquals(CombatState.Clean.BEGAN_BEFORE_GOAL, state.cleanOf(ZOMBIE));
        assertEquals(0, state.cleanFights());

        // Lost health is the answer when both are true: it is what the player can change.
        state.playerLostHealth();
        assertEquals(CombatState.Clean.HEALTH_LOST, state.cleanOf(ZOMBIE));

        // The skeleton joins now: one of the two open fights is clean.
        state.opponentAttacked(SKELETON);
        assertEquals(2, state.opponents());
        assertEquals(1, state.cleanFights());

        // A fight that is over takes both marks with it.
        state.opponentDied(ZOMBIE, 0);
        assertEquals(CombatState.Clean.NO_FIGHT, state.cleanOf(ZOMBIE));
        state.opponentAttacked(ZOMBIE);
        assertEquals(CombatState.Clean.CLEAN, state.cleanOf(ZOMBIE), "the same mob attacks again: a new fight");
    }

    @Test
    void healthLostBeforeTheFightDoesNotCount() {
        state.playerLostHealth();
        state.opponentAttacked(ZOMBIE);

        assertTrue(state.isCleanFight(ZOMBIE));
    }

    @Test
    void aFightThatEndedAndStartsAgainIsANewFight() {
        state.opponentAttacked(ZOMBIE);
        state.playerLostHealth();
        tick(MEMORY + 1);
        assertFalse(state.isFighting(ZOMBIE));
        assertFalse(state.isCleanFight(ZOMBIE), "no fight, so no clean fight");

        state.opponentAttacked(ZOMBIE);

        assertTrue(state.isCleanFight(ZOMBIE));
    }

    @Test
    void theDeathOfTheMobAndClearForgetTheMark() {
        state.opponentAttacked(ZOMBIE);
        state.playerLostHealth();
        state.opponentDied(ZOMBIE, LINGER);
        state.opponentAttacked(ZOMBIE);
        assertTrue(state.isCleanFight(ZOMBIE), "the same id in a new fight starts clean");

        state.playerLostHealth();
        state.cleanFightsStartOver();
        state.clear();
        state.opponentAttacked(ZOMBIE);
        assertTrue(state.isCleanFight(ZOMBIE));
    }

    @Test
    void clearEndsEveryFight() {
        state.opponentAttacked(ZOMBIE);
        state.opponentAttacked(SKELETON);
        state.clear();
        assertFalse(state.inCombat());
        assertFalse(tick());

        // The time after a kill ends too, even with a mob still coming.
        state.opponentAttacked(ZOMBIE);
        state.opponentDied(ZOMBIE, LINGER);
        threat = true;
        state.clear();
        assertFalse(state.inCombat());
        assertFalse(tick());
    }

    @Test
    void oneMinuteOfFightingIsCountedAsOneMinute() {
        // What the tracker does with the answer: one tick of combat time for each tick in an open fight.
        int combatTicks = 0;
        for (int tick = 0; tick < 1200; tick++) {
            if (tick % 20 == 0) {
                // The zombie lands a hit once a second.
                state.opponentAttacked(ZOMBIE);
            }
            tick();
            if (state.inOpenFight()) {
                combatTicks++;
            }
        }
        assertEquals(1200, combatTicks);
    }

    @Test
    void aFightThePlayerOpenedInDebugModeEndsWithDebugModeAndARealOneDoesNot() {
        state.opensInDebugMode(ZOMBIE);
        state.opponentAttacked(SKELETON);
        state.opensInDebugMode(SKELETON);
        assertTrue(state.isFighting(ZOMBIE) && state.isCleanFight(ZOMBIE));
        assertFalse(state.isRealFight(ZOMBIE));
        assertTrue(state.isRealFight(SKELETON), "a hit back does not change who began");

        state.endFightsOfDebugMode();
        assertFalse(state.isFighting(ZOMBIE));
        assertTrue(state.isFighting(SKELETON));
    }

    @Test
    void aMobThatAttacksAfterThePlayersHitIsInARealFight() {
        state.opensInDebugMode(ZOMBIE);
        state.playerLostHealth();
        state.cleanFightsStartOver();
        state.opponentAttacked(ZOMBIE);
        assertTrue(state.isCleanFight(ZOMBIE), "debug mode is stricter than ordinary play, where the fight begins now");
        state.endFightsOfDebugMode();
        assertTrue(state.isRealFight(ZOMBIE));

        // Nothing of a fight that is over is remembered: the same mob begins the next one.
        state.opensInDebugMode(SKELETON);
        state.opponentDied(SKELETON, 0);
        state.opponentAttacked(SKELETON);
        assertTrue(state.isRealFight(SKELETON));
    }
}
