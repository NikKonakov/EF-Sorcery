package com.sorcery.epicfightsorcery.client.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ScreenSparkTest {

    private static final double SHORT = 0.05;
    private static final double LONG = 0.15;

    /** Each spark is heard a little higher than the one before, and the last one always the same, within what the game can play. */
    @Test
    void theTicksRiseTowardsTheBlowAndEndOnTheSameNote() {
        float last = ScreenSpark.plan(1, 0.30, SHORT).getFirst().pitch();
        for (int count = 1; count <= ScreenSpark.MOST; count++) {
            List<ScreenSpark> plan = ScreenSpark.plan(count, 0.30, SHORT);
            assertEquals(last, plan.getLast().pitch(), 1.0E-6F, count + " sparks: the last one");
            for (int i = 1; i < count; i++) {
                assertTrue(plan.get(i).pitch() > plan.get(i - 1).pitch(), count + " sparks: spark " + (i + 1) + " is not higher than the one before");
            }
            assertTrue(plan.getFirst().pitch() >= 1.0F && last <= 2.0F, "the game plays no pitch above 2");
        }
    }

    @Test
    void threeSparksComeFasterAndFasterAndEndWithTheBlow() {
        List<ScreenSpark> plan = ScreenSpark.plan(3, 0.30, SHORT);
        assertEquals(0.30, plan.get(0).before(), 1.0E-9);
        assertEquals(0.15, plan.get(1).before(), 0.005);
        assertEquals(SHORT, plan.get(2).before(), 1.0E-9, "the last one gives way to the blow");
    }

    @Test
    void anyNumberHasOneBrightPictureAndDarkBetween() {
        for (int count = 1; count <= ScreenSpark.MOST; count++) {
            for (double lead = 0.10; lead < 0.81; lead += 0.05) {
                List<ScreenSpark> plan = ScreenSpark.plan(count, lead, SHORT);
                assertEquals(count, plan.size());
                assertEquals(count == 1 ? 0 : 1, plan.stream().filter(ScreenSpark::isOnPaper).count());
                assertTrue(count == 1 || plan.getFirst().before() >= lead - 1.0E-9);
                for (int i = 1; i < count; i++) {
                    assertTrue(plan.get(i - 1).before() - plan.get(i).before() > SHORT + 0.02, count + " sparks, " + lead + " s: no dark after spark " + i);
                }
            }
        }
    }

    @Test
    void threeTimesAsLongTwoOfThemFit() {
        List<ScreenSpark> plan = ScreenSpark.plan(3, 0.30, LONG);
        assertEquals(2, plan.size());
        assertTrue(plan.get(0).isOnPaper(), "the first of the two is the bright one");
        assertEquals(0.35, plan.get(0).before(), 1.0E-9);
        assertEquals(LONG, plan.get(1).before(), 1.0E-9);
        assertTrue(plan.get(0).standsAt(0.21) && !plan.get(0).standsAt(0.19) && !plan.get(1).standsAt(0.19), "dark between them");
        assertTrue(plan.get(1).standsAt(0.001), "until the blow");
        assertEquals(3, ScreenSpark.plan(3, 0.30, 0.10).size());
    }

    /** What strikes before the server can know of an enemy would be lost. */
    @Test
    void atAnyLengthAllFitIntoTheTimeBeforeTheBlow() {
        for (double stands : new double[] {SHORT, 0.10, LONG}) {
            for (int count = 1; count <= ScreenSpark.MOST; count++) {
                for (double lead = 0.10; lead < 0.41; lead += 0.05) {
                    List<ScreenSpark> plan = ScreenSpark.plan(count, lead, stands);
                    assertTrue(plan.getFirst().before() <= ScreenSpark.EARLIEST + 1.0E-6, count + " sparks, each " + stands + " s: the first at " + plan.getFirst().before());
                    for (int i = 1; i < plan.size(); i++) {
                        assertTrue(plan.get(i - 1).before() - plan.get(i).before() > stands + 0.02, count + " sparks, each " + stands + " s: no dark after spark " + i);
                    }
                }
            }
        }
    }
}
