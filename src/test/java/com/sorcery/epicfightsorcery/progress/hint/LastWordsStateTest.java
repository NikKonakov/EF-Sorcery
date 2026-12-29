package com.sorcery.epicfightsorcery.progress.hint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Plays kills and ticks: how rare the last words are, when they come and that no line repeats. */
class LastWordsStateTest {

    /** Lets time pass with no second impact on its way. @return the line that was said, or 0 */
    private static int listen(LastWordsState state, int ticks) {
        int said = 0;
        for (int tick = 0; tick < ticks; tick++) {
            int line = state.tick(false);
            if (line != 0) {
                assertEquals(0, said, "one kill, two lines");
                said = line;
            }
        }
        return said;
    }

    @Test
    void theDiceDecide() {
        LastWordsState state = new LastWordsState();
        state.killed(0.5, 0.5, 0);
        assertFalse(state.aboutToSpeak(), "a roll of exactly the chance is a miss, so chance 0 is never");
        state.killed(0.0, 0.0, 0);
        assertFalse(state.aboutToSpeak());
        state.killed(0.5, 0.4999, 0);
        assertTrue(state.aboutToSpeak());
        assertTrue(listen(state, 200) > 0);
    }

    /** A spawner: a Cursed mob dies every second for five hours, and the chance is as high as it can be. */
    @Test
    void afterALineNoneComesForTenMinutes() {
        LastWordsState state = new LastWordsState();
        long last = -1;
        int spoken = 0;
        for (long tick = 0; tick < 5L * 60 * 60 * 20; tick++) {
            if (tick % 20 == 0) {
                state.killed(1.0, 0.0, (int) tick);
            }
            if (state.tick(false) != 0) {
                assertTrue(last < 0 || tick - last >= LastWordsState.REST_TICKS, "only " + (tick - last) + " ticks after the last line");
                last = tick;
                spoken++;
            }
        }
        assertTrue(spoken >= 28 && spoken <= 30, spoken + " lines in five hours");
    }

    @Test
    void theLineComesAfterASilenceAndOnlyOnce() {
        LastWordsState state = new LastWordsState();
        state.killed(1.0, 0.0, 0);
        assertEquals(0, listen(state, LastWordsState.SILENCE_TICKS - 1));
        assertEquals(1, state.tick(false));
        assertEquals(LastWordsState.REST_TICKS, state.restLeft());
        assertEquals(0, listen(state, 200));
        assertEquals(LastWordsState.REST_TICKS - 200, state.restLeft());
    }

    @Test
    void itWaitsForASecondImpactAndLeavesItsLineStanding() {
        LastWordsState state = new LastWordsState();
        state.killed(1.0, 0.0, 0);
        for (int tick = 0; tick < 20; tick++) {
            assertEquals(0, state.tick(true));
        }
        assertEquals(0, listen(state, LastWordsState.SILENCE_TICKS - 1));
        assertEquals(1, state.tick(false));
    }

    @Test
    void aLineThatComesTooLateIsDroppedAndCostsNoRest() {
        LastWordsState state = new LastWordsState();
        state.killed(1.0, 0.0, 0);
        for (int tick = 0; tick <= LastWordsState.TOO_LATE_TICKS; tick++) {
            assertEquals(0, state.tick(true));
        }
        assertFalse(state.aboutToSpeak());
        assertEquals(0, state.restLeft());
    }

    @Test
    void theSameLineNeverComesTwiceInARowAndEveryLineComes() {
        LastWordsState state = new LastWordsState();
        state.setAlways(true);
        Random random = new Random(3);
        Set<Integer> heard = new HashSet<>();
        int last = 0;
        for (int kill = 0; kill < 300; kill++) {
            state.killed(0.0, 0.9, random.nextInt(1000));
            int line = listen(state, 100);
            assertTrue(line >= 1 && line <= LastWordsState.LINES, "the tester's switch makes every kill speak, but this was line " + line);
            assertNotEquals(last, line, "the same line twice in a row");
            heard.add(line);
            last = line;
        }
        assertEquals(LastWordsState.LINES, heard.size());
    }

    @Test
    void theVeryFirstLineMayBeAnyOfThem() {
        Set<Integer> heard = new HashSet<>();
        for (int pick = 0; pick < LastWordsState.LINES; pick++) {
            LastWordsState state = new LastWordsState();
            state.killed(1.0, 0.0, pick);
            heard.add(listen(state, 100));
        }
        assertEquals(Set.of(1, 2, 3), heard);
    }

    @Test
    void twoThatDieTogetherDoNotTalkOverEachOther() {
        LastWordsState state = new LastWordsState();
        state.setAlways(true);
        state.killed(1.0, 0.0, 0);
        state.tick(false);
        state.killed(1.0, 0.0, 1);
        assertEquals(1, listen(state, 200));
    }

    @Test
    void everyLineHasATextAndNoTextIsLeftOver() throws IOException {
        try (Reader reader = new InputStreamReader(
                LastWordsStateTest.class.getResourceAsStream("/assets/epicfight_sorcery/lang/en_us.json"), StandardCharsets.UTF_8)) {
            JsonObject lang = JsonParser.parseReader(reader).getAsJsonObject();
            for (int line = 1; line <= LastWordsState.LINES; line++) {
                assertTrue(lang.has("hint.epicfight_sorcery.last_words." + line), "no text for line " + line);
            }
            assertFalse(lang.has("hint.epicfight_sorcery.last_words." + (LastWordsState.LINES + 1)), "LastWordsState.LINES is too small");
        }
    }
}
