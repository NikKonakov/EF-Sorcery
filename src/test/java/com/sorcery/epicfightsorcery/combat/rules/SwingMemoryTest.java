package com.sorcery.epicfightsorcery.combat.rules;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Once per swing, and outside battle mode once per tick. */
class SwingMemoryTest {

    private static final boolean SWINGS = true;
    private static final boolean STANDS = false;

    private final SwingMemory memory = new SwingMemory();

    @Test
    void nothingHasHappenedAtFirst() {
        assertFalse(memory.isDone(0L, SWINGS));
        assertFalse(memory.wasDoneAt(Long.MIN_VALUE), "\"never\" is no moment");
    }

    @Test
    void aSwingThatMeetsTheSecondOneLaterCountsOnce() {
        memory.done(100L, SWINGS);
        assertTrue(memory.isDone(100L, SWINGS));
        assertTrue(memory.isDone(103L, SWINGS));
        memory.fromTheNextTickOn();
        assertFalse(memory.isDone(104L, SWINGS), "the next swing is a new one");
    }

    @Test
    void whoeverStandsStillAgainIsInNoSwing() {
        memory.done(100L, SWINGS);
        assertFalse(memory.isDone(103L, STANDS));
    }

    @Test
    void outsideBattleModeOnlyTheTickCounts() {
        memory.done(100L, STANDS);
        assertTrue(memory.isDone(100L, STANDS), "two enemies of one tick are one blow");
        assertFalse(memory.isDone(101L, STANDS));
        assertFalse(memory.isDone(101L, SWINGS), "a swing that begins later has nothing to do with it");
    }

    @Test
    void whatIsTakenBackIsFreeFromTheNextTickOn() {
        memory.done(100L, SWINGS);
        memory.fromTheNextTickOn();
        assertTrue(memory.isDone(100L, SWINGS), "in this tick it is still the same blow");
        assertFalse(memory.isDone(101L, SWINGS), "the enemy the swing meets now may have it");
    }

    @Test
    void theSwingAloneSaysNothingAboutTheTick() {
        memory.done(100L, STANDS);
        assertFalse(memory.isDoneInSwing(STANDS));
        memory.done(100L, SWINGS);
        assertTrue(memory.isDoneInSwing(SWINGS));
        memory.fromTheNextTickOn();
        assertFalse(memory.isDoneInSwing(SWINGS));
    }

    @Test
    void theMomentIsTheLastOne() {
        memory.done(100L, SWINGS);
        memory.done(140L, STANDS);
        assertTrue(memory.wasDoneAt(140L));
        assertFalse(memory.wasDoneAt(100L));
    }
}
