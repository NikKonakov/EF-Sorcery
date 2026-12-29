package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * Small blocks that are thrown from one place: they fly, tumble, fall and get smaller.
 *
 * @param floor the height below which none falls
 */
record Scatter(Vec3 from, double floor, List<FlyingPiece> pieces, double size, EffectColors colors) {

    private static final double DRAG = 1.2;
    private static final double FALLS = 9.0;

    /**
     * @param way   where most of them go, one block long
     * @param most  how many with all particles
     * @param speed of the fastest, in blocks a second
     */
    static Scatter of(Vec3 from, double floor, Vec3 way, int most, double speed, double size, double seconds, EffectColors colors, RandomSource random) {
        List<FlyingPiece> pieces = new ArrayList<>();
        for (int i = FlyingPiece.asMany(most); i > 0; i--) {
            Vec3 aside = new Vec3(random.nextGaussian(), 0.55 * Math.abs(random.nextGaussian()), random.nextGaussian()).scale(0.3 * speed);
            pieces.add(new FlyingPiece(way.scale(speed * (0.1 + 0.9 * random.nextDouble())).add(aside), (float) (seconds * (0.7 + 0.5 * random.nextDouble())), random.nextFloat() * 6.0F));
        }
        return new Scatter(from, floor, pieces, size, colors);
    }

    /** @return false when all of them are gone; before its time nothing is drawn, and it is true */
    boolean draw(Brush brush, double since) {
        boolean goesOn = since < 0.0;
        for (FlyingPiece piece : pieces) {
            if (since < 0.0 || since >= piece.seconds()) {
                continue;
            }
            goesOn = true;
            double large = size * (0.6 + 0.7 * piece.turn() / 6.0) * (1.0 - since / piece.seconds());
            Vec3 place = piece.at(from, since, DRAG, FALLS);
            float turned = piece.turn() + (float) since * 7.0F;
            brush.block(new Vec3(place.x, Math.max(place.y, floor + large / 2.0), place.z), large, new Quaternionf().rotationXYZ(turned, turned * 0.7F, piece.turn()), colors);
        }
        return goesOn;
    }
}
