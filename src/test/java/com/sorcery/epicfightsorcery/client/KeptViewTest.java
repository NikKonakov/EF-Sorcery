package com.sorcery.epicfightsorcery.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.ui.HudSpots;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.CameraType;
import org.junit.jupiter.api.Test;

/** The view kept between sessions: its words in the file of the screen's places, and when it is given back. */
class KeptViewTest {

    @Test
    void everyViewComesBackFromItsWord() {
        for (KeptView view : KeptView.values()) {
            assertEquals(view, KeptView.ofWord(view.word()));
            assertEquals(view, KeptView.ofName(view.name()));
        }
    }

    @Test
    void theNamesAreTheGamesOwn() {
        // ShoulderCamera finds the game's view by these names.
        assertEquals(Stream.of(CameraType.values()).map(CameraType::name).collect(Collectors.toSet()), Stream.of(KeptView.values()).map(KeptView::name).collect(Collectors.toSet()));
    }

    @Test
    void aWordNobodyKnowsIsNoView() {
        assertNull(KeptView.ofWord(null));
        assertNull(KeptView.ofWord(""));
        assertNull(KeptView.ofWord("over_the_shoulder"));
        assertNull(KeptView.ofName("FOURTH_PERSON"));
    }

    @Test
    void theViewAndTheBodySurviveTheFile() {
        Map<String, String> looks = new LinkedHashMap<>();
        looks.put(KeptView.VIEW_ID, KeptView.THIRD_PERSON_BACK.word());
        looks.put(KeptView.BODY_ID, KeptView.bodyWord(false));
        looks.put("bars", "gate_round");
        String text = HudSpots.write(Map.of(), Map.of(), Set.of(), Set.of(), Set.of(), Set.of(), looks);
        Map<String, String> read = HudSpots.parseLooks(text);
        assertEquals(KeptView.THIRD_PERSON_BACK, KeptView.ofWord(read.get(KeptView.VIEW_ID)));
        assertFalse(KeptView.bodyFollows(read.get(KeptView.BODY_ID)));
        assertEquals("gate_round", read.get("bars"));
    }

    @Test
    void aFileWithoutTheLinesLeavesTheGameAsItIs() {
        Map<String, String> read = HudSpots.parseLooks(HudSpots.write(Map.of(), Map.of(), Set.of(), Set.of(), Set.of(), Set.of(), Map.of("bars", "plain")));
        assertNull(KeptView.toGiveBack(KeptView.ofWord(read.get(KeptView.VIEW_ID)), KeptView.FIRST_PERSON, false));
        assertTrue(KeptView.bodyFollows(read.get(KeptView.BODY_ID)));
        assertNull(KeptView.bodyWord(true));
    }

    @Test
    void theKeptViewIsGivenBackOnlyWhenItDiffers() {
        assertEquals(KeptView.THIRD_PERSON_BACK, KeptView.toGiveBack(KeptView.THIRD_PERSON_BACK, KeptView.FIRST_PERSON, false));
        assertNull(KeptView.toGiveBack(KeptView.THIRD_PERSON_BACK, KeptView.THIRD_PERSON_BACK, false));
        assertEquals(KeptView.FIRST_PERSON, KeptView.toGiveBack(KeptView.FIRST_PERSON, KeptView.THIRD_PERSON_FRONT, false));
    }

    @Test
    void withEpicFightsOwnSwitchingNothingIsGivenBack() {
        assertNull(KeptView.toGiveBack(KeptView.THIRD_PERSON_BACK, KeptView.FIRST_PERSON, true));
    }
}
