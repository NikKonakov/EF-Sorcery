package com.sorcery.epicfightsorcery.client.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.fx.Solid.Corner;
import com.sorcery.epicfightsorcery.client.fx.Solid.Kind;
import com.sorcery.epicfightsorcery.client.fx.Solid.Side;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** The boxes of a mob, cut: nothing of the body is lost, and no piece has a hole. */
class SolidTest {

    private static final double CLOSE = 1.0E-6;
    private static final Vec3 X = new Vec3(1.0, 0.0, 0.0);
    private static final Vec3 ASLANT = new Vec3(1.0, 2.0, -0.5).normalize();

    /** The six sides of a box, each against the clock for whoever looks at it from outside. */
    private static List<Side> box(Vec3 from, double wide, double high, double deep) {
        List<Side> sides = new ArrayList<>();
        Vec3[] edges = {new Vec3(wide, 0.0, 0.0), new Vec3(0.0, high, 0.0), new Vec3(0.0, 0.0, deep)};
        for (int i = 0; i < 3; i++) {
            Vec3 a = edges[(i + 1) % 3];
            Vec3 b = edges[(i + 2) % 3];
            Vec3 looks = edges[i].normalize();
            sides.add(side(looks, from.add(edges[i]), a, b));
            sides.add(side(looks.reverse(), from, b, a));
        }
        return sides;
    }

    private static Side side(Vec3 looks, Vec3 corner, Vec3 a, Vec3 b) {
        return new Side(Kind.SKIN, looks, List.of(new Corner(corner, 0.0F, 0.0F), new Corner(corner.add(a), 1.0F, 0.0F), new Corner(corner.add(a).add(b), 1.0F, 1.0F), new Corner(corner.add(b), 0.0F, 1.0F)));
    }

    /** Its area, along the way it looks by the order of its corners. */
    private static Vec3 area(Side side) {
        Vec3 area = Vec3.ZERO;
        List<Corner> corners = side.corners();
        for (int i = 1; i + 1 < corners.size(); i++) {
            area = area.add(corners.get(i).at().subtract(corners.getFirst().at()).cross(corners.get(i + 1).at().subtract(corners.getFirst().at())).scale(0.5));
        }
        return area;
    }

    private static double room(Solid solid) {
        return solid.sides().stream().mapToDouble(side -> area(side).dot(side.corners().getFirst().at()) / 3.0).sum();
    }

    private static void isWhole(Solid solid) {
        assertTrue(solid.sides().stream().map(SolidTest::area).reduce(Vec3.ZERO, Vec3::add).length() < CLOSE, "it has a hole");
        assertTrue(solid.sides().stream().allMatch(side -> area(side).normalize().dot(side.looks()) > 1.0 - CLOSE), "a side looks inwards");
    }

    @Test
    void bothPartsOfACutBodyAreClosedAndNothingIsLost() {
        Solid body = new Solid(box(new Vec3(-0.5, 0.0, -0.5), 1.0, 0.5, 1.0));
        assertEquals(0.5, room(body), CLOSE);
        for (Vec3 way : List.of(X, ASLANT)) {
            Solid near = body.upTo(way, 0.1, Kind.TORN);
            Solid far = body.upTo(way.reverse(), -0.1, Kind.TORN);
            assertNotNull(near);
            assertNotNull(far);
            isWhole(near);
            isWhole(far);
            assertEquals(0.5, room(near) + room(far), CLOSE);
            assertEquals(1, near.sides().stream().filter(side -> side.kind() == Kind.TORN).count());
        }
    }

    @Test
    void aPieceThatIsCutSeveralTimesIsStillClosed() {
        Solid piece = new Solid(box(Vec3.ZERO, 1.0, 1.0, 1.0)).upTo(X, 0.6, Kind.TORN);
        assertNotNull(piece);
        piece = piece.upTo(new Vec3(0.0, -1.0, 0.0), -0.3, Kind.INSIDE);
        assertNotNull(piece);
        piece = piece.upTo(new Vec3(0.0, 0.0, 1.0), 0.5, Kind.INSIDE);
        assertNotNull(piece);
        isWhole(piece);
        assertEquals(0.6 * 0.7 * 0.5, room(piece), CLOSE);
    }

    @Test
    void aPlaneBesideTheBodyLeavesAllOfItOrNothing() {
        Solid body = new Solid(box(Vec3.ZERO, 1.0, 1.0, 1.0));
        assertNull(body.upTo(X, -0.5, Kind.TORN));
        Solid all = body.upTo(X, 1.5, Kind.TORN);
        assertNotNull(all);
        assertEquals(body.sides(), all.sides());
        // Along a side of the body: that side is no cut.
        assertEquals(1.0, room(body.upTo(X, 1.0, Kind.TORN)), CLOSE);
    }

    @Test
    void thePictureIsCutWhereTheBodyIs() {
        Solid half = new Solid(box(Vec3.ZERO, 1.0, 1.0, 1.0)).upTo(new Vec3(0.0, 1.0, 0.0), 0.25, Kind.TORN);
        assertNotNull(half);
        // On the side that looks along x the picture goes from the bottom to the top.
        Side side = half.sides().stream().filter(one -> one.looks().x > 0.5).findFirst().orElseThrow();
        assertEquals(0.25, side.corners().stream().mapToDouble(Corner::u).max().orElseThrow(), CLOSE);
    }

    @Test
    void theBoxesOfAModelAreFoundInItsSides() {
        List<Side> sides = new ArrayList<>(box(Vec3.ZERO, 1.0, 1.0, 1.0));
        // It touches the first, as a neck does.
        sides.addAll(box(new Vec3(0.0, 1.0, 0.0), 1.0, 1.0, 1.0));
        // A wing without depth: what is left of its box are two sides in one place.
        List<Side> wing = box(new Vec3(5.0, 0.0, 0.0), 1.0, 1.0, 1.0);
        sides.add(wing.getFirst());
        sides.add(new Side(Kind.SKIN, X.reverse(), wing.getFirst().corners().reversed()));
        sides.addAll(box(new Vec3(9.0, 0.0, 0.0), 1.0, 1.0, 1.0));
        assertEquals(List.of(6, 6, 2, 6), Solid.of(sides).stream().map(solid -> solid.sides().size()).toList());
    }
}
