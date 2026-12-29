package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopPayload;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * A blow of the bare hands has landed. The shape says whose style it is: Base bursts into rays, Brawler drives a needle through
 * the enemy, Powerhouse breaks a ring, Trickster leaves two sickles. White with the style's colour at the edge; blue with
 * tongues of fire when the blow spent Focus, and for the second impact, which is that Focus breaking out again.
 * <p>
 * It has four pieces: the shape itself, twice, one behind the other; a shock wave round the way of the blow, and a second, larger
 * one for a blow with weight; small blocks that fly off; and the tongues of the Focus.
 * <p>
 * Minecraft's own setting "Particles" counts here: with fewer of them half the blocks fly, and with few none, nor a tongue.
 */
final class HitPicture implements DrawnEffect {

    /**
     * What sets the styles apart.
     *
     * @param light    the size of an ordinary hit
     * @param weight   how much larger the last hit of a series is
     * @param shape    blocks across the shape, at size 1
     * @param blocks   how many fly off
     * @param speed    of them, in blocks a second
     * @param ahead    the share of that speed that goes on with the blow
     * @param aside    the share that goes away to all sides, from the slowest to the fastest
     * @param wave     the widest radius of the shock wave, at size 1
     */
    private record Look(double light, double weight, double shape, int blocks, double speed, double ahead, double[] aside, double wave) {}

    private static final double[] ALL_AROUND = {1.0, 1.0};
    private static final double[] NARROW = {0.35, 0.6};

    private static final float SHAPE_SECONDS = 0.30F;
    private static final float WAVE_BEGINS = 0.02F;
    private static final float BIG_WAVE_BEGINS = 0.05F;
    /** The shape stands so much nearer to the camera, so that the enemy's body does not swallow it. */
    private static final double BEFORE_THE_BODY = 0.34;
    /** Nearer to the eyes than this, as in first person, one small shape without a wave is enough: the enemy has to stay in sight. */
    private static final double CLOSE = 1.4;
    /** From this distance on the shape has its full size. */
    private static final double FULL_SIZE_FROM = 3.0;
    /** From this size on a blow has weight and gets the second wave. */
    private static final double HEAVY_FROM = 1.0;
    /** The share of its size that a blow has when fifteen of them come in a second. */
    private static final double ONE_OF_MANY = 0.6;
    /** Seen from behind the blow the needle points away from the eyes. It is never drawn shorter than this share. */
    private static final double SHORTEST = 0.5;
    /**
     * From behind his own back his body stands before the place he struck. The picture then comes out so many blocks beside his middle,
     * a little higher and nearer, and is as large as the last hit of a series: a small one would still be half hidden.
     */
    private static final double HIS_BODY = 0.5;
    private static final double BESIDE_HIM = 0.6;
    private static final double OVER_HIS_ARM = 0.12;
    private static final double NEARER_THAN_THE_BLOW = 0.25;
    private static final double FALLS = 7.0;
    private static final double BLOCK_DRAG = 3.0;
    private static final double TONGUE_DRAG = 4.5;
    private static final double TONGUE_RISES = 1.2;
    private static final int TONGUES = 7;

    private final FightingStyle style;
    private final boolean focus;
    private Vec3 place;
    private final Vec3 way;
    private final Look look;
    private double size;
    /** The middle of the player at this computer when the blow is his own and he sees himself; null when that is over or not so. */
    @Nullable private Vec3 himself;
    private final boolean heavy;
    private final boolean waves;
    private final EffectColors colors;
    private final List<FlyingPiece> blocks = new ArrayList<>();
    private final List<FlyingPiece> tongues = new ArrayList<>();
    /** What is seen of the way of a needle; null for the other styles, and before it is drawn for the first time. */
    @Nullable private Vec3 along;

    /**
     * @param way     where the blow went, one block long
     * @param himself the middle of the player at this computer when it is his own blow and he sees himself, else null
     */
    HitPicture(FightingStyle style, HitStopPayload.Look blow, Vec3 place, Vec3 way, @Nullable Vec3 himself) {
        this.style = style;
        this.himself = himself;
        this.focus = blow.charged() || blow.kind() == HitKind.SECOND_IMPACT;
        this.place = place;
        this.way = way;
        this.look = lookOf(style);
        double weight = weightOf(blow.kind());
        this.size = (look.light() + look.weight() * weight) * (blow.oneOfMany() ? ONE_OF_MANY : 1.0);
        this.waves = !blow.oneOfMany();
        this.heavy = weight >= HEAVY_FROM;
        this.colors = focus ? EffectColors.FOCUS : EffectColors.of(style);
        ParticleStatus particles = Minecraft.getInstance().options.particles().get();
        if (particles != ParticleStatus.MINIMAL) {
            fillWithFlying(RandomSource.create(), particles == ParticleStatus.DECREASED ? 2 : 1);
        }
    }

    private static Look lookOf(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> new Look(1.0, 0.45, 1.15, 6, 2.6, 0.3, ALL_AROUND, 0.62);
            case STEP_IN -> new Look(1.0, 0.45, 1.35, 7, 3.6, 1.6, NARROW, 0.62);
            // Its ring is wide by itself.
            case BRACED -> new Look(0.75, 0.10, 1.25, 9, 2.4, 0.3, ALL_AROUND, 0.85);
            case FOLDING -> new Look(1.0, 0.45, 1.30, 7, 2.8, 0.3, ALL_AROUND, 0.62);
        };
    }

    /** 0 for a light hit, 1 for the last one of a series. */
    private static double weightOf(HitKind kind) {
        return switch (kind) {
            case TAKEN, COMBO -> 0.0;
            case SPRINT, AIR -> 0.5;
            case LAST, SECOND_IMPACT, TIMED -> 1.0;
            case SPECIAL -> 1.2;
            case HEAVY -> 1.7;
            case HEAVIEST, BLACK_FLASH -> 2.2;
        };
    }

    private void fillWithFlying(RandomSource random, int oneOf) {
        Vec3 aside = way.cross(Math.abs(way.y) < 0.95 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0)).normalize();
        Vec3 upwards = aside.cross(way);
        for (int i = 0; i < look.blocks(); i += oneOf) {
            Vec3 speed = way.scale(between(random, 0.5, 1.1) * look.ahead())
                .add(around(aside, upwards, i, look.blocks(), random).scale(between(random, look.aside()[0], look.aside()[1]))).scale(look.speed());
            blocks.add(new FlyingPiece(speed, (float) between(random, 0.22, 0.42), random.nextFloat() * 6.0F));
        }
        for (int i = 0; focus && i < TONGUES; i += oneOf) {
            Vec3 speed = around(aside, upwards, i, TONGUES, random).scale(between(random, 1.6, 2.6) * Math.sqrt(size)).add(way.scale(0.6));
            tongues.add(new FlyingPiece(speed, (float) between(random, 0.3, 0.45), 0.0F));
        }
    }

    /** One of so many directions, evenly round the way of the blow with a little disorder. */
    private static Vec3 around(Vec3 aside, Vec3 upwards, int which, int of, RandomSource random) {
        double angle = 2.0 * Math.PI * (which + 0.5 * random.nextDouble()) / of;
        return aside.scale(Math.cos(angle)).add(upwards.scale(Math.sin(angle)));
    }

    private static double between(RandomSource random, double least, double most) {
        return least + (most - least) * random.nextDouble();
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (himself != null) {
            comeOut(brush, himself);
            himself = null;
        }
        double distance = brush.distanceTo(place);
        boolean goesOn = false;
        if (seconds < SHAPE_SECONDS) {
            shape(brush, distance, seconds / SHAPE_SECONDS);
            goesOn = true;
        }
        if (waves && distance > CLOSE) {
            goesOn |= wave(brush, seconds - WAVE_BEGINS, 0.30F, 0.16 * size, look.wave() * size, 0.22 * size, 0.7, 0.45 * size);
            if (heavy) {
                goesOn |= wave(brush, seconds - BIG_WAVE_BEGINS, 0.31F, 0.30 * size, 1.05 * size, 0.36, 0.55, 0.35);
            }
        }
        for (FlyingPiece block : blocks) {
            if (seconds < block.seconds()) {
                double age = seconds / block.seconds();
                float turned = block.turn() + seconds * 7.0F;
                double across = 0.55 * (0.115 * Math.sqrt(size) * (1.0 - age) + 0.05 * age);
                brush.block(block.at(place, seconds, BLOCK_DRAG, FALLS), across, new Quaternionf().rotationXYZ(turned, turned * 0.7F, block.turn()), colors);
                goesOn = true;
            }
        }
        for (FlyingPiece tongue : tongues) {
            if (seconds < tongue.seconds()) {
                double age = seconds / tongue.seconds();
                Vec3 now = brush.nearer(tongue.at(place, seconds, TONGUE_DRAG, -TONGUE_RISES), 0.2);
                brush.standing(EffectSheet.lick(false, picture(age, EffectSheet.LICK_PICTURES)), now, (0.42 - 0.18 * age) * size, tongue.speed().add(0.0, 0.8, 0.0));
                goesOn = true;
            }
        }
        return goesOn;
    }

    /** Once, in the first picture: a camera that moves later must not make it jump. */
    private void comeOut(Brush brush, Vec3 himself) {
        if (brush.isBefore(himself, place, HIS_BODY)) {
            place = brush.nearer(place.add(brush.besides(himself, place, BESIDE_HIM)).add(0.0, OVER_HIS_ARM, 0.0), NEARER_THAN_THE_BLOW);
            // One of many stays small: fifteen large ones in a second would hide the enemy.
            size = waves ? Math.max(size, look.light() + look.weight()) : size;
        }
    }

    private void shape(Brush brush, double distance, double age) {
        int picture = picture(age, EffectSheet.HIT_PICTURES);
        boolean close = distance < CLOSE;
        double nearer = close ? distance * 0.45 : BEFORE_THE_BODY;
        double seen = Math.clamp(distance / FULL_SIZE_FROM, 0.2, 1.0) * (close ? 0.55 : 1.0);
        double across = look.shape() * size * seen;
        // The needle lies along the blow; rays and sickles have no direction, there the two layers are turned against each other.
        // Its direction on the screen is taken once: from behind, a small move of the camera would swing it round.
        if (style == FightingStyle.STEP_IN && along == null) {
            along = brush.seenOf(way);
        }
        double width = along == null ? across : across * Math.max(SHORTEST, along.length());
        double turn = style == FightingStyle.DIVERGENT || style == FightingStyle.FOLDING ? 0.39 : 0.0;
        if (!close) {
            int later = Math.min(EffectSheet.HIT_PICTURES - 1, picture + 1);
            brush.picture(EffectSheet.hit(style, focus, later), brush.nearer(place.subtract(way.scale(0.16 * size)), nearer), width * 0.72, across * 0.72, along, 0.0);
        }
        brush.picture(EffectSheet.hit(style, focus, picture), brush.nearer(place, nearer), width, across, along, turn);
    }

    /** @return false when it is over. Before it begins nothing is drawn */
    private boolean wave(Brush brush, float seconds, float lasts, double from, double to, double depth, double flare, double runs) {
        double age = seconds / lasts;
        if (age >= 0.0 && age < 1.0) {
            // It shoots out and then slows down.
            double way = 1.0 - Math.pow(1.0 - age, 2.4);
            brush.wave(EffectSheet.wave(style, focus, picture(age, EffectSheet.WAVE_PICTURES)), place.add(this.way.scale(runs * way)), this.way,
                from + (to - from) * way, depth * (1.0 - 0.55 * age), flare);
        }
        return age < 1.0;
    }

    private static int picture(double age, int of) {
        return Math.min(of - 1, (int) (age * of));
    }
}
