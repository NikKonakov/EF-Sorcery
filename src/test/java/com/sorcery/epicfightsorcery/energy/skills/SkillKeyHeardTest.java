package com.sorcery.epicfightsorcery.energy.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.sorcery.epicfightsorcery.energy.skills.SkillKeyHeard.Says;
import org.junit.jupiter.api.Test;

class SkillKeyHeardTest {
    private static final long SHORTEST = 7;
    private static final long PAUSE = 10;
    private static final boolean KEY = true;
    private static final boolean SHOWN = true;

    private final SkillKeyHeard heard = new SkillKeyHeard();

    private Says at(long tick, boolean keyOn, boolean shown) {
        return heard.tick(keyOn, shown, tick, SHORTEST, PAUSE);
    }

    @Test
    void theEnergyIsHeardAsHisKeyLightsItAndAsHisKeyPutsItOut() {
        assertEquals(Says.NOTHING, at(0, !KEY, !SHOWN), "nothing is on");
        assertEquals(Says.NOTHING, at(1, KEY, !SHOWN), "the key is on, the server has not answered yet");
        assertEquals(Says.LIT, at(3, KEY, SHOWN));
        assertEquals(Says.NOTHING, at(4, KEY, SHOWN), "once, not in every tick it burns");
        assertEquals(Says.OUT, at(30, !KEY, SHOWN), "at once, before the server has taken it from his forearms");
        assertEquals(Says.NOTHING, at(32, !KEY, !SHOWN));
    }

    @Test
    void aKeyThatLightsNothingIsSilentAndSoIsEnergyThatComesLater() {
        at(0, !KEY, !SHOWN);
        at(1, KEY, !SHOWN);
        assertEquals(Says.NOTHING, at(1 + SkillKeyHeard.ANSWER_TICKS + 1, KEY, !SHOWN), "his bar holds the price of no skill");
        assertEquals(Says.NOTHING, at(60, KEY, SHOWN), "the bar has refilled under the held key: nobody switched it");
        assertEquals(Says.OUT, at(100, !KEY, SHOWN), "but he puts out what burns");
    }

    @Test
    void energyThatComesAndGoesUnderAHeldKeyDoesNotChatter() {
        at(0, !KEY, !SHOWN);
        at(1, KEY, !SHOWN);
        assertEquals(Says.LIT, at(3, KEY, SHOWN));
        for (long tick = 20; tick < 200; tick += 12) {
            assertEquals(Says.NOTHING, at(tick, KEY, !SHOWN), "a guard has emptied the bar");
            assertEquals(Says.NOTHING, at(tick + 6, KEY, SHOWN), "a hit has refilled it");
        }
        assertEquals(Says.NOTHING, at(300, KEY, !SHOWN));
        assertEquals(Says.NOTHING, at(320, !KEY, !SHOWN), "it had gone out before the key came up");
    }

    @Test
    void aShortPressIsOneSoundAndNotTwo() {
        at(0, !KEY, !SHOWN);
        at(1, KEY, !SHOWN);
        assertEquals(Says.LIT, at(3, KEY, SHOWN));
        assertEquals(Says.NOTHING, at(3 + SHORTEST - 1, !KEY, SHOWN), "lit too briefly for its end to be told");
        at(100, KEY, !SHOWN);
        at(102, KEY, SHOWN);
        assertEquals(Says.OUT, at(102 + SHORTEST, !KEY, SHOWN), "from this length on it is told");
    }

    @Test
    void aKeyThatIsHammeredDoesNotRattle() {
        at(0, !KEY, !SHOWN);
        at(1, KEY, !SHOWN);
        assertEquals(Says.LIT, at(2, KEY, SHOWN));
        at(4, !KEY, SHOWN);
        at(5, !KEY, !SHOWN);
        at(6, KEY, !SHOWN);
        assertEquals(Says.NOTHING, at(8, KEY, SHOWN), "lit again within the pause");
        assertEquals(Says.NOTHING, at(8 + SHORTEST - 1, !KEY, SHOWN), "and the time it burned counts from this lighting, heard or not");
        at(20, !KEY, !SHOWN);
        at(40, KEY, !SHOWN);
        assertEquals(Says.LIT, at(42, KEY, SHOWN));
        assertEquals(Says.OUT, at(60, !KEY, SHOWN));
        at(61, KEY, SHOWN);
        assertEquals(Says.NOTHING, at(69, !KEY, SHOWN), "out again within the pause");
    }

    @Test
    void whatIsOnAsHeComesIntoAWorldWasNotSwitchedJustNow() {
        assertEquals(Says.NOTHING, at(0, KEY, SHOWN));
        assertEquals(Says.NOTHING, at(1, KEY, SHOWN));
        assertEquals(Says.OUT, at(20, !KEY, SHOWN));
        at(60, KEY, !SHOWN);
        at(62, KEY, SHOWN);
        heard.forget();
        assertEquals(Says.NOTHING, at(0, KEY, SHOWN), "a new player object only looks");
        at(1, !KEY, SHOWN);
        at(2, !KEY, !SHOWN);
        at(3, KEY, !SHOWN);
        assertEquals(Says.LIT, at(4, KEY, SHOWN), "and the old pauses are forgotten with the old count");
    }

    @Test
    void withNoShortestTimeAndNoPauseEverySwitchIsHeard() {
        heard.tick(!KEY, !SHOWN, 0, 0, 0);
        heard.tick(KEY, !SHOWN, 1, 0, 0);
        assertEquals(Says.LIT, heard.tick(KEY, SHOWN, 2, 0, 0));
        assertEquals(Says.OUT, heard.tick(!KEY, SHOWN, 3, 0, 0));
        heard.tick(KEY, SHOWN, 4, 0, 0);
        assertEquals(Says.OUT, heard.tick(!KEY, SHOWN, 5, 0, 0));
    }

    /** The server may have taken it from his forearms in the very tick in which the key comes up. */
    @Test
    void energyThatIsGoneInTheTickOfTheKeyIsHeardGoingOut() {
        at(0, !KEY, !SHOWN);
        at(1, KEY, !SHOWN);
        assertEquals(Says.LIT, at(3, KEY, SHOWN));
        at(29, KEY, SHOWN);
        assertEquals(Says.OUT, at(30, !KEY, !SHOWN));
    }
}
