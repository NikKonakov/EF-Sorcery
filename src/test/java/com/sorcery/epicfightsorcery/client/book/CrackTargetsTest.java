package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

import com.sorcery.epicfightsorcery.client.book.window.BlackCrack.End;
import com.sorcery.epicfightsorcery.client.book.window.BlackCrack.Kind;
import com.sorcery.epicfightsorcery.client.book.window.BlackCrack.Strike;
import com.sorcery.epicfightsorcery.client.book.window.WindowArea;

/** Lets hundreds of lightnings choose what they strike. */
class CrackTargetsTest {

    /** The steps in the window: the second is the "???" one, and the last stands close to it. */
    private static final int[] X = {60, 111, 200, 118};
    private static final int[] Y = {100, 193, 150, 140};
    private static final int NAMELESS = 1;

    /** The struck parts, without the step that a lightning only jumps on from. */
    private static List<End> ends(Strike strike) {
        return strike.second() == null ? List.of(strike.first())
                : strike.onwards() ? List.of(strike.second()) : List.of(strike.first(), strike.second());
    }

    @Test
    void itAlwaysBreaksOutOfTheNamelessStepAndStrikesOtherParts() {
        CrackTargets targets = new CrackTargets();
        Random random = new Random(3);
        List<End> before = List.of();
        int two = 0;
        for (int i = 0; i < 600; i++) {
            Strike strike = targets.next(X, Y, NAMELESS, random);
            assertEquals(X[NAMELESS], strike.x());
            assertEquals(Y[NAMELESS], strike.y());
            assertNotEquals(strike.first(), strike.second());
            for (End end : ends(strike)) {
                assertFalse(before.contains(end), end + " twice in a row");
                assertTrue(Math.hypot(end.x() - strike.x(), end.y() - strike.y()) > 40, "it is too short");
            }
            two += strike.second() == null ? 0 : 1;
            before = ends(strike);
        }
        assertTrue(two > 200 && two < 400, "struck two parts " + two + " times of 600");
    }

    @Test
    void everyPartGetsItsTurn() {
        CrackTargets targets = new CrackTargets();
        Random random = new Random(3);
        Set<End> struck = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            struck.addAll(ends(targets.next(X, Y, NAMELESS, random)));
        }
        for (End tab : CrackTargets.parts(random).subList(0, BookTab.COUNT + 1)) {
            assertTrue(struck.contains(tab), "the tab at " + tab.x() + " was never struck");
        }
        for (int beam : new int[] {WindowArea.LEFT, WindowArea.RIGHT}) {
            assertTrue(struck.stream().filter(end -> end.x() == beam).count() > 5, "always the same places on the beam at " + beam);
        }
        assertTrue(struck.contains(new End(X[0], Y[0], Kind.STEP)) && struck.contains(new End(X[2], Y[2], Kind.STEP)), "a step was never struck");
    }

    /** The places are inside the window's picture, so they are right at every size of the game's window. */
    @Test
    void thePartsAreInTheWindow() {
        Random random = new Random(9);
        for (int i = 0; i < 100; i++) {
            List<End> parts = CrackTargets.parts(random);
            for (End part : parts) {
                assertTrue(part.x() >= WindowArea.AIR && part.x() < WindowArea.WIDTH - WindowArea.AIR
                        && part.y() >= WindowArea.AIR && part.y() < WindowArea.HEIGHT - WindowArea.AIR, part + " is outside");
            }
            assertEquals(parts.size(), Set.copyOf(parts).size(), "two parts at one place");
        }
    }

    /** Only what is the frame's cracks: all but the four tabs, the eye, the book in the title and the steps. */
    @Test
    void theBeamsAndCornersArePartsOfTheFrame() {
        List<End> parts = CrackTargets.parts(new Random(9));
        List<End> whole = parts.stream().filter(part -> part.kind() != Kind.FRAME).toList();
        assertEquals(BookTab.COUNT + 2, whole.size());
        assertTrue(whole.containsAll(parts.subList(0, BookTab.COUNT)));
        for (End part : parts) {
            boolean onBeam = part.x() == WindowArea.LEFT || part.x() == WindowArea.RIGHT || part.y() == WindowArea.BOTTOM;
            assertTrue(!onBeam || part.kind() == Kind.FRAME, part + " does not crack");
        }
    }

    @Test
    void aBookWithOneStepIsStruckToo() {
        CrackTargets targets = new CrackTargets();
        for (int i = 0; i < 100; i++) {
            targets.next(X, Y, NAMELESS, new Random(i));
            Strike strike = targets.next(new int[] {111}, new int[] {193}, 0, new Random(i));
            assertEquals(111, strike.x());
            assertEquals(193, strike.y());
            assertFalse(ends(strike).isEmpty());
            // There is no other step to strike or to jump on from, so it has to be a part of the window.
            assertFalse(strike.onwards());
            assertTrue(ends(strike).stream().noneMatch(end -> end.kind() == Kind.STEP), "it struck a step that is not there: " + strike);
        }
    }
}
