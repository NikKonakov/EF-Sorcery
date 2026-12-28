package com.sorcery.epicfightsorcery.progress.book;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The stat circle of Divergent Fist and the letter scale, against design doc sections 7 and 8. */
class TechniqueStatsTest {

    @Test
    void divergentFistHasItsSevenLettersInOrder() {
        List<String> letters = new ArrayList<>();
        for (TechniqueStats.Stat stat : TechniqueStats.DIVERGENT_FIST) {
            letters.add(stat.grade().letter());
        }
        // Power, Speed, Range, Cost, Precision, Mastery, Potential.
        assertEquals(List.of("D", "C", "E", "B", "D", "A", "B"), letters);
    }

    @Test
    void divergentFistSpendsExactlyTheBudgetOf21Points() {
        assertEquals(21, TechniqueStats.totalPoints(TechniqueStats.DIVERGENT_FIST));
    }

    @Test
    void theLettersCostOneToSixPoints() {
        assertEquals(1, StatGrade.E.points());
        assertEquals(2, StatGrade.D.points());
        assertEquals(3, StatGrade.C.points());
        assertEquals(4, StatGrade.B.points());
        assertEquals(5, StatGrade.A.points());
        assertEquals(6, StatGrade.S.points());
        assertEquals(StatGrade.S.points(), StatGrade.MAX_POINTS);
    }

    @Test
    void infiniteIsFreeAndSitsOutsideTheRing() {
        assertEquals(0, StatGrade.INFINITE.points());
        assertEquals(StatGrade.MAX_POINTS + 1, StatGrade.INFINITE.ringPoints());
    }
}
