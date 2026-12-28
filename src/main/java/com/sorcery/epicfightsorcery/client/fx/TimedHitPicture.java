package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A hit with the right timing has landed: square frames close round the fist from both sides like a lock and hold a pane of glass
 * between them. It cracks while the fighters are held, and bursts forward with the blow.
 * <p>
 * There is no sign before it. A timed hit begins like any other blow with Focus, and only the result shows (the author, Dec 26).
 * For the same reason it looks the same in all styles.
 */
final class TimedHitPicture implements DrawnEffect {

    /** When the message brings no hold, because the freeze is switched off. */
    private static final float HOLDS = 0.15F;
    /** All times up to the breaking are shares of the hold: the glass has to break when the fighters move on. */
    private static final double CLOSES_IN = 0.60;
    private static final double GOLD_FROM = 0.27;
    private static final double GOLD_CLOSES_IN = 0.40;
    private static final double GLASS_FROM = 0.45;
    /** Seconds in which a closed frame gets thin. */
    private static final double FRAME_GOES = 0.12;
    private static final double GLASS_SIZE = 0.45;
    private static final float FLASH_LASTS = 0.12F;
    private static final float WAVE_LASTS = 0.26F;
    private static final float PIECES_FLY = 0.75F;
    private static final double PIECES_FALL = 9.8;
    private static final double PIECES_DRAG = 0.4;
    private static final int PLATES = 24;
    private static final int BARS = 8;
    /** Blocks from the touch back toward him: in front of the enemy, not inside. */
    private static final double BEFORE_THE_TOUCH = 0.14;
    /** Nearer to the eyes than this, as in first person, it has only a share of its size. */
    private static final double CLOSE = 1.4;
    private static final double SIZE_CLOSE = 0.42;
    private static final Vector3f UP = new Vector3f(0.0F, 1.0F, 0.0F);

    /** A piece that flies off, a plate of glass or a bar of the frame. Plates are thin along their own y, bars long. */
    private record Piece(Vec3 from, FlyingPiece flies, double size, double height, EffectColors colors) {}

    private final Vec3 middle;
    private final Vec3 way;
    private final Vec3 aside;
    private final Vec3 upwards;
    private final double hold;
    private final double size;
    private final List<Piece> pieces = new ArrayList<>();

    /**
     * @param way  where the blow went, one block long
     * @param hold seconds the fighters are held
     */
    TimedHitPicture(Vec3 place, Vec3 way, float hold) {
        this.way = way;
        this.aside = way.cross(Math.abs(way.y) < 0.95 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0)).normalize();
        this.upwards = aside.cross(way);
        this.hold = hold > 0.0F ? hold : HOLDS;
        this.size = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(place) < CLOSE ? SIZE_CLOSE : 1.0;
        this.middle = place.subtract(way.scale(BEFORE_THE_TOUCH * size));
        ParticleStatus particles = Minecraft.getInstance().options.particles().get();
        if (particles != ParticleStatus.MINIMAL) {
            breakUp(RandomSource.create(), particles == ParticleStatus.DECREASED ? 2 : 1);
        }
    }

    private void breakUp(RandomSource random, int oneOf) {
        for (int i = 0; i < PLATES; i += oneOf) {
            Vec3 from = aside.scale(between(random, -1.0, 1.0)).add(upwards.scale(between(random, -1.0, 1.0))).scale(GLASS_SIZE * size);
            double across = between(random, 0.10, 0.25) * size;
            pieces.add(new Piece(from, flies(from.scale(between(random, 1.2, 3.4)), 4.2 * between(random, 0.35, 1.2), 1.1, random), across, across * 0.12, EffectColors.FOCUS));
        }
        for (int i = 0; i < BARS; i += oneOf) {
            double angle = i * 2.0 * Math.PI / BARS;
            Vec3 from = aside.scale(Math.cos(angle)).add(upwards.scale(Math.sin(angle))).scale(GLASS_SIZE * size);
            pieces.add(new Piece(from, flies(from.scale(3.2), 2.5, 0.9, random), 0.05 * size, 0.28 * size, i % 4 < 2 ? EffectColors.GOLD : EffectColors.FOCUS));
        }
    }

    private FlyingPiece flies(Vec3 apart, double forward, double up, RandomSource random) {
        return new FlyingPiece(apart.add(way.scale(forward * size)).add(0.0, up * size, 0.0), PIECES_FLY, random.nextFloat() * 6.0F);
    }

    private static double between(RandomSource random, double least, double most) {
        return least + (most - least) * random.nextDouble();
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        frame(brush, seconds, CLOSES_IN * hold, 0.72, 0.40, -0.45, 0.075, Math.PI / 4.0, EffectColors.FOCUS);
        frame(brush, seconds, CLOSES_IN * hold, 0.90, 0.52, 0.45, 0.075, -Math.PI / 4.0, EffectColors.FOCUS);
        frame(brush, seconds - GOLD_FROM * hold, GOLD_CLOSES_IN * hold, 0.70, 0.46, 0.0, 0.065, Math.PI / 4.0, EffectColors.GOLD);
        if (seconds < hold) {
            double stands = seconds / hold - GLASS_FROM;
            if (stands >= 0.0) {
                glass(brush, stands / (1.0 - GLASS_FROM));
            }
            return true;
        }
        double broken = seconds - hold;
        if (broken < FLASH_LASTS) {
            double across = (0.55 + 0.55 * broken / FLASH_LASTS) * size;
            brush.picture(EffectSheet.hit(FightingStyle.DIVERGENT, true, (int) (broken / FLASH_LASTS * EffectSheet.HIT_PICTURES)),
                brush.nearer(middle, 0.4 * size), across, across, null, 0.0);
        }
        if (broken < WAVE_LASTS && size == 1.0) {
            double age = broken / WAVE_LASTS;
            double way = 1.0 - Math.pow(1.0 - age, 2.4);
            brush.wave(EffectSheet.wave(FightingStyle.DIVERGENT, true, (int) (age * EffectSheet.WAVE_PICTURES)), middle.add(this.way.scale(0.4 + 0.5 * way)), this.way,
                0.2 + 0.55 * way, 0.22 * (1.0 - 0.55 * age), 0.6);
        }
        for (Piece piece : pieces) {
            double shrinks = Math.min(1.0, (PIECES_FLY - broken) / 0.25);
            if (shrinks > 0.0) {
                float turned = piece.flies().turn() + (float) broken * 7.0F;
                brush.block(piece.flies().at(middle.add(piece.from()), broken, PIECES_DRAG, PIECES_FALL), piece.size() * shrinks, piece.height() * shrinks,
                    new Quaternionf().rotationXYZ(turned, piece.flies().turn(), turned * 0.6F), piece.colors()::at, LightTexture.FULL_BRIGHT);
            }
        }
        return broken < PIECES_FLY;
    }

    /**
     * A square frame of four bars that turns, gets smaller and slides along the blow until it is closed; then it gets thin.
     *
     * @param closesIn seconds
     * @param from     half its width at the start
     * @param to       the same when it is closed
     * @param away     blocks along the way of the blow, at the start; below 0 it comes from him
     * @param turn     how far it is turned at the start, in radians
     */
    private void frame(Brush brush, double seconds, double closesIn, double from, double to, double away, double thick, double turn, EffectColors colors) {
        if (seconds < 0.0 || seconds >= closesIn + FRAME_GOES) {
            return;
        }
        double closed = Math.min(1.0, seconds / closesIn);
        double eased = closed * closed;
        double half = (from + (to - from) * eased) * size;
        double wide = thick * size * (closed < 1.0 ? 1.0 : 1.3 * Math.max(0.2, 1.0 - (seconds - closesIn) / FRAME_GOES));
        Vec3 at = middle.add(way.scale(away * size * (1.0 - eased)));
        for (int i = 0; i < 4; i++) {
            double angle = turn * (1.0 - eased) + i * Math.PI / 2.0;
            Vec3 out = aside.scale(Math.cos(angle)).add(upwards.scale(Math.sin(angle)));
            Vector3f along = way.cross(out).toVector3f();
            brush.block(at.add(out.scale(half)), wide, 2.0 * half + wide, new Quaternionf().rotationTo(UP, along), colors::at, LightTexture.FULL_BRIGHT);
        }
    }

    /** @param age 0 when it comes, 1 when it breaks */
    private void glass(Brush brush, double age) {
        double half = GLASS_SIZE * size * (1.25 - 0.25 * Math.min(1.0, age * 1.6));
        Vec3 x = aside.scale(half);
        Vec3 y = upwards.scale(half);
        brush.side(EffectSheet.glass((int) (age * EffectSheet.GLASS_PICTURES)), middle.subtract(x).add(y), middle.subtract(x).subtract(y), middle.add(x).subtract(y), middle.add(x).add(y));
    }
}
