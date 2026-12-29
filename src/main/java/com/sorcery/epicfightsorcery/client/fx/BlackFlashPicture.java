package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A Black Flash has landed. Three rings of black and red blocks snap open round the line of the blow and stand across it, so how
 * they are tilted shows the angle of the blow. When the two are let go the rings run off along the line and break. The bolts are
 * {@link FlashThrough}, or those of this class, which break out of the fist for as long as the two are held, some the way of the blow and some to
 * all sides of the view.
 * <p>
 * The dark picture is {@link BlackFlashView}, the way the fist came {@link BlackFlashStreak}, what stays on the enemy
 * {@link BlackFlashMark}, and how it ends {@link BlackFlashEnd}: that depends on the move.
 */
final class BlackFlashPicture implements DrawnEffect {

    /**
     * Which parts of it are drawn.
     *
     * @param ownBolts whether the bolts are those of this class
     * @param ringsAt  seconds after the blow at which the rings open; below 0 = there are none
     */
    record Parts(boolean ownBolts, double ringsAt) {}

    /** @param along blocks from the blow to it, along the line; below 0 it stands on his side */
    private record Ring(double along, double radius, double thick) {}

    private static final Ring[] AHEAD = {new Ring(-0.30, 0.62, 0.115), new Ring(0.42, 1.02, 0.135), new Ring(1.25, 1.45, 0.15)};
    /** A blow from above: the largest ring over the ground, the smallest at it. */
    private static final Ring[] DOWN = {new Ring(-0.75, 1.35, 0.15), new Ring(-0.15, 0.98, 0.135), new Ring(0.35, 0.62, 0.115)};
    private static final double POINTS_DOWN = -0.3;
    private static final double OPENS = 0.055;
    private static final double NEXT_RING_AFTER = 0.018;
    private static final double WEARS_THIN = 0.55;
    private static final double RUNS_OFF = 0.42;
    private static final double RUNS_FAR = 3.4;
    private static final double RUNS_INTO_THE_GROUND = 0.5;
    /** The share of its place on the ring that a block fills. */
    private static final double FILLED = 0.60;
    private static final float FLASH_LASTS = 0.15F;
    private static final int BLOCKS = 22;
    private static final double BLOCKS_FALL = 8.0;
    private static final double BLOCKS_DRAG = 1.2;
    /** Without a freeze it stands this long, in seconds. */
    private static final float HOLDS = 0.4F;
    /** Nearer to the eyes than this, as in first person, it has only a share of its size. */
    private static final double CLOSE = 1.4;
    private static final double SIZE_CLOSE = 0.5;
    private static final double HIS_BODY = 0.5;
    private static final double BESIDE_HIM = 0.7;
    private static final Vector3f UP = new Vector3f(0.0F, 1.0F, 0.0F);

    private final Vec3 place;
    private final Vec3 way;
    private final Vec3 aside;
    private final Vec3 upwards;
    private final Parts parts;
    private final double hold;
    private final boolean down;
    private final double size;
    /** Where the fighter at this computer stands when he sees himself; else null. */
    @Nullable private final Vec3 himself;
    /** Null when there are no rings. */
    @Nullable private final SoundMoment.Once ringsAreHeard;
    private final List<FlyingPiece> blocks = new ArrayList<>();

    /** @param himself his middle when the one who strikes sees himself from outside; else null */
    BlackFlashPicture(Vec3 place, Vec3 way, float hold, @Nullable Vec3 himself, Parts parts) {
        this.parts = parts;
        this.ringsAreHeard = parts.ringsAt() < 0.0 ? null : SoundMoment.RINGS.once((float) parts.ringsAt());
        this.himself = himself;
        this.place = place;
        this.way = way;
        this.aside = way.cross(Math.abs(way.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0)).normalize();
        this.upwards = aside.cross(way);
        this.hold = hold > 0.0F ? hold : HOLDS;
        this.down = way.y < POINTS_DOWN;
        this.size = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(place) < CLOSE ? SIZE_CLOSE : 1.0;
        RandomSource random = RandomSource.create();
        for (int i = 0; i < Lightning.fewer(BLOCKS); i++) {
            Vec3 speed = way.scale(6.5 * random.nextDouble()).add(Lightning.anywhere(random).scale(2.0 + 3.0 * random.nextDouble()));
            blocks.add(new FlyingPiece(speed, 0.5F + 0.4F * random.nextFloat(), random.nextFloat() * 6.0F));
        }
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (ringsAreHeard != null) {
            ringsAreHeard.drawn(seconds, () -> Minecraft.getInstance().level, place);
        }
        if (parts.ownBolts() && seconds < FLASH_LASTS) {
            double across = (1.6 + 0.8 * seconds / FLASH_LASTS) * size;
            // From behind him it would be hidden by his own back.
            Vec3 seen = himself != null && brush.isBefore(himself, place, HIS_BODY) ? place.add(brush.besides(himself, place, BESIDE_HIM)) : place;
            brush.picture(EffectSheet.hit(FightingStyle.DIVERGENT, false, (int) (seconds / FLASH_LASTS * EffectSheet.HIT_PICTURES)), brush.nearer(seen, 0.5 * size), across, across, null, 0.0);
        }
        if (parts.ownBolts() && seconds < hold) {
            // Fewer and thinner toward the end.
            double fades = 1.0 - 0.75 * Math.max(0.0, seconds / hold - 0.35) / 0.65;
            double grows = Math.min(1.0, seconds / 0.10 + 0.80) * size;
            // The first picture of the bolts is the strongest: the sparks before the blow must not outshine it.
            boolean first = seconds < 0.1F;
            int count = Math.max(1, (int) (Lightning.fewer(4) * fades + 0.5));
            Lightning.burst(brush, brush.nearer(place, 0.1), way, 0.72, count, 2.6 * grows, 0.13 * fades * size, Lightning.now(seconds, 1));
            Lightning.overTheView(brush, place, way, Math.max(3, count + 1) + (first ? 1 : 0), 3.1 * grows, (first ? 0.155 : 0.115) * fades * size, Lightning.now(seconds, 2));
        }
        double runs = Math.max(0.0, seconds - hold) / RUNS_OFF;
        if (runs < 1.0 && parts.ringsAt() >= 0.0) {
            Ring[] rings = down ? DOWN : AHEAD;
            for (int i = 0; i < rings.length; i++) {
                ring(brush, rings[i], i, (float) (seconds - parts.ringsAt()), runs);
            }
        }
        boolean goesOn = runs < 1.0; // While the two are held the rings may still have to come.
        for (FlyingPiece block : blocks) {
            if (seconds < block.seconds()) {
                goesOn = true;
                float turned = block.turn() + seconds * 9.0F;
                brush.block(block.at(place, seconds, BLOCKS_DRAG, BLOCKS_FALL), 0.10 * size * (1.0 - seconds / block.seconds()), new Quaternionf().rotationXYZ(turned, turned * 0.7F, block.turn()), EffectColors.BLACK_FLASH);
            }
        }
        return goesOn;
    }

    /** @param seconds since the rings open @param runs 0 while the two are held, then to 1 while the ring runs off and breaks */
    private void ring(Brush brush, Ring ring, int which, float seconds, double runs) {
        double opens = (seconds - which * NEXT_RING_AFTER) / OPENS;
        if (opens <= 0.0) {
            return;
        }
        // It opens a little too far and comes back, and trembles while it stands.
        double open = opens < 1.0 ? opens * (3.0 - 2.0 * opens) : runs > 0.0 ? 1.0 : 1.0 + 0.03 * Math.sin(seconds * 60.0 + which);
        double radius = ring.radius() * size * open * (1.0 + 0.55 * runs);
        double far = (down ? RUNS_INTO_THE_GROUND : RUNS_FAR * (0.6 + 0.35 * which)) * (1.0 - (1.0 - runs) * (1.0 - runs));
        Vec3 middle = place.add(way.scale(ring.along() * size + far));
        // While they stand they wear thin, and the bolts carry the picture.
        double thick = ring.thick() * size * (1.0 - 0.6 * runs) * (1.0 - WEARS_THIN * Math.clamp((seconds - 0.15) / 0.40, 0.0, 1.0));
        int count = 22 + (int) (10.0 * ring.radius() * size);
        double length = 2.0 * Math.PI * radius / count * FILLED;
        RandomSource random = RandomSource.create(which * 7919L + 3L);
        random.nextFloat();
        for (int i = 0; i < count; i++) {
            double luck = random.nextDouble();
            if (luck < runs * 1.35 - 0.1) {
                continue; // It has broken out already.
            }
            double angle = 2.0 * Math.PI * (i + 0.5) / count + which * 0.2 + 0.5 * runs;
            Vec3 out = aside.scale(Math.cos(angle)).add(upwards.scale(Math.sin(angle)));
            Vec3 at = middle.add(out.scale(radius));
            Quaternionf along = new Quaternionf().rotationTo(UP, way.cross(out).toVector3f());
            int inner = EffectColors.BLACK_FLASH.at(luck < 0.62 && runs < 0.35 ? 4 : 3);
            int outer = EffectColors.BLACK_FLASH.at((i * 5 + which) % 4 == 0 ? 2 : 0);
            // A bright block inside and a black one round it, a little behind.
            brush.block(at, thick, length, along, brightness -> inner, LightTexture.FULL_BRIGHT);
            brush.block(at.add(out.scale(thick * 0.72)).subtract(way.scale(thick * 0.2)), thick * 0.8, length, along, brightness -> outer, LightTexture.FULL_BRIGHT);
        }
    }
}
