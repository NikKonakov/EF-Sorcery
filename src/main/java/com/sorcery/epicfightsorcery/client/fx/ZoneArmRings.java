package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** The Zone as black rings that close round his arms, five on each. They go from the fists up: in a fight the fists are before him, and the last seconds must be
 * seen from behind too. */
final class ZoneArmRings implements ZoneShape {

    static final ZoneShape SHAPE = new ZoneArmRings();

    /** For each pair, the lowest second first: 0 at the shoulder, 1 at the elbow, 2 at the knuckles. */
    private static final double[] ALONG_THE_ARM = {0.30, 0.66, 1.02, 1.36, 1.70};
    /** An arm is a quarter of a block thick, so its edges are 0.17 from its middle; a sleeve of armor lies a little farther out. */
    static final double RADIUS = 0.195;
    private static final double COMES_FROM = 0.30;
    private static final int CORNERS = 12;
    private static final double JAGGED = 0.018;
    /** A corner here and there stands out as a thorn. */
    private static final double THORN = 0.075;
    private static final double WIDE = 0.105;
    private static final double HEART = 0.52;

    private ZoneArmRings() {}

    @Override
    public List<Vec3> places(Body body, Piece piece) {
        Arm arm = body.arms().get(piece.which() % 2);
        double along = ALONG_THE_ARM[piece.pair()];
        boolean isForearm = along > 1.0;
        Vec3 from = isForearm ? arm.elbow() : arm.shoulder();
        Vec3 to = isForearm ? arm.hand() : arm.elbow();
        Vec3 way = to.subtract(from).normalize();
        Vec3 middle = from.lerp(to, isForearm ? along - 1.0 : along);
        Vec3 across = way.cross(body.backwards());
        across = (across.length() < 0.1 ? way.cross(body.upwards()) : across).normalize();
        Vec3 over = way.cross(across);
        // It comes from outside and closes round the arm. It fits the arm, so it takes no other size.
        double radius = RADIUS + COMES_FROM * Math.max(0.0, 1.0 - piece.grown());
        List<Vec3> places = new ArrayList<>();
        for (int i = 0; i <= CORNERS; i++) {
            int corner = i % CORNERS;
            double angle = 2.0 * Math.PI * corner / CORNERS;
            double out = radius + JAGGED * piece.jagged(corner) + (piece.jagged(30 + corner) > 0.68 ? THORN : 0.0);
            places.add(middle.add(across.scale(Math.cos(angle) * out)).add(over.scale(Math.sin(angle) * out)).add(way.scale(JAGGED * piece.jagged(60 + corner))));
        }
        return places;
    }

    @Override
    public void draw(Brush brush, List<Vec3> places, Piece piece) {
        double[] rim = new double[places.size()];
        double[] heart = new double[places.size()];
        for (int i = 0; i < places.size(); i++) {
            rim[i] = 1.0 + 0.25 * piece.jagged(90 + i % CORNERS);
            heart[i] = HEART;
        }
        ZoneShape.strips(brush, places, rim, heart, WIDE * (0.35 + 0.65 * piece.left()) * Math.min(1.0, piece.size()), piece.light());
    }
}
