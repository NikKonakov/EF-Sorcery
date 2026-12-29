package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** The Zone as ragged black tails from his hips. The one whose second runs falls apart from its tip on. */
final class ZoneTails implements ZoneShape {

    static final ZoneShape SHAPE = new ZoneTails();

    /** From between his shoulder blades down to his hips. */
    private static final double LOWER = 0.34;
    /** For each pair, the lowest second first: how far it goes aside, how high its tip rises, and how far it reaches behind him, in blocks. */
    private static final double[] SPREADS = {0.52, 0.80, 0.26, 0.98, 0.84};
    private static final double[] RISES = {0.98, 0.66, 1.16, 0.26, -0.06};
    private static final double[] REACHES = {0.42, 0.40, 0.46, 0.36, 0.34};
    private static final int BENDS = 12;
    private static final double SAGS = 0.20;
    /** Bent like an S, the inner tails one way and the outer ones the other. */
    private static final double[] CURLS = {-0.15, 0.13, -0.10, 0.12, 0.10};
    private static final double SWAYS = 0.09;
    private static final double JAGGED = 0.034;
    private static final double WIDE = 0.165;
    private static final double HEART = 0.66;
    /** Every other place is so much narrower: a torn edge. */
    private static final double TORN = 0.58;
    /** What crumbles off the tip: so many pieces a second, how long each falls, and how large it is. */
    private static final double CRUMBS_A_SECOND = 16.0;
    private static final double CRUMB_FALLS = 0.45;
    private static final double CRUMB = 0.075;

    private ZoneTails() {}

    @Override
    public List<Vec3> places(Body body, Piece piece) {
        return places(body, piece, piece.left());
    }

    private static List<Vec3> places(Body body, Piece piece, double until) {
        int pair = piece.pair();
        double share = piece.grown() * piece.size();
        List<Vec3> places = new ArrayList<>();
        for (int i = 0; i < BENDS; i++) {
            double along = until * i / (BENDS - 1.0);
            double sways = SWAYS * along * Math.sin(Math.floor(piece.seconds() * PICTURES_A_SECOND) / PICTURES_A_SECOND * 3.1 + piece.which() * 1.7 - along * 2.5);
            double bend = i == 0 ? 0.0 : JAGGED * piece.jagged(i) * (0.4 + along);
            double aside = 0.07 + SPREADS[pair] * Math.pow(along, 0.85) + CURLS[pair] * Math.sin(5.6 * along) * along + sways + bend;
            double up = -SAGS * Math.sin(Math.PI * Math.min(1.0, along * 1.25)) + RISES[pair] * along * along + bend;
            places.add(body.at(piece.side() * aside * share, -LOWER + up * share, REACHES[pair] * Math.sin(along * 2.0) * share));
        }
        return places;
    }

    @Override
    public void draw(Brush brush, List<Vec3> places, Piece piece) {
        double[] rim = new double[places.size()];
        double[] heart = new double[places.size()];
        for (int i = 0; i < places.size(); i++) {
            double along = i / (places.size() - 1.0);
            double thick = (0.62 + 0.8 * along) * (1.0 - Math.pow(along, 4.0)) * (i % 2 == 0 ? 1.0 : TORN + 0.25 * (1.0 - along));
            rim[i] = thick + (i == places.size() - 1 ? 0.0 : 0.14);
            heart[i] = thick * HEART;
        }
        ZoneShape.strips(brush, places, rim, heart, WIDE * piece.size(), piece.light());
        if (piece.left() < 1.0) {
            crumbles(brush, places, piece);
        }
    }

    /** Small blocks that came off where the tip was a moment ago, and fall. */
    private static void crumbles(Brush brush, List<Vec3> places, Piece piece) {
        Vec3 tip = places.getLast();
        Vec3 way = tip.subtract(places.get(places.size() - 3));
        double now = piece.seconds() * CRUMBS_A_SECOND;
        for (int i = 0; i < CRUMBS_A_SECOND * CRUMB_FALLS; i++) {
            int number = (int) now - i;
            double age = (now - number) / CRUMBS_A_SECOND;
            if (age >= CRUMB_FALLS) {
                continue;
            }
            double aside = SteadyChance.of(number, piece.which()) - 0.5;
            Vec3 at = tip.add(way.scale(age * 1.4)).add(brush.right().scale(aside * (0.10 + 0.7 * age))).add(0.0, 0.25 * age - 3.2 * age * age, 0.0);
            brush.block(at, CRUMB * piece.size() * (1.0 - age / CRUMB_FALLS), new Quaternionf().rotationXYZ(number + (float) age * 7.0F, number * 1.7F, 0.0F), EffectColors.BLACK_FLASH);
        }
    }
}
