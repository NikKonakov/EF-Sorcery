package com.sorcery.epicfightsorcery.hint;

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

    /** Lets the silence pass. @return the line that was said, or 0 */
    private static int listen(LastWordsState state) {
        int said = 0;
        for (int tick = 0; tick < 200; tick++) {
            int line = state.tick();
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
        assertFalse(state.killed(0.1, 0.1, 0), "a roll of exactly the chance is a miss, so chance 0 is never");
        assertEquals(0, listen(state));
        assertTrue(state.killed(0.1, 0.0999, 0));
        assertTrue(listen(state) > 0);
    }

    @Test
    void chanceZeroIsNeverAndChanceOneStillLeavesTheSilentKills() {
        LastWordsState never = new LastWordsState();
        LastWordsState often = new LastWordsState();
        for (int kill = 0; kill < 40; kill++) {
            assertFalse(never.killed(0.0, 0.0, kill));
            boolean speaks = often.killed(1.0, 0.999, kill);
            assertEquals(kill % (LastWordsState.QUIET_KILLS + 1) == 0, speaks, "kill " + kill);
            listen(often);
        }
    }

    @Test
    void theLineComesAfterASilenceAndOnlyOnce() {
        LastWordsState state = new LastWordsState();
        state.killed(1.0, 0.0, 0);
        for (int tick = 1; tick < LastWordsState.SILENCE_TICKS; tick++) {
            assertEquals(0, state.tick(), "tick " + tick);
        }
        assertEquals(1, state.tick());
        assertEquals(0, listen(state));
    }

    @Test
    void theSameLineNeverComesTwiceInARowAndEveryLineComes() {
        LastWordsState state = new LastWordsState();
        state.setAlways(true);
        Random random = new Random(3);
        Set<Integer> heard = new HashSet<>();
        int last = 0;
        for (int kill = 0; kill < 300; kill++) {
            assertTrue(state.killed(0.0, 0.9, random.nextInt(1000)), "the tester's switch makes every kill speak");
            int line = listen(state);
            assertTrue(line >= 1 && line <= LastWordsState.LINES, "line " + line);
            assertNotEquals(last, line, "the same line twice in a row");
            heard.add(line);
            last = line;
        }
        assertEquals(LastWordsState.LINES, heard.size());
    }

    @Test
    void twoThatDieTogetherDoNotTalkOverEachOther() {
        LastWordsState state = new LastWordsState();
        state.setAlways(true);
        assertTrue(state.killed(1.0, 0.0, 0));
        state.tick();
        assertFalse(state.killed(1.0, 0.0, 1));
        assertEquals(1, listen(state));
    }

    @Test
    void aboutOneKillInThirteenSpeaksAtTheDefaultChance() {
        LastWordsState state = new LastWordsState();
        Random random = new Random(11);
        int spoken = 0;
        for (int kill = 0; kill < 20_000; kill++) {
            spoken += state.killed(0.1, random.nextDouble(), random.nextInt(1000)) ? 1 : 0;
            listen(state);
        }
        // One in ten of the kills that may speak, and three silent ones after each: 1 / (10 + 3).
        assertEquals(1.0 / 13.0, spoken / 20_000.0, 0.01);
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
