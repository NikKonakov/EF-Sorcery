package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/**
 * A flat splinter of torn air: hard edges and three tones that do not run into each other, a dark rim, a body and a bright core.
 * It looks at the camera. All effects of torn air are made of these, so that they look drawn by one hand.
 *
 * @param way   through these places, from its head to its tail, at least two
 * @param wide  in blocks, where it is widest
 * @param blunt its ends are broken off, else they are points
 */
record Splinter(List<Vec3> way, double wide, boolean blunt) {

    /** So many pictures a second: torn air is drawn and does not flow. */
    static final double PICTURES_A_SECOND = 15.0;
    /** The widest place, as a share of the way from the head. */
    private static final double BELLY = 0.22;
    private static final double BLUNT_HEAD = 0.75;
    private static final double BLUNT_TAIL = 0.35;
    private static final double BODY = 0.64;
    private static final double CORE = 0.26;
    /** The core ends before the tail does. */
    private static final double CORE_ENDS = 0.72;
    /** One tone lies so far before the other, or they flicker through each other. */
    private static final double APART = 0.012;

    Splinter(Vec3 head, Vec3 tail, double wide, boolean blunt) {
        this(List.of(head, head.lerp(tail, BELLY), head.lerp(tail, 0.6), tail), wide, blunt);
    }

    /** The moment of the picture that is shown: time goes on in steps. */
    static double stepped(double seconds) {
        return Math.floor(seconds * PICTURES_A_SECOND + 1.0E-4) / PICTURES_A_SECOND;
    }

    /** Which of the drawn pictures this is, counted from the beginning of the effect. */
    static int picture(double seconds) {
        return (int) Math.floor(seconds * PICTURES_A_SECOND + 1.0E-4);
    }

    /** A number between 0 and 1 that is always the same for the same picture and line, so that nothing flickers between two pictures. */
    static double chance(int picture, int line) {
        long mixed = (picture * 0x9E3779B97F4A7C15L ^ line * 0xC2B2AE3D27D4EB4FL) * 0x165667B19E3779F9L;
        return ((mixed ^ mixed >>> 29) >>> 12 & 0xFFFFF) / (double) 0x100000;
    }

    /** How wide it is at a share of its way, as a share of its widest place. */
    double widthAt(double share) {
        double from = blunt ? BLUNT_HEAD : 0.0;
        double to = blunt ? BLUNT_TAIL : 0.0;
        return share < BELLY ? from + (1.0 - from) * share / BELLY : 1.0 + (to - 1.0) * (share - BELLY) / (1.0 - BELLY);
    }

    /** Blocks between this place and the nearest of its own. */
    double awayFrom(Vec3 place) {
        return way.stream().mapToDouble(place::distanceTo).min().orElse(Double.MAX_VALUE);
    }

    void draw(Brush brush, EffectColors colors) {
        layer(brush, 1.0, 1.0, colors.at(0), 0.0);
        layer(brush, BODY, 0.94, colors.at(2), APART);
        layer(brush, CORE, CORE_ENDS, colors.at(4), 2.0 * APART);
    }

    /** @param share of the full width @param ends as a share of the way */
    private void layer(Brush brush, double share, double ends, int color, double nearer) {
        List<Vec3> places = ends < 1.0 ? part(way, 0.0, ends, way.size()) : way;
        double[] widths = new double[places.size()];
        double[] at = shares(places);
        for (int i = 0; i < widths.length; i++) {
            widths[i] = wide * share * widthAt(at[i]);
        }
        brush.strip(places, widths, color, nearer);
    }

    /** How far along the way each place lies, from 0 to 1. */
    private static double[] shares(List<Vec3> way) {
        double[] shares = new double[way.size()];
        for (int i = 1; i < shares.length; i++) {
            shares[i] = shares[i - 1] + way.get(i).distanceTo(way.get(i - 1));
        }
        double whole = Math.max(1.0E-6, shares[shares.length - 1]);
        for (int i = 0; i < shares.length; i++) {
            shares[i] /= whole;
        }
        return shares;
    }

    static double length(List<Vec3> way) {
        double length = 0.0;
        for (int i = 1; i < way.size(); i++) {
            length += way.get(i).distanceTo(way.get(i - 1));
        }
        return length;
    }

    /** A part of a way with so many places at equal distances, whatever the number of pictures in which the way was remembered. */
    static List<Vec3> part(List<Vec3> way, double from, double to, int places) {
        double[] shares = shares(way);
        List<Vec3> part = new ArrayList<>();
        int next = 1;
        for (int i = 0; i < places; i++) {
            double share = from + (to - from) * i / (places - 1);
            while (next < shares.length - 1 && shares[next] < share) {
                next++;
            }
            double within = (share - shares[next - 1]) / Math.max(1.0E-6, shares[next] - shares[next - 1]);
            part.add(way.get(next - 1).lerp(way.get(next), Math.clamp(within, 0.0, 1.0)));
        }
        return part;
    }
}
