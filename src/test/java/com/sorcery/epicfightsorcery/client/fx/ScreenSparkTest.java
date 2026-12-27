package com.sorcery.epicfightsorcery.client.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ScreenSparkTest {

    @Test
    void threeSparksComeFasterAndFasterAndEndWithTheBlow() {
        List<ScreenSpark> plan = ScreenSpark.plan(3, 0.30);
        assertEquals(0.30, plan.get(0).before(), 1.0E-9);
        assertEquals(0.15, plan.get(1).before(), 0.005);
        assertEquals(ScreenSpark.STANDS, plan.get(2).before(), 1.0E-9, "the last one gives way to the blow");
    }

    @Test
    void anyNumberHasOneBrightPictureAndDarkBetween() {
        for (int count = 1; count <= ScreenSpark.MOST; count++) {
            for (double lead = 0.10; lead < 0.81; lead += 0.05) {
                List<ScreenSpark> plan = ScreenSpark.plan(count, lead);
                assertEquals(count, plan.size());
                assertEquals(count == 1 ? 0 : 1, plan.stream().filter(ScreenSpark::isOnPaper).count());
                assertTrue(count == 1 || plan.getFirst().before() >= lead - 1.0E-9);
                for (int i = 1; i < count; i++) {
                    assertTrue(plan.get(i - 1).before() - plan.get(i).before() > ScreenSpark.STANDS + 0.02, count + " sparks, " + lead + " s: no dark after spark " + i);
                }
            }
        }
    }
}
