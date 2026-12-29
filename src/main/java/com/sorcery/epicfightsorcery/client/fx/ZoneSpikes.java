package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** The Zone as a fan of long black spikes out of his back, with barbs and a torn rim. */
final class ZoneSpikes implements ZoneShape {

    static final ZoneShape SHAPE = new ZoneSpikes();

    /** For each pair, the lowest second first: how far from upright, in degrees, its length in blocks, and how far it leans backwards. */
    private static final double[] ANGLE = {56.0, 82.0, 31.0, 108.0, 133.0};
    private static final double[] LONG = {0.92, 0.80, 0.70, 0.66, 0.54};
    private static final double[] BACKWARDS = {0.34, 0.44, 0.36, 0.46, 0.40};
    private static final double[] ALONG = {0.0, 0.16, 0.36, 0.54, 0.76, 1.0};
    /** Thickest a little out of the back, and with a step before each barb. */
    private static final double[] RIM = {0.80, 1.36, 1.02, 1.08, 0.60, 0.0};
    private static final double[] HEART = {0.52, 1.00, 0.62, 0.70, 0.26, 0.0};
    /** The white edge along the upper side, thin. */
    private static final double[] WHITE = {0.0, 0.0, 0.15, 0.12, 0.0};
    private static final double WIDE = 0.165;
    private static final double JAGGED = 0.018;
    /** The barbs: at which place, and on which side. */
    private static final int[] BARB_AT = {2, 3};
    private static final double BARB = 0.23;

    private ZoneSpikes() {}

    @Override
    public List<Vec3> places(Body body, Piece piece) {
        int pair = piece.pair();
        double angle = Math.toRadians(ANGLE[pair]);
        // The second that runs draws it back into him.
        double share = piece.grown() * piece.size() * (0.45 + 0.55 * piece.left());
        double length = LONG[pair] * (0.94 + 0.12 * SteadyChance.of(piece.which(), 3)) * share;
        List<Vec3> places = new ArrayList<>();
        for (int i = 0; i < ALONG.length; i++) {
            double out = 0.05 + length * ALONG[i];
            double across = i == 0 ? 0.0 : JAGGED * piece.jagged(i) * piece.size();
            places.add(body.at(piece.side() * (Math.sin(angle) * out + Math.cos(angle) * across), Math.cos(angle) * out - Math.sin(angle) * across, BACKWARDS[pair] * share * ALONG[i]));
        }
        return places;
    }

    @Override
    public void draw(Brush brush, List<Vec3> places, Piece piece) {
        double wide = WIDE * (0.6 + 0.4 * piece.left()) * piece.size();
        Vec3 way = brush.seenOf(places.getLast().subtract(places.getFirst())).normalize();
        // To the upper side of it in the picture.
        Vec3 across = way.scale(-way.dot(brush.up())).add(brush.up());
        across = across.length() < 0.05 ? brush.right() : across.normalize();
        ZoneShape.strips(brush, places, RIM, HEART, wide, piece.light());
        for (int i = 0; i < BARB_AT.length; i++) {
            Vec3 foot = places.get(BARB_AT[i]);
            double side = i % 2 == 0 ? 1.0 : -1.0;
            Vec3 tip = foot.add(across.scale(side * BARB * piece.size() * (0.8 + 0.3 * piece.jagged(20 + i)))).add(way.scale(0.09 * piece.size()));
            List<Vec3> barb = List.of(foot.subtract(way.scale(0.02)), tip);
            brush.strip(barb, new double[] {wide * 0.95, 0.0}, piece.light().rim(), 0.0);
            brush.strip(barb, new double[] {wide * 0.52, 0.0}, piece.light().heart(), 0.021);
        }
        Vec3 upper = across.scale(wide * 0.24);
        brush.strip(places.subList(0, WHITE.length).stream().map(place -> place.add(upper)).toList(), ZoneShape.times(WHITE, wide), EffectColors.BLACK_FLASH.at(4), 0.03);
    }
}
