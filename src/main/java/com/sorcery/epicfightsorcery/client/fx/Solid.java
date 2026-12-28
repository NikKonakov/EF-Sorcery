package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;

/**
 * A body with flat sides and no hollow in it, such as one box of a mob's model. It can be cut, and where it was cut it is closed again, so that
 * a piece of a mob is no empty shell.
 */
record Solid(List<Side> sides) {

    /** What is seen on a side: the mob's own skin, his inside, or the inside where he was torn apart. */
    enum Kind { SKIN, INSIDE, TORN }

    /** @param u in the mob's own picture, as are {@code v}. On a cut both are those of the middle of his skin */
    record Corner(Vec3 at, float u, float v) {}

    /** @param looks away from the body, one block long */
    record Side(Kind kind, Vec3 looks, List<Corner> corners) {}

    private static final int SIDES_OF_A_BOX = 6;
    private static final int CORNERS_OF_A_BOX = 8;
    private static final double TOUCHES = 1.0E-5;

    /**
     * The boxes of a model out of all its sides, in the order in which the game draws them: one box after the other, and a box has eight corners. One without
     * depth has only two sides, with the same four.
     */
    static List<Solid> of(List<Side> sides) {
        List<Solid> solids = new ArrayList<>();
        List<Side> box = new ArrayList<>();
        List<Vec3> corners = new ArrayList<>();
        for (Side side : sides) {
            List<Vec3> more = side.corners().stream().map(Corner::at).filter(at -> !isAmong(corners, at)).toList();
            if (box.size() == SIDES_OF_A_BOX || box.size() == 2 && corners.size() == CORNERS_OF_A_BOX / 2 || corners.size() + more.size() > CORNERS_OF_A_BOX) {
                solids.add(new Solid(List.copyOf(box)));
                box.clear();
                corners.clear();
                more = side.corners().stream().map(Corner::at).toList();
            }
            box.add(side);
            corners.addAll(more);
        }
        if (!box.isEmpty()) {
            solids.add(new Solid(List.copyOf(box)));
        }
        return solids;
    }

    private static boolean isAmong(List<Vec3> places, Vec3 at) {
        return places.stream().anyMatch(place -> place.distanceToSqr(at) < TOUCHES * TOUCHES);
    }

    /**
     * What lies on the near side of a plane.
     *
     * @param way  across the plane, one block long
     * @param far  how far along it the plane lies
     * @param kind what is seen on the cut
     * @return null when nothing does
     */
    @Nullable
    Solid upTo(Vec3 way, double far, Kind kind) {
        List<Side> left = new ArrayList<>();
        List<Vec3> cut = new ArrayList<>();
        for (Side side : sides) {
            List<Corner> corners = clip(side.corners(), way, far, cut);
            if (corners.size() >= 3) {
                left.add(new Side(side.kind(), side.looks(), corners));
            }
        }
        if (left.isEmpty()) {
            return null;
        }
        List<Vec3> round = inOrder(cut, way);
        if (round.size() >= 3) {
            Corner skin = middleOfTheSkin();
            left.add(new Side(kind, way, round.stream().map(at -> new Corner(at, skin.u(), skin.v())).toList()));
        }
        return new Solid(left);
    }

    private Corner middleOfTheSkin() {
        List<Corner> corners = sides.stream().filter(side -> side.kind() == Kind.SKIN).findFirst().orElse(sides.getFirst()).corners();
        return new Corner(corners.getFirst().at(), (float) corners.stream().mapToDouble(Corner::u).average().orElse(0.0), (float) corners.stream().mapToDouble(Corner::v).average().orElse(0.0));
    }

    /** The part of a flat side on the near side of a plane. @param cut gets the places where its edge goes through the plane */
    static List<Corner> clip(List<Corner> corners, Vec3 way, double far, List<Vec3> cut) {
        List<Corner> kept = new ArrayList<>();
        for (int i = 0; i < corners.size(); i++) {
            Corner from = corners.get(i);
            Corner to = corners.get((i + 1) % corners.size());
            double before = from.at().dot(way) - far;
            double after = to.at().dot(way) - far;
            if (before <= 0.0) {
                kept.add(from);
            }
            if (before <= 0.0 != after <= 0.0) {
                float share = (float) (before / (before - after));
                Corner between = new Corner(from.at().lerp(to.at(), share), from.u() + (to.u() - from.u()) * share, from.v() + (to.v() - from.v()) * share);
                kept.add(between);
                cut.add(between.at());
            }
        }
        return kept;
    }

    /** The corners of the cut, each once, against the clock for whoever looks at it from outside. */
    private static List<Vec3> inOrder(List<Vec3> places, Vec3 way) {
        List<Vec3> each = new ArrayList<>();
        for (Vec3 place : places) {
            if (!isAmong(each, place)) {
                each.add(place);
            }
        }
        if (each.size() < 3) {
            return List.of();
        }
        Vec3 middle = each.stream().reduce(Vec3.ZERO, Vec3::add).scale(1.0 / each.size());
        Vec3 x = each.getFirst().subtract(middle).normalize();
        Vec3 y = way.cross(x);
        each.sort(Comparator.comparingDouble(place -> Math.atan2(place.subtract(middle).dot(y), place.subtract(middle).dot(x))));
        return each;
    }
}
