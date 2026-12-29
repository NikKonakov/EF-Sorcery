package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** The Zone as black balls on a ring behind his back. A ball that goes takes its part of the ring with it, so the ring empties from below. */
final class ZoneBalls implements ZoneShape {

    static final ZoneShape SHAPE = new ZoneBalls();

    private static final double RADIUS = 0.66;
    private static final double BEHIND = 0.20;
    private static final double HIGHER = 0.05;
    /** One tenth of the ring for each ball, and a small gap between two of them. */
    private static final double APART = Math.PI / 5.0;
    private static final double PART_OF_THE_RING = APART * 0.94;
    private static final int BENDS = 5;
    private static final double[] RING_RIM = {0.6, 1.0, 1.0, 1.0, 0.6};
    private static final double[] RING_HEART = {0.2, 0.55, 0.55, 0.55, 0.2};
    private static final double RING_WIDE = 0.066;
    private static final double BALL = 0.098;
    private static final double RIM = 0.026;
    private static final int CORNERS = 11;

    private ZoneBalls() {}

    @Override
    public List<Vec3> places(Body body, Piece piece) {
        // The last second is at the top, the next ones go down on both sides by turns.
        double middle = piece.which() % 2 == 0 ? -(piece.which() / 2) * APART : (piece.which() + 1) / 2 * APART;
        List<Vec3> places = new ArrayList<>();
        for (int i = 0; i < BENDS; i++) {
            double angle = middle + PART_OF_THE_RING * (i / (BENDS - 1.0) - 0.5);
            double radius = piece.size() * (RADIUS * piece.grown() + (i == BENDS / 2 ? 0.0 : 0.022 * piece.jagged(i)));
            places.add(body.at(Math.sin(angle) * radius, HIGHER + Math.cos(angle) * radius, BEHIND));
        }
        return places;
    }

    @Override
    public void draw(Brush brush, List<Vec3> places, Piece piece) {
        ZoneShape.strips(brush, places, RING_RIM, RING_HEART, RING_WIDE * piece.size(), piece.light());
        double radius = BALL * piece.size() * (0.5 + 0.5 * piece.left()) * Math.min(1.0, piece.grown());
        Vec3 middle = brush.nearer(places.get(BENDS / 2), 0.03);
        ball(brush, middle, radius + RIM * piece.size(), piece, 1.0, piece.light().rim());
        ball(brush, brush.nearer(middle, 0.01), radius, piece, 0.5, piece.light().heart());
        // The light on it, up and to the left.
        List<Vec3> glint = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            double angle = Math.toRadians(100.0 + 24.0 * i);
            glint.add(middle.add(brush.right().scale(Math.cos(angle) * radius * 0.66)).add(brush.up().scale(Math.sin(angle) * radius * 0.66)));
        }
        brush.strip(glint, new double[] {0.0, radius * 0.24, radius * 0.24, 0.0}, EffectColors.BLACK_FLASH.at(4), 0.03);
    }

    /** @param torn how uneven its edge is */
    private static void ball(Brush brush, Vec3 middle, double radius, Piece piece, double torn, int color) {
        List<Vec3> corners = new ArrayList<>();
        corners.add(middle);
        for (int i = 0; i <= CORNERS; i++) {
            int corner = i % CORNERS;
            double angle = 2.0 * Math.PI * corner / CORNERS;
            double out = radius * (1.0 + torn * (0.10 * piece.jagged(40 + corner) + (piece.jagged(60 + corner) > 0.72 ? 0.36 : 0.0)));
            corners.add(middle.add(brush.right().scale(Math.cos(angle) * out)).add(brush.up().scale(Math.sin(angle) * out)));
        }
        brush.flat(corners, color);
    }
}
