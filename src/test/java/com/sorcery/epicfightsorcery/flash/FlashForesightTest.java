package com.sorcery.epicfightsorcery.flash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void theFeetStandUntilTheBlowHasPassedAndNeverForLong() {
        assertEquals(8, FlashForesight.ticks(0.4F));
        assertEquals(1, FlashForesight.ticks(0.0F));
        assertEquals(11, FlashForesight.holdTicks(0.4F, 0.1F));
        assertTrue(FlashForesight.holdTicks(0.3F, 0.1F) > FlashForesight.ticks(0.3F));
        assertEquals(FlashForesight.LONGEST_HOLD, FlashForesight.holdTicks(0.4F, 5.0F));
    }
}
