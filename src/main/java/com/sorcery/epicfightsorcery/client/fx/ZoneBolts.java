package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** The Zone as frozen bolts that stand out of his back like wings. */
final class ZoneBolts implements ZoneShape {

    static final ZoneShape SHAPE = new ZoneBolts();

    /** For each pair, the lowest second first: how far from upright, in degrees, its length in blocks, and how far it leans backwards. */
    private static final double[] ANGLE = {63.0, 95.0, 42.0, 122.0, 22.0};
    private static final double[] LONG = {0.72, 0.56, 0.52, 0.44, 0.46};
    private static final double[] BACKWARDS = {0.24, 0.36, 0.30, 0.34, 0.26};
    /** The bends: how far along, and how far aside for each block of length. */
    private static final double[] ALONG = {0.0, 0.34, 0.56, 0.80, 1.0};
    private static final double[] ASIDE = {0.0, 0.1275, -0.1125, 0.0825, -0.015};
    private static final double[] EDGE = {2.0, 2.3, 2.0, 1.5, 0.0};
    private static final double[] HEART = {1.0, 1.35, 1.1, 0.75, 0.0};
    private static final double WIDE = 0.072;

    private ZoneBolts() {}

    @Override
    public List<Vec3> places(Body body, Piece piece) {
        int which = piece.which();
        int pair = piece.pair();
        double angle = Math.toRadians(ANGLE[pair]) + 0.03 * Math.sin(piece.seconds() * 2.1 + which);
        // Each of the ten is a little different, and always the same.
        double odd = 0.5 + 0.5 * Math.sin(which * 4.7 + 1.3);
        double share = piece.grown() * piece.size();
        double length = LONG[pair] * (0.88 + 0.24 * odd) * share;
        List<Vec3> places = new ArrayList<>();
        for (int i = 0; i < ALONG.length; i++) {
            double out = 0.15 + length * ALONG[i];
            double across = length * ASIDE[i] * (0.6 + 0.4 * (i % 2 == 0 ? odd : 1.0 - odd));
            places.add(body.at(piece.side() * (Math.sin(angle) * out + Math.cos(angle) * across), Math.cos(angle) * out - Math.sin(angle) * across, BACKWARDS[pair] * share * ALONG[i]));
        }
        return places;
    }

    @Override
    public void draw(Brush brush, List<Vec3> places, Piece piece) {
        // Its own second runs: it gets thin.
        ZoneShape.strips(brush, places, EDGE, HEART, WIDE * (0.45 + 0.55 * piece.left()) * piece.size(), piece.light());
    }
}
