package com.sorcery.epicfightsorcery.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.sorcery.epicfightsorcery.client.ui.HudSpots;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The camera's place kept between sessions: its word in the file of the screen's places, and when it is given back. */
class KeptPlaceTest {

    /** The fewest steps behind that Epic Fight's file takes. */
    private static final int FILE_NEAREST = ShoulderView.behindSteps(ShoulderView.KEPT_FROM);

    @Test
    void everyPlaceComesBackFromItsWord() {
        for (KeptPlace place : new KeptPlace[] {new KeptPlace(3, 1, 4), new KeptPlace(-3, -2, 6), new KeptPlace(0, 0, 10), new KeptPlace(-10, 5, 3)}) {
            assertEquals(place, KeptPlace.ofWord(place.word()));
        }
        assertEquals("bm3_a1_z4", new KeptPlace(-3, 1, 4).word());
    }

    @Test
    void aWordNobodyCanReadIsNoPlace() {
        assertNull(KeptPlace.ofWord(null));
        assertNull(KeptPlace.ofWord(""));
        assertNull(KeptPlace.ofWord("close"));
        assertNull(KeptPlace.ofWord("b3_a1"));
        assertNull(KeptPlace.ofWord("b3_a1_z4_more"));
    }

    @Test
    void thePlaceSurvivesTheFile() {
        KeptPlace close = new KeptPlace(-3, 1, ShoulderView.behindSteps(ShoulderView.CLOSE.behind()));
        String text = HudSpots.write(Map.of(), Map.of(), Set.of(), Set.of(), Set.of(), Set.of(), Map.of(KeptPlace.ID, close.word(), "bars", "plain"));
        Map<String, String> read = HudSpots.parseLooks(text);
        assertEquals(close, KeptPlace.ofWord(read.get(KeptPlace.ID)));
        assertEquals("plain", read.get("bars"));
    }

    @Test
    void aCameraNearerThanEpicFightsFileTakesComesBackAfterARestart() {
        KeptPlace close = new KeptPlace(3, 1, 4);
        // What a restart leaves of it: the same steps beside and above, the distance at the file's nearest.
        KeptPlace afterARestart = new KeptPlace(3, 1, FILE_NEAREST);
        assertEquals(close, KeptPlace.toGiveBack(close, afterARestart, FILE_NEAREST));
    }

    @Test
    void whatEpicFightsFileHoldsIsLeftToIt() {
        KeptPlace far = new KeptPlace(3, 1, 8);
        assertNull(KeptPlace.toGiveBack(far, new KeptPlace(3, 1, 8), FILE_NEAREST));
        assertNull(KeptPlace.toGiveBack(far, new KeptPlace(3, 1, FILE_NEAREST), FILE_NEAREST), "he set it nearer on Epic Fight's screen while no world was open");
        assertNull(KeptPlace.toGiveBack(null, new KeptPlace(3, 1, FILE_NEAREST), FILE_NEAREST), "a file without the line");
    }

    @Test
    void aPlaceChangedOnEpicFightsOwnScreenStays() {
        KeptPlace close = new KeptPlace(3, 1, 4);
        assertNull(KeptPlace.toGiveBack(close, new KeptPlace(-3, 1, FILE_NEAREST), FILE_NEAREST), "the other shoulder");
        assertNull(KeptPlace.toGiveBack(close, new KeptPlace(3, 2, FILE_NEAREST), FILE_NEAREST), "higher");
        assertNull(KeptPlace.toGiveBack(close, new KeptPlace(3, 1, 8), FILE_NEAREST), "farther");
        assertNull(KeptPlace.toGiveBack(close, close, FILE_NEAREST), "the same session: nothing was cut");
    }
}
