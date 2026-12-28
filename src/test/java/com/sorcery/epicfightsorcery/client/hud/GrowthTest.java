package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The frame shows the player's steps, and says so for a moment when one is new. */
class GrowthTest {

    @Test
    void everyStepHasAFrameAndBlackFlashKeepsTheOneOfMastery() {
        assertEquals(Growth.STEPS, CeStep.values().length);
        for (StyleStep step : StyleStep.values()) {
            assertEquals(step == StyleStep.BLACK_FLASH ? Growth.stylePlace(StyleStep.MASTERY) : step.place(), Growth.stylePlace(step));
            assertTrue(Growth.stylePlace(step) < Growth.STEPS);
        }
    }

    @Test
    void theHighestOpenStepOfTheEnergyCounts() {
        assertEquals(0, Growth.energyPlace(Set.of()));
        assertEquals(0, Growth.energyPlace(Set.of(CeStep.REINFORCEMENT)));
        assertEquals(1, Growth.energyPlace(Set.of(CeStep.CE_GUARD, CeStep.REINFORCEMENT)));
        assertEquals(3, Growth.energyPlace(Set.of(CeStep.values())));
    }

    @Test
    void theFirstStepOneHearsOfIsNothingNew() {
        Growth.News news = new Growth.News();
        assertEquals(Growth.Rung.settled(0), news.update(Growth.News.UNKNOWN, 900L));
        assertEquals(Growth.Rung.settled(2), news.update(2, 1000L));
        assertEquals(1.0F, news.update(3, 1016L).news());
        // Another player object, as after a respawn: again nothing new.
        news.forget();
        assertEquals(Growth.Rung.settled(1), news.update(1, 1032L));
    }

    @Test
    void aNewStepLightsUpTheOldFrameAndTheNewOneComesOutOfTheLight() {
        for (int[] change : new int[][] {{1, 2}, {3, 0}}) {
            Growth.News news = new Growth.News();
            news.update(change[0], 1000L);
            float brightest = 0.0F;
            boolean changed = false;
            for (long millis = 1016L; millis <= 1016L + Growth.News.MILLIS; millis += 8L) {
                Growth.Rung rung = news.update(change[1], millis);
                if (!changed && rung.shown(false) == change[1]) {
                    changed = true;
                    assertTrue(brightest > 0.9F, "the change itself is hidden in the light");
                }
                assertEquals(changed ? change[1] : change[0], rung.shown(false));
                brightest = Math.max(brightest, rung.light(false));
                assertTrue(rung.light(false) >= 0.0F && rung.light(false) <= 1.0F);
            }
            assertTrue(changed);
            assertEquals(Growth.Rung.settled(change[1]), news.update(change[1], 1016L + Growth.News.MILLIS));
        }
    }

    @Test
    void aPlayerWhoWantsNoFlashesSeesTheNewFrameAtOnce() {
        Growth.Rung fresh = new Growth.Rung(2, 1, 1.0F);
        assertEquals(2, fresh.shown(true));
        assertEquals(0.0F, fresh.light(true));
    }
}
