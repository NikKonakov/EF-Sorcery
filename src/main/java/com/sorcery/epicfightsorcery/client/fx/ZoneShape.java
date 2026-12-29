package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.flash.ZoneLook;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * One look of the Zone on a body: ten pieces, one for each second that is left. {@link ZoneWings} counts the seconds and says which pieces
 * are there; a shape only says where a piece lies and draws it, so every look tells the time in the same way.
 * <p>
 * It knows nothing of the player it hangs on, only the places of his body.
 */
interface ZoneShape {

    /** So many times a second a jagged shape gets other bends, as if it were drawn anew. */
    double PICTURES_A_SECOND = 8.0;

    /** How bright a piece is. Its heart is black and its rim red, and white for the moment in which it comes or warns. */
    enum Light {
        PLAIN(2, 0), RUNS_THROUGH(3, 0), WHITE(4, 3);

        private final int rim;
        private final int heart;

        Light(int rim, int heart) {
            this.rim = rim;
            this.heart = heart;
        }

        int rim() {
            return EffectColors.BLACK_FLASH.at(rim);
        }

        int heart() {
            return EffectColors.BLACK_FLASH.at(heart);
        }
    }

    /** The middle of an arm at the shoulder, at the elbow and at the knuckles. */
    record Arm(Vec3 shoulder, Vec3 elbow, Vec3 hand) {}

    /**
     * Where his body is.
     *
     * @param back      between his shoulder blades, right behind the skin
     * @param aside     to one side of him, one block long; the next two are upwards and away from his back
     * @param arms      the right one first
     */
    record Body(Vec3 back, Vec3 aside, Vec3 upwards, Vec3 backwards, List<Arm> arms) {

        /** A place given by its way from his back, along the three directions. */
        Vec3 at(double side, double up, double behind) {
            return back.add(aside.scale(side)).add(upwards.scale(up)).add(backwards.scale(behind));
        }
    }

    /**
     * A piece in this picture.
     *
     * @param which   its second, the last one of the Zone is 0
     * @param grown   of its size: 0 before it is there, a little over 1 when it has just come
     * @param size    of everything, 1 as it is meant
     * @param left    of its own second, 1 before that has begun
     * @param seconds of this effect
     * @param turn    which of its drawings is seen now; the pieces do not change all at once
     */
    record Piece(int which, double grown, double size, double left, Light light, double seconds, int turn) {

        /** @param isStill always the same drawing, for who has "Hide Lightning Flashes" on */
        static Piece of(int which, double grown, double size, double left, Light light, double seconds, boolean isStill) {
            return new Piece(which, grown, size, Mth.clamp(left, 0.0, 1.0), light, seconds, isStill ? 0 : (int) (seconds * PICTURES_A_SECOND + which) / 2);
        }

        /** The two sides take turns. */
        double side() {
            return which % 2 == 0 ? 1.0 : -1.0;
        }

        int pair() {
            return which / 2;
        }

        /** By chance, but the same for all of one drawing: -1 to 1. */
        double jagged(int bend) {
            return 2.0 * SteadyChance.of(which * 37 + bend, turn) - 1.0;
        }

        /** It flies off, or its size is another one. */
        Piece as(double newSize, Light newLight) {
            return new Piece(which, grown, newSize, 1.0, newLight, seconds, turn);
        }
    }

    /** The places it runs through, five or more, from where it is fast to its free end. */
    List<Vec3> places(Body body, Piece piece);

    /** Draws it through these places. They may have been moved since. */
    void draw(Brush brush, List<Vec3> places, Piece piece);

    static ZoneShape of(ZoneLook look) {
        return switch (look) {
            case SPIKES -> ZoneSpikes.SHAPE;
            case BALLS -> ZoneBalls.SHAPE;
            case TAILS -> ZoneTails.SHAPE;
            case RINGS -> ZoneArmRings.SHAPE;
            case BOLTS -> ZoneBolts.SHAPE;
        };
    }

    /** The red strip and the black one before it. @param rim and heart the widths of both at each place, in shares of {@code wide} */
    static void strips(Brush brush, List<Vec3> places, double[] rim, double[] heart, double wide, Light light) {
        brush.strip(places, times(rim, wide), light.rim(), 0.0);
        brush.strip(places, times(heart, wide), light.heart(), 0.02);
    }

    static double[] times(double[] shares, double wide) {
        double[] widths = shares.clone();
        for (int i = 0; i < widths.length; i++) {
            widths[i] *= wide;
        }
        return widths;
    }
}
