package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The question marks are alive: each one hops and leans, and never together with another. */
class MarkMotionTest {

    private static final int FRAME = 16;
    private static final int TEN_SECONDS = 10_000;

    @Test
    void everyMarkHopsAndLeansToBothSides() {
        for (int mark = 0; mark < MarkMotion.DIFFERENT_MARKS; mark++) {
            float highest = 0.0F;
            float left = 0.0F;
            float right = 0.0F;
            for (int time = 0; time < TEN_SECONDS; time += FRAME) {
                MarkMotion motion = MarkMotion.at(mark, time);
                highest = Math.max(highest, motion.lift());
                left = Math.min(left, motion.tilt());
                right = Math.max(right, motion.tilt());
            }
            assertTrue(highest > 1.5F && highest <= 4.0F, "mark " + mark + " hops " + highest + " pixels");
            assertTrue(left < -10.0F && right > 10.0F, "mark " + mark + " leans from " + left + " to " + right);
        }
    }

    @Test
    void noTwoMarksMoveInStep() {
        for (int a = 0; a < MarkMotion.DIFFERENT_MARKS; a++) {
            for (int b = a + 1; b < MarkMotion.DIFFERENT_MARKS; b++) {
                // In step would mean: whenever one is in the air, so is the other.
                int apart = 0;
                int inTheAir = 0;
                for (int time = 0; time < TEN_SECONDS; time += FRAME) {
                    boolean first = MarkMotion.at(a, time).lift() > 0.0F;
                    boolean second = MarkMotion.at(b, time).lift() > 0.0F;
                    if (first || second) {
                        inTheAir++;
                        if (first != second) {
                            apart++;
                        }
                    }
                }
                assertTrue(apart * 3 > inTheAir, "marks " + a + " and " + b + " hop together too often");
            }
        }
    }

    @Test
    void theMovementHasNoJumps() {
        for (int mark = 0; mark < MarkMotion.DIFFERENT_MARKS; mark++) {
            MarkMotion before = MarkMotion.at(mark, 0);
            for (int time = 1; time < TEN_SECONDS; time++) {
                MarkMotion now = MarkMotion.at(mark, time);
                assertTrue(Math.abs(now.lift() - before.lift()) < 0.1F, "mark " + mark + " jerks at " + time);
                assertTrue(Math.abs(now.tilt() - before.tilt()) < 1.0F, "mark " + mark + " snaps at " + time);
                before = now;
            }
        }
    }

    @Test
    void theirVioletBelongsToThemAlone() throws IllegalAccessException {
        for (var field : BookColors.class.getDeclaredFields()) {
            if (field.getType() == int.class && !field.getName().equals("MARK")) {
                assertTrue(field.getInt(null) != BookColors.MARK, field.getName() + " has the colour of the marks");
            }
        }
        for (var grade : com.sorcery.epicfightsorcery.progress.book.StatGrade.values()) {
            assertTrue(grade.color() != BookColors.MARK, grade + " has the colour of the marks");
        }
        assertEquals(0xFF, BookColors.MARK >>> 24, "the marks are not see-through");
    }
}
