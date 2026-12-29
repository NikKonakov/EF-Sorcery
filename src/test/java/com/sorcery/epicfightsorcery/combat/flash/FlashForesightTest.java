package com.sorcery.epicfightsorcery.combat.flash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The look ahead before a Black Flash: early enough to be seen, late enough to be true. */
class FlashForesightTest {

    @Test
    void itAsksOnlyJustBeforeTheBlow() {
        assertFalse(FlashForesight.asks(1.0F), "in a long wind-up the enemy can still walk off");
        assertTrue(FlashForesight.asks(FlashForesight.EARLIEST));
        assertTrue(FlashForesight.asks(FlashForesight.LATEST));
        assertFalse(FlashForesight.asks(0.1F), "nobody would see anything any more");
        assertFalse(FlashForesight.asks(-0.1F), "the blow has gone past");
    }

    @Test
    void oneTickOfTheGameCannotPassItBy() {
        // Asked once a tick, it has to be asked in time wherever in a tick the blow lies.
        for (float seconds = 2.0F; seconds < 2.05F; seconds += 0.005F) {
            int asked = 0;
            for (float left = seconds; left > 0.0F; left -= 1.0F / FlashModel.TICKS) {
                asked += FlashForesight.asks(left) ? 1 : 0;
            }
            assertTrue(asked >= 3, "asked " + asked + " times");
        }
    }

    private static boolean isPromised(SpecialMove move, FightingStyle style, int lockTicksLeft) {
        return isPromised(move, style, lockTicksLeft, List.of());
    }

    private static boolean isPromised(SpecialMove move, FightingStyle style, int lockTicksLeft, List<SpecialHit> running) {
        return FlashForesight.isPromised(FlashView.of(1.0F, lockTicksLeft, 160, 1000L), 1000L, move, style, running, SpecialPhases::defaults);
    }

    @Test
    void onlyTheSpecialHeIsInWasPressedInTime() {
        List<SpecialHit> liver = SpecialMove.LIVER_BLOW.hits();
        assertTrue(isPromised(SpecialMove.LIVER_BLOW, FightingStyle.STEP_IN, 3, liver), "his fist is on its way");
        assertFalse(isPromised(SpecialMove.LIVER_BLOW, FightingStyle.STEP_IN, 3));
        assertFalse(isPromised(SpecialMove.FINAL_BLOW, FightingStyle.STEP_IN, 30, liver), "it would come after the gauge is over");
        assertTrue(isPromised(SpecialMove.FINAL_BLOW, FightingStyle.STEP_IN, 60, liver));
        assertFalse(isPromised(SpecialMove.LIVER_BLOW, FightingStyle.STEP_IN, 0, liver), "the gauge is over");
        assertTrue(isPromised(SpecialMove.CHASE_OFF, FightingStyle.FOLDING, 5, List.of(SpecialHit.CHASE_RUSH)), "the long rush he flipped off for");
    }

    @Test
    void theFrameStaysAwayWhenTheLockIsOverBeforeTheBlow() {
        assertTrue(isPromised(SpecialMove.FINAL_BLOW, FightingStyle.STEP_IN, 60));
        assertFalse(isPromised(SpecialMove.FINAL_BLOW, FightingStyle.STEP_IN, 40), "he winds up for two seconds");
        assertTrue(isPromised(SpecialMove.LIVER_BLOW, FightingStyle.STEP_IN, 40), "a quick one still comes in time");
        assertTrue(isPromised(SpecialMove.COUNTER_BARRAGE, FightingStyle.STEP_IN, 5), "here the enemy says when");
        assertFalse(isPromised(SpecialMove.COUNTER_BARRAGE, FightingStyle.STEP_IN, 0));
        assertFalse(isPromised(SpecialMove.KNEE_UP, FightingStyle.STEP_IN, 160), "never one");
    }

    @Test
    void theLastHitOfTheSeriesIsPromisedAsLongAsTheGaugeIsFull() {
        assertTrue(isPromised(null, FightingStyle.STEP_IN, 5), "it has no key of its own: the list has it beside the specials");
        assertFalse(isPromised(null, FightingStyle.STEP_IN, 0));
    }

    @Test
    void thePushOffIsPromisedForTheLongRushThatFollowsIt() {
        assertTrue(isPromised(SpecialMove.CHASE_OFF, FightingStyle.FOLDING, 60));
        // 0.30 + 0.08 seconds of the kick, 0.46 in the air, 0.80 + 0.16 of the rush: 36 ticks.
        assertTrue(isPromised(SpecialMove.CHASE_OFF, FightingStyle.FOLDING, 37));
        assertFalse(isPromised(SpecialMove.CHASE_OFF, FightingStyle.FOLDING, 35), "the flip and the rush take longer than the kick");
        assertFalse(isPromised(SpecialMove.CHASE_OFF, FightingStyle.STEP_IN, 160), "not his move");
    }

    @Test
    void theFeetStandUntilTheBlowHasPassedAndNeverForLong() {
        assertEquals(8, FlashForesight.ticks(0.4F));
        assertEquals(1, FlashForesight.ticks(0.0F));
        assertEquals(11, FlashForesight.holdTicks(0.4F, 0.1F));
        assertTrue(FlashForesight.holdTicks(0.3F, 0.1F) > FlashForesight.ticks(0.3F));
        assertEquals(FlashForesight.LONGEST_HOLD, FlashForesight.holdTicks(0.4F, 5.0F));
    }
}
