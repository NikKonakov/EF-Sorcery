package com.sorcery.epicfightsorcery.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.SpecialFrame.Piece;
import com.sorcery.epicfightsorcery.client.SpecialSeal.Bead;
import com.sorcery.epicfightsorcery.client.SpecialSeal.Ink;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The gauge of Black Flash on the slot, {@link SpecialSeal}, as numbers. */
class SpecialSealTest {

    private static final int SIZE = SpecialWindow.SIZE;

    @Test
    void theInkRisesFromTheLowerRimAsTheGaugeFills() {
        assertTrue(SpecialSeal.ring(Ink.NONE, false).isEmpty(), "an empty gauge leaves the slot as it is");
        int before = 0;
        for (double level : new double[] {0.1, 0.25, 0.5, 0.75, 1.0}) {
            List<Piece> ring = SpecialSeal.ring(new Ink(level, false), false);
            assertTrue(area(ring) > before, "at " + level + " more ink than before");
            before = area(ring);
            int surface = ring.stream().mapToInt(Piece::y).min().orElseThrow();
            assertEquals(SIZE * (1.0 - level), surface, 0.51, "the ink stands as high as the gauge is full");
            assertEquals(SIZE - 1, ring.stream().mapToInt(Piece::y).max().orElseThrow());
        }
    }

    @Test
    void theInkStaysInTheBorderAndOutOfTheBites() {
        for (boolean isBitten : new boolean[] {false, true}) {
            for (Piece piece : SpecialSeal.ring(new Ink(1.0, true), isBitten)) {
                for (int x = piece.x(); x < piece.x() + piece.width(); x++) {
                    int fromEdge = Math.min(Math.min(x, piece.y()), Math.min(SIZE - 1 - x, SIZE - 1 - piece.y()));
                    assertTrue(fromEdge >= 0 && fromEdge < SpecialWindow.ICON, "ink on the sign at " + x + ", " + piece.y());
                    assertFalse(isBitten && SpecialFrame.biteAt(x, piece.y()) == SpecialFrame.Bite.GONE, "ink in a hole at " + x + ", " + piece.y());
                }
            }
        }
    }

    @Test
    void aFullGaugeDoesNotLookLikeOneThatStillFills() {
        assertNotEquals(SpecialSeal.ring(new Ink(0.5, false), false), SpecialSeal.ring(new Ink(0.5, true), false));
        assertNotEquals(SpecialSeal.ring(new Ink(0.5, true), false), SpecialSeal.ring(new Ink(0.5, true), true));
    }

    @Test
    void theGlowLeavesTheHolesOpen() {
        assertTrue(area(SpecialSeal.glow(true)) < area(SpecialSeal.glow(false)));
        assertTrue(SpecialSeal.glow(true).stream().allMatch(piece -> SpecialFrame.biteAt(piece.x(), piece.y()) == SpecialFrame.Bite.WHOLE));
    }

    @Test
    void everyBegunQuarterOfTheFocusIsABead() {
        assertEquals(0, SpecialSeal.beadsFor(0.0F));
        assertEquals(1, SpecialSeal.beadsFor(0.25F));
        assertEquals(2, SpecialSeal.beadsFor(0.3F));
        assertEquals(4, SpecialSeal.beadsFor(1.0F));
        assertEquals(4, SpecialSeal.beadsFor(2.0F), "a row never grows past a whole Focus");
    }

    @Test
    void theBeadsHangInTheMiddleOverTheEnergyBarAndTellTheirThreeStatesApart() {
        for (int count = 1; count <= SpecialSeal.BEADS; count++) {
            List<Piece> beads = SpecialSeal.beads(count, Bead.ENOUGH);
            int left = beads.stream().mapToInt(Piece::x).min().orElseThrow();
            int right = beads.stream().mapToInt(piece -> piece.x() + piece.width()).max().orElseThrow();
            assertEquals(SIZE, left + right, "as far from the left as from the right");
            assertTrue(beads.stream().allMatch(piece -> piece.y() + piece.height() <= SIZE - 3), "the bar of the energy covers what is lower");
        }
        assertNotEquals(SpecialSeal.beads(2, Bead.ENOUGH), SpecialSeal.beads(2, Bead.TOO_LITTLE));
        assertNotEquals(SpecialSeal.beads(2, Bead.ENOUGH), SpecialSeal.beads(2, Bead.FREE));
    }

    private static int area(List<Piece> pieces) {
        return pieces.stream().mapToInt(piece -> piece.width() * piece.height()).sum();
    }
}
