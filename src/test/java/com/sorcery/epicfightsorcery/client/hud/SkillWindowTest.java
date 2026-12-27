package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.sorcery.epicfightsorcery.client.hud.SkillWindow.State;
import org.junit.jupiter.api.Test;

/** One window of the row of energy skills: what it says from frame to frame, and the number over it. */
class SkillWindowTest {

    private static final float NEAR = 0.001F;
    /** As the list of rests says "nothing rests": a rest that lies far behind. */
    private static final long NEVER = Long.MIN_VALUE / 2;

    @Test
    void aSkillThatDoesNotRestIsReadyOrNotPossible() {
        SkillWindow.Clock clock = new SkillWindow.Clock();
        assertEquals(State.READY, clock.seen(100, NEVER, NEVER, true).state());
        assertEquals(State.NOT_POSSIBLE, clock.seen(101, NEVER, NEVER, false).state(), "too little energy, or not his");
        assertEquals(State.READY, clock.seen(102, 20, 60, true).state(), "a rest that is long over");
    }

    @Test
    void whileItRestsTheShadeSinksFromTheWholeWindowToNothing() {
        SkillWindow.Clock clock = new SkillWindow.Clock();
        SkillWindow first = clock.seen(100, 100, 260, true);
        assertEquals(State.RESTS, first.state());
        assertEquals(1.0F, first.shade(), NEAR, "the rest has just begun");
        assertEquals(160L, first.left());
        assertEquals(0.5F, clock.seen(180, 100, 260, true).shade(), NEAR);
        assertEquals(0.25F, clock.seen(220, 100, 260, true).shade(), NEAR);
    }

    @Test
    void aRestIsShownAlsoWhileTheEnergyIsTooLittle() {
        SkillWindow.Clock clock = new SkillWindow.Clock();
        assertEquals(State.RESTS, clock.seen(100, 90, 160, false).state(), "the seconds are what he asked to see");
    }

    @Test
    void aRestThatBeginsLaterOrHasNoLengthIsAWholeShade() {
        SkillWindow.Clock clock = new SkillWindow.Clock();
        assertEquals(1.0F, clock.seen(100, 120, 200, true).shade(), NEAR, "the move before it still runs");
        assertEquals(1.0F, clock.seen(100, 200, 200, true).shade(), NEAR);
    }

    @Test
    void whenTheRestIsOverItIsPaleForAMomentAndThenReady() {
        SkillWindow.Clock clock = new SkillWindow.Clock();
        clock.seen(100, 50, 102, true);
        assertEquals(State.BACK, clock.seen(102, 50, 102, true).state());
        assertEquals(State.BACK, clock.seen(102 + SkillWindow.FLASH - 1, 50, 102, true).state());
        assertEquals(State.READY, clock.seen(102 + SkillWindow.FLASH, 50, 102, true).state());
    }

    @Test
    void aRestThatATesterEndsIsPaleForAMomentToo() {
        SkillWindow.Clock clock = new SkillWindow.Clock();
        clock.seen(100, 50, 700, true);
        assertEquals(State.BACK, clock.seen(101, NEVER, NEVER, true).state(), "\"No cooldowns\" was switched on: the list says nothing rests");
        assertEquals(State.READY, clock.seen(101 + SkillWindow.FLASH, NEVER, NEVER, true).state());
    }

    @Test
    void afterTheFlashASkillWithTooLittleEnergyIsGray() {
        SkillWindow.Clock clock = new SkillWindow.Clock();
        clock.seen(100, 50, 102, false);
        assertEquals(State.BACK, clock.seen(102, 50, 102, false).state());
        assertEquals(State.NOT_POSSIBLE, clock.seen(102 + SkillWindow.FLASH, 50, 102, false).state());
    }

    @Test
    void aClockThatWentBackShowsNoFlash() {
        SkillWindow.Clock clock = new SkillWindow.Clock();
        clock.seen(5000, 4000, 5002, true);
        clock.seen(5002, 4000, 5002, true);
        assertEquals(State.READY, clock.seen(40, NEVER, NEVER, true).state(), "another world, with an earlier game time");
    }

    @Test
    void theNumberIsWholeSecondsAndNeverZeroWhileItRests() {
        assertEquals("1", SkillWindow.number(1));
        assertEquals("1", SkillWindow.number(20));
        assertEquals("2", SkillWindow.number(21));
        assertEquals("8", SkillWindow.number(160));
        assertEquals("30", SkillWindow.number(600));
        assertEquals("99", SkillWindow.number(1980));
    }

    @Test
    void aRestTooLongForTwoDigitsIsSaidInMinutes() {
        assertEquals("2m", SkillWindow.number(2400), "borrowed time's two minutes");
        assertEquals("2m", SkillWindow.number(1981), "a hundred seconds are within two minutes");
        assertEquals("3m", SkillWindow.number(2401), "minutes are rounded up, as the seconds are");
    }
}
