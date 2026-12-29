package com.sorcery.epicfightsorcery.client.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.DoubleStream;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** What a move does to the floor: dust of a leap and of a blow, a groove. */
class FloorDustTest {

    private static List<Landing.Now> heights(double... over) {
        Landing landing = new Landing();
        return DoubleStream.of(over).mapToObj(landing::at).filter(now -> now != Landing.Now.NOTHING).toList();
    }

    @Test
    void aLeapTakesOffOnceAndComesDownOnce() {
        assertEquals(List.of(Landing.Now.TOOK_OFF, Landing.Now.CAME_DOWN), heights(0.0, 0.2, 0.5, 1.2, 0.6, 0.2, 0.0, 0.0));
    }

    @Test
    void aStairIsNoLeapAndAShortDipNoLanding() {
        assertEquals(List.of(), heights(0.0, 0.3, 0.0, 0.3, 0.0));
        assertEquals(List.of(Landing.Now.TOOK_OFF), heights(0.0, 0.5, 0.2, 0.5));
        assertEquals(List.of(Landing.Now.TOOK_OFF, Landing.Now.CAME_DOWN), heights(1.0, 0.0), "one who is in the air already");
    }

    private static List<PressedRing.Piece> ring(double reach, PressedRing.GroundAt grounds) {
        return PressedRing.pieces(reach, RandomSource.create(5L), grounds);
    }

    @Test
    void thePressedDustGoesAllRoundAndStaysLow() {
        for (double reach : new double[] {0.6, 1.4, 3.0, 8.0}) {
            List<PressedRing.Piece> pieces = ring(reach, out -> new PressedRing.Ground(0x808080, 0));
            double covered = pieces.stream().mapToDouble(PressedRing.Piece::part).sum();
            assertTrue(covered > Math.PI && covered < 2.4 * Math.PI, "a broken ring: " + covered);
            for (PressedRing.Piece piece : pieces) {
                assertEquals(1.0, piece.out().length(), 1.0E-6);
                assertTrue(piece.high() < 0.5, "no higher than a knee: " + piece.high());
                assertTrue(piece.far() <= 1.1001);
            }
        }
    }

    @Test
    void thereIsNoDustWhereThereIsNoFloor() {
        List<PressedRing.Piece> pieces = ring(1.4, out -> out.x > 0.0 ? new PressedRing.Ground(0x808080, 7) : null);
        assertFalse(pieces.isEmpty());
        assertTrue(pieces.stream().allMatch(piece -> piece.out().x > 0.0 && piece.light() == 7));
    }

    @Test
    void aGrooveIsAsLongAsTheWayOfTheFoot() {
        Furrow.Groove groove = new Furrow.Groove(0);
        double longer = 0.0;
        for (int i = 0; i <= 40; i++) {
            longer += groove.goesOn(new Vec3(0.0, 0.0, i * 0.05), 0x808080, 0, i * 0.02);
        }
        assertEquals(2.0, longer, 0.15);
    }

    @Test
    void aFootThatWasInTheAirOrWasMovedLeavesNoLineBetween() {
        Furrow.Groove groove = new Furrow.Groove(0);
        groove.goesOn(Vec3.ZERO, 0x808080, 0, 0.0);
        groove.breaksOff();
        assertEquals(0.0, groove.goesOn(new Vec3(0.0, 0.0, 1.0), 0x808080, 0, 0.1), "he stepped over it");
        assertEquals(0.0, groove.goesOn(new Vec3(0.0, 0.0, 9.0), 0x808080, 0, 0.2), "he was moved");
        assertEquals(0.5, groove.goesOn(new Vec3(0.0, 0.0, 9.5), 0x808080, 0, 0.3), 1.0E-9);
    }
}
