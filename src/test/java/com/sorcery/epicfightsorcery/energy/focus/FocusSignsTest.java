package com.sorcery.epicfightsorcery.energy.focus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** What the player's own game keeps of the server's word about the Focus: the key, the mix, a doubled gain. */
class FocusSignsTest {

    @Test
    void nothingIsOnBeforeTheServerSpoke() {
        FocusSigns signs = new FocusSigns();
        assertFalse(signs.isKeyOn());
        assertFalse(signs.isMixing(0L));
        assertFalse(signs.isMixing(Long.MAX_VALUE));
        assertFalse(signs.isDoubledNews(0L));
    }

    @Test
    void theKeyIsWhatTheServerSaidLast() {
        FocusSigns signs = new FocusSigns();
        signs.told(true, 0, 0.0F, false, 1_000L);
        assertTrue(signs.isKeyOn());
        signs.told(false, 0, 0.0F, false, 1_050L);
        assertFalse(signs.isKeyOn(), "the press was used up or has gone out");
    }

    @Test
    void theMixRunsForTheTicksTheServerNamed() {
        FocusSigns signs = new FocusSigns();
        // 120 ticks are six seconds.
        signs.told(false, 120, 0.12F, true, 10_000L);
        assertTrue(signs.isMixing(10_000L));
        assertTrue(signs.isMixing(15_999L));
        assertFalse(signs.isMixing(16_000L), "six seconds later the edge no longer glows");
    }

    @Test
    void aLaterWordEndsTheMix() {
        FocusSigns signs = new FocusSigns();
        signs.told(false, 120, 0.12F, true, 10_000L);
        // The key went on a second later, and by then the mix was over on the server.
        signs.told(true, 0, 0.0F, false, 11_000L);
        assertFalse(signs.isMixing(11_000L));
    }

    @Test
    void onlyADoubledGainIsNewsForLonger() {
        FocusSigns signs = new FocusSigns();
        signs.told(false, 0, 0.06F, false, 5_000L);
        assertFalse(signs.isDoubledNews(5_000L), "a plain gain flashes by itself, as every growth of the Focus does");
        signs.told(false, 120, 0.12F, true, 6_000L);
        assertTrue(signs.isDoubledNews(6_000L));
        assertTrue(signs.isDoubledNews(6_000L + FocusSigns.DOUBLED_MILLIS - 1L));
        assertFalse(signs.isDoubledNews(6_000L + FocusSigns.DOUBLED_MILLIS));
    }

    @Test
    void aWordAboutTheKeyDoesNotEndTheNewsOfAGain() {
        FocusSigns signs = new FocusSigns();
        signs.told(false, 120, 0.12F, true, 6_000L);
        signs.told(true, 100, 0.0F, false, 6_100L);
        assertTrue(signs.isDoubledNews(6_200L));
        assertTrue(signs.isMixing(6_200L));
    }

    @Test
    void theRingIsWhiteForABlinkWhenTheKeyHasJustBeenTaken() {
        FocusSigns signs = new FocusSigns();
        assertEquals(FocusCue.NONE, signs.cue());
        assertFalse(signs.isCueFresh(0L));
        signs.toldCue(FocusCue.OPEN, 1_000L);
        assertEquals(FocusCue.OPEN, signs.cue());
        assertFalse(signs.isCueFresh(1_000L), "the open ring only waits");
        signs.toldCue(FocusCue.TAKEN, 1_400L);
        assertTrue(signs.isCueFresh(1_400L));
        signs.toldCue(FocusCue.TAKEN, 1_450L);
        assertTrue(signs.isCueFresh(1_499L), "the same word again does not begin the blink anew");
        assertFalse(signs.isCueFresh(1_500L), "two ticks later it has the blue of the Focus");
        assertFalse(signs.isCueFresh(1_399L), "a clock that was set back shows no blink for ever");
        signs.toldCue(FocusCue.NONE, 1_600L);
        assertEquals(FocusCue.NONE, signs.cue());
        assertFalse(signs.isCueFresh(1_600L));
    }

    @Test
    void aPressDuringAnOrdinarySpecialIsShownOnlyWhenItIsOver() {
        assertTrue(FocusSigns.showsKeyOn(true, false, false, false), "no special runs: the next blow gets the energy");
        assertFalse(FocusSigns.showsKeyOn(true, true, false, false), "the special asked when it began and takes nothing of this press");
        assertTrue(FocusSigns.showsKeyOn(true, true, true, false), "the Trickster's next leap opens with the key");
        assertFalse(FocusSigns.showsKeyOn(false, false, false, false));
        assertFalse(FocusSigns.showsKeyOn(false, true, true, true), "nothing is shown of a key that is not on");
    }

    @Test
    void aKeyThatWasOnBeforeTheSpecialStaysShown() {
        assertTrue(FocusSigns.showsKeyOn(true, true, false, true), "held, or the switch: nothing new was pressed, so nothing goes out");
        assertFalse(FocusSigns.showsKeyOn(false, true, false, true), "let go during the special, it goes out");
        assertFalse(FocusSigns.showsKeyOn(true, true, false, false), "and pressed again before the special is over, it waits for its end");
    }

    @Test
    void aClockThatWasSetBackShowsNoNewsForEver() {
        FocusSigns signs = new FocusSigns();
        signs.told(false, 0, 0.12F, true, 1_000_000L);
        assertFalse(signs.isDoubledNews(10L), "long before the gain there is no news of it");
    }

    @Test
    void whatWasMissingIsShownForAMoment() {
        FocusSigns signs = new FocusSigns();
        assertEquals(0.0F, signs.neededAMomentAgo(5_000L));
        signs.toldShort(0.67F, 0.335F, 5_000L);
        assertEquals(0.5F, signs.partThatWasThere(), 1.0e-4F);
        assertEquals(0.67F, signs.neededAMomentAgo(5_000L));
        assertEquals(0.5F, signs.secondsShort(5_500L), 1.0e-4F);
        assertEquals(0.0F, signs.neededAMomentAgo(5_000L + FocusSigns.SHORT_MILLIS));
        assertEquals(-1.0F, signs.secondsShort(5_000L + FocusSigns.SHORT_MILLIS));
    }
}
