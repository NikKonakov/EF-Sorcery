package com.sorcery.epicfightsorcery.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.sorcery.epicfightsorcery.energy.skills.Rubble;
import com.sorcery.epicfightsorcery.energy.skills.RubbleForm;
import com.sorcery.epicfightsorcery.world.entity.RubbleStone;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The cursed energy in the stone of the Rubble: veins run up through it as he charges it and stay in it while it flies. The ground it was copied
 * from keeps a violet square, and when it breaks its pieces lie about for a moment.
 * <p>
 * The stone itself is drawn by {@link RubbleStoneRenderer}, which starts this when it is first seen.
 */
final class RubbleEnergy implements DrawnEffect {

    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
    private static final double STEP = 0.16;
    /** The veins stand out of the stone so far. */
    private static final double STANDS_OUT = 0.012;
    /** Nearer to the end of what is charged than this a vein glows. */
    private static final double GLOWS = 0.14;
    private static final int SPARKS = 4;
    private static final double SPARKS_A_SECOND = 12.0;
    private static final double LOSES_ONE_EVERY = 0.03;
    /** Whoever sees it later than so many ticks after it was torn out does not know where that was. */
    private static final int JUST_TORN = 10;
    private static final double SQUARE_FADES = 0.6;
    private static final double RISE_FOR = 0.7;
    /** Seconds in which the energy fills the stone, as drawn: it still climbs while he leans back. */
    private static final double FILLS_THE_BLOCK = 0.72;
    private static final double FILLS_THE_CHUNK = 0.92;
    /** The big chunk breaks into so many large pieces besides the small ones. */
    private static final int LARGE_PIECES = 4;
    private static final double PIECES_LIE = 1.3;
    private static final double PIECES_FALL = 16.0;
    private static final double RING_LASTS = 0.26;
    private static final double FLOOR_WITHIN = 8.0;
    /** Seconds until a piece is about on the ground. */
    private static final double COMES_DOWN_IN = 0.5;
    /** The clocks of the clip and of this picture may differ by so much, in seconds. */
    private static final double LEAVES_ABOUT = 0.15;

    /** @param at how much of the stone has to be charged before it is seen, 0 to 1 */
    private record Vein(Vec3 from, Vec3 to, double at) {}

    private record Lost(Vec3 from, FlyingPiece piece, float born) {}

    /** @param floor how high the ground is where it comes down */
    private record Piece(Vec3 from, FlyingPiece piece, double size, double floor, BlockState block) {}

    private static final Map<RubbleStone, RubbleEnergy> SEEN = new HashMap<>();

    private final RubbleStone stone;
    private final boolean isChunk;
    private final double side;
    private final double height;
    private final List<Vein> veins = new ArrayList<>();
    private final List<Lost> lost = new ArrayList<>();
    private final List<Piece> pieces = new ArrayList<>();
    private final RandomSource random;
    /** The corner of the square on the floor with the least x and z, and its edge; none when nobody knows where it was. */
    @Nullable private Vec3 square;
    private final double squareEdge;
    private RubbleStone.Stage stage = RubbleStone.Stage.TORN;
    private float chargedAt = Float.MAX_VALUE;
    /** He has been seen to pay for it. */
    private boolean isPaidFor;
    private float lostLast;
    private float brokenAt = Float.MAX_VALUE;
    private Vec3 middle;
    private Vec3 way = UP;
    private int light;
    @Nullable private Scatter thrown;

    /** This stone is drawn in this picture. */
    static void isSeen(RubbleStone stone) {
        if (EffectSwitches.RUBBLE.isOn() && !SEEN.containsKey(stone)) {
            RubbleEnergy energy = new RubbleEnergy(stone);
            if (DrawnEffects.start(energy, 0.0F)) {
                SEEN.put(stone, energy);
            }
        }
    }

    /** The world is left. */
    static void forgetAll() {
        SEEN.clear();
    }

    private RubbleEnergy(RubbleStone stone) {
        this.stone = stone;
        this.isChunk = stone.form() == RubbleForm.CHUNK;
        this.side = isChunk ? RubbleStoneRenderer.EDGE_IN_THE_CHUNK : RubbleStoneRenderer.EDGE_OF_THE_BLOCK / 2.0;
        this.height = isChunk ? RubbleStoneRenderer.EDGE_IN_THE_CHUNK / 2.0 : RubbleStoneRenderer.EDGE_OF_THE_BLOCK / 2.0;
        this.random = RandomSource.create(stone.getId() * 7919L);
        this.squareEdge = isChunk ? 2.0 : 1.0;
        this.middle = stone.position();
        for (int which = 0; which < 4; which++) {
            veinsOn(which);
        }
        // The lower side fills first and the upper one last.
        for (int i = isChunk ? 7 : 3; i > 0; i--) {
            veinAcross(-height - STANDS_OUT, 0.0, 0.2);
            veinAcross(height + STANDS_OUT, 0.8, 0.98);
        }
        tornFrom();
    }

    /** Where he tore it out: the same place as on the server ({@code energy/skills/Rubble}), as far as this client knows it. */
    private void tornFrom() {
        Entity owner = stone.owner();
        LivingEntityPatch<?> patch = owner == null || stone.stage() != RubbleStone.Stage.TORN || stone.tickCount > JUST_TORN ? null : EpicFightCapabilities.getEntityPatch(owner, LivingEntityPatch.class);
        if (patch == null || !owner.onGround()) {
            return;
        }
        BlockPos copied = Rubble.groundAt(owner, patch.getYRot(), stone.form());
        // On a path or a carpet the block under it was copied, and the square lies on what is seen there.
        BlockPos seen = topOf(copied.above()) > 0.0 && topOf(copied.above()) <= 1.0 ? copied.above() : copied;
        double top = seen.getY() + topOf(seen);
        if (top > owner.getY() + 0.6) {
            return;
        }
        Vec3 place = owner.position().add(Vec3.directionFromRotation(0.0F, patch.getYRot()).scale(stone.form().tornAhead()));
        square = isChunk ? new Vec3(Math.round(place.x) - 1.0, top, Math.round(place.z) - 1.0) : new Vec3(seen.getX(), top, seen.getZ());
    }

    /** How high the ground in this block is, 0 where there is none. */
    private double topOf(BlockPos place) {
        VoxelShape shape = stone.level().getBlockState(place).getCollisionShape(stone.level(), place);
        return shape.isEmpty() ? 0.0 : shape.max(Direction.Axis.Y);
    }

    /** Veins that grow from the lower edge of one of its sides upwards and fork. */
    private void veinsOn(int which) {
        int trunks = isChunk ? 4 : 2;
        for (int i = 0; i < trunks; i++) {
            double along = side * (2.0 * (i + 0.5) / trunks - 1.0) + between(-0.10, 0.10);
            double up = -height;
            double ends = height * between(0.35, 0.95);
            while (up < ends) {
                double nextAlong = Mth.clamp(along + between(-0.13, 0.13), -side, side);
                double nextUp = up + STEP * between(0.7, 1.3);
                vein(which, along, up, nextAlong, nextUp);
                if (random.nextInt(2) == 0) {
                    double forks = Mth.clamp(nextAlong + (random.nextBoolean() ? 1.0 : -1.0) * between(0.12, 0.22), -side, side);
                    vein(which, nextAlong, nextUp, forks, nextUp + between(0.02, 0.12));
                }
                along = nextAlong;
                up = nextUp;
            }
        }
    }

    /** One that runs from an edge across the upper or the lower side. */
    private void veinAcross(double up, double begins, double ends) {
        Vec3 from = on(random.nextInt(4), between(-side, side), 0.0).multiply(1.0, 0.0, 1.0);
        Vec3 inwards = from.reverse().normalize();
        int steps = isChunk ? 6 : 4;
        for (int i = 0; i < steps; i++) {
            Vec3 to = from.add(inwards.scale(STEP)).add(between(-0.12, 0.12), 0.0, between(-0.12, 0.12));
            to = new Vec3(Mth.clamp(to.x, -side, side), 0.0, Mth.clamp(to.z, -side, side));
            veins.add(new Vein(from.add(0.0, up, 0.0), to.add(0.0, up, 0.0), begins + (ends - begins) * i / steps));
            from = to;
        }
    }

    private void vein(int which, double along, double up, double nextAlong, double nextUp) {
        veins.add(new Vein(on(which, along, up), on(which, nextAlong, Math.min(height, nextUp)), (up + height) / (2.0 * height)));
    }

    /** A place on one of its four sides, in the stone's own space. */
    private Vec3 on(int which, double along, double up) {
        double out = side + STANDS_OUT;
        return switch (which) {
            case 0 -> new Vec3(along, up, out);
            case 1 -> new Vec3(along, up, -out);
            case 2 -> new Vec3(out, up, along);
            default -> new Vec3(-out, up, along);
        };
    }

    private double between(double least, double most) {
        return least + (most - least) * random.nextDouble();
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (!EffectSwitches.RUBBLE.isOn() || stone.level() != Minecraft.getInstance().level) {
            SEEN.remove(stone);
            return false;
        }
        if (brokenAt == Float.MAX_VALUE && stone.isRemoved()) {
            breaks(seconds);
        }
        boolean broken = brokenAt != Float.MAX_VALUE;
        if (!broken) {
            inTheStone(brush, seconds, partialTick);
        }
        double after = broken ? seconds - brokenAt : 0.0;
        onTheFloor(brush, seconds, 1.0 - after / SQUARE_FADES);
        lost.removeIf(one -> seconds - one.born() >= one.piece().seconds());
        for (Lost one : lost) {
            double age = seconds - one.born();
            brush.block(one.piece().at(one.from(), age, 1.0, 5.0), 0.07 * (1.0 - age / one.piece().seconds()), new Quaternionf().rotationXYZ(one.piece().turn() + (float) age * 5.0F, one.piece().turn(), 0.0F), EffectColors.CURSED_ENERGY);
        }
        if (!broken) {
            return true;
        }
        if (stage == RubbleStone.Stage.FLYING) {
            brush.energyRing(middle, way, after / RING_LASTS, 0.25, isChunk ? 1.7 : 1.1, 0.30);
        }
        boolean goesOn = thrown != null && thrown.draw(brush, after) || after < SQUARE_FADES;
        for (Piece piece : pieces) {
            goesOn |= lies(brush, piece, after);
        }
        return goesOn;
    }

    private void inTheStone(Brush brush, float seconds, float partialTick) {
        PoseStack pose = new PoseStack();
        if (!RubbleStoneRenderer.puts(pose, stone, partialTick)) {
            return;
        }
        stage = stone.stage();
        Matrix4f turned = pose.last().pose();
        Vec3 at = stone.getPosition(partialTick);
        middle = inTheWorld(turned, at, Vec3.ZERO);
        if (stage == RubbleStone.Stage.TORN) {
            return;
        }
        chargedAt = Math.min(chargedAt, seconds);
        if (stage == RubbleStone.Stage.CHARGED) {
            if (isPaidFor) {
                BurningBody.isStillUsing(stone.owner());
            } else {
                isPaidFor = true;
                BurningBody.uses(stone.owner(), false);
            }
            VioletLimbs.work(stone.owner());
        }
        double charged = stage == RubbleStone.Stage.FLYING ? 1.0 : Math.min(1.0, (seconds - chargedAt) / (isChunk ? FILLS_THE_CHUNK : FILLS_THE_BLOCK));
        double wide = isChunk ? 0.050 : 0.036;
        for (Vein vein : veins) {
            if (vein.at() <= charged) {
                // While it charges its tips glow; then a light runs up through it now and then.
                boolean tip = charged < 1.0 && charged - vein.at() < GLOWS;
                boolean lit = charged >= 1.0 && ((seconds * 1.6 - vein.at()) % 1.0 + 1.0) % 1.0 < 0.16;
                brush.bar(inTheWorld(turned, at, vein.from()), inTheWorld(turned, at, vein.to()), wide, wide * 0.8, EffectColors.CURSED_ENERGY, tip ? 2 : lit ? 1 : 0);
            }
        }
        edges(brush, turned, at, wide * 0.7, charged);
        RandomSource now = RandomSource.create((long) (seconds * SPARKS_A_SECOND) * 341873128712L + stone.getId());
        now.nextFloat();
        for (int i = 0; i < SPARKS; i++) {
            Vein vein = veins.get(now.nextInt(veins.size()));
            if (vein.at() <= charged) {
                brush.block(inTheWorld(turned, at, vein.to().scale(1.06)), isChunk ? 0.08 : 0.06, new Quaternionf().rotationXYZ(i, now.nextFloat() * 6.0F, 0.0F), EffectColors.WHITE);
            }
        }
        if (stage == RubbleStone.Stage.FLYING) {
            way = stone.getDeltaMovement().lengthSqr() > 0.0 ? stone.getDeltaMovement().normalize() : way;
            if (seconds - lostLast >= LOSES_ONE_EVERY) {
                lostLast = seconds;
                lost.add(new Lost(inTheWorld(turned, at, veins.get(random.nextInt(veins.size())).to()), new FlyingPiece(new Vec3(between(-0.6, 0.6), between(-0.2, 0.8), between(-0.6, 0.6)), (float) between(0.25, 0.45), random.nextFloat() * 6.0F), seconds));
            }
        }
    }

    /** Its edges light up with it, from below. */
    private void edges(Brush brush, Matrix4f turned, Vec3 at, double wide, double charged) {
        double upTo = height * (2.0 * charged - 1.0);
        for (int i = 0; i < 4; i++) {
            double x = i < 2 ? side : -side;
            double z = i == 0 || i == 3 ? side : -side;
            double nextX = i == 0 || i == 3 ? side : -side;
            double nextZ = i < 2 ? -side : side;
            brush.bar(inTheWorld(turned, at, new Vec3(x, -height, z)), inTheWorld(turned, at, new Vec3(x, upTo, z)), wide, wide, EffectColors.CURSED_ENERGY, 0);
            for (double y : charged < 1.0 ? new double[] {-height} : new double[] {-height, height}) {
                brush.bar(inTheWorld(turned, at, new Vec3(x, y, z)), inTheWorld(turned, at, new Vec3(nextX, y, nextZ)), wide, wide, EffectColors.CURSED_ENERGY, 0);
            }
        }
    }

    private static Vec3 inTheWorld(Matrix4f turned, Vec3 at, Vec3 place) {
        return at.add(new Vec3(turned.transformPosition(place.toVector3f(), new Vector3f())));
    }

    /** The square the copy came from, with cracks round it. Small violet blocks rise from it as the stone comes loose. */
    private void onTheFloor(Brush brush, float seconds, double share) {
        if (square == null || share <= 0.0) {
            return;
        }
        Vec3 corner = square.add(0.0, 0.02, 0.0);
        double grown = Math.min(1.0, seconds / 0.08);
        brush.onTheFloor(EffectSheet.cracks(seconds < 0.3), corner.add(squareEdge / 2.0, -0.005, squareEdge / 2.0), EffectSheet.CRACKS_BLOCKS * (isChunk ? 1.25 : 0.80) * grown * Math.min(1.0, share * 2.0));
        Vec3[] corners = {corner, corner.add(squareEdge, 0.0, 0.0), corner.add(squareEdge, 0.0, squareEdge), corner.add(0.0, 0.0, squareEdge)};
        int blocks = FlyingPiece.asMany(isChunk ? 5 : 3);
        for (int i = 0; i < corners.length; i++) {
            Vec3 from = corners[i];
            Vec3 to = corners[(i + 1) % corners.length];
            brush.bar(from, to, 0.045 * share, 0.045 * share, EffectColors.CURSED_ENERGY, seconds < 0.25 ? 2 : 0);
            for (int k = 0; k < blocks && seconds < RISE_FOR; k++) {
                double late = 0.03 * ((i * 3 + k * 5) % 7);
                double age = (seconds - late) / (RISE_FOR - 0.2);
                if (age > 0.0 && age < 1.0) {
                    brush.block(from.lerp(to, (k + 0.5) / blocks).add(0.0, 0.05 + 0.65 * age, 0.0), 0.075 * (1.0 - age), new Quaternionf().rotationXYZ((float) age * 3.0F, i + k, 0.0F), EffectColors.CURSED_ENERGY);
                }
            }
        }
    }

    /** It is gone: it broke in the air or fell to pieces in his hands. */
    private void breaks(float seconds) {
        brokenAt = seconds;
        SEEN.remove(stone);
        Entity owner = stone.owner();
        Vec3 ahead = owner == null ? Vec3.ZERO : Vec3.directionFromRotation(0.0F, owner.getYRot());
        if (stone.stage() == RubbleStone.Stage.FLYING && stone.getDeltaMovement().lengthSqr() > 0.0) {
            // The picture is behind the server, which broke it somewhere on its next step.
            stage = RubbleStone.Stage.FLYING;
            Vec3 step = stone.getDeltaMovement();
            way = step.normalize();
            HitResult hits = clip(stone.position(), stone.position().add(step));
            middle = hits.getType() == HitResult.Type.MISS ? stone.position().add(step.scale(0.5)) : hits.getLocation().subtract(way.scale(0.1));
        } else if (stage == RubbleStone.Stage.CHARGED && seconds - chargedAt > stone.form().releases() - stone.form().charges() - LEAVES_ABOUT) {
            // An enemy who stands near was hit in its first tick, before anybody was told that it flies.
            stage = RubbleStone.Stage.FLYING;
            way = ahead.lengthSqr() > 0.0 ? ahead : way;
            middle = middle.add(ahead);
        }
        if (square != null && middle.y < square.y + height) {
            middle = new Vec3(middle.x, square.y + height, middle.z); // Half in the ground still.
        }
        BlockPos place = BlockPos.containing(middle);
        light = LevelRenderer.getLightColor(stone.level(), place);
        BlockState ground = stone.ground();
        BlockState under = ground.is(BlockTags.DIRT) ? Blocks.DIRT.defaultBlockState() : ground;
        boolean flew = stage == RubbleStone.Stage.FLYING;
        if (stage != RubbleStone.Stage.TORN) {
            thrown = Scatter.of(middle, floorUnder(middle), flew ? way.reverse().add(0.0, 0.8, 0.0).normalize() : UP, isChunk ? 34 : 20, flew ? 5.0 : 2.0, 0.11, 0.7, EffectColors.CURSED_ENERGY, random);
        }
        int most = FlyingPiece.asMany(isChunk ? 14 : 8);
        for (int i = 0; i < most; i++) {
            boolean large = isChunk && i < LARGE_PIECES;
            double size = large ? between(0.72, 0.84) : isChunk ? between(0.26, 0.44) : between(0.20, 0.40);
            Vec3 from = middle.add(between(-side, side) * 0.6, between(-height, height) * 0.6, between(-side, side) * 0.6);
            // To all sides and on with the throw, not back at him.
            double angle = i * 2.399;
            double fast = large ? between(3.0, 4.5) : between(0.8, 2.6);
            Vec3 aside = new Vec3(Math.cos(angle) * fast, 0.0, Math.sin(angle) * fast).add(flew ? way.multiply(1.6, 0.0, 1.6) : Vec3.ZERO);
            double up = between(1.0, 3.4);
            // A wall takes the speed from it. So far it comes in about the time it needs to fall.
            Vec3 lands = from.add(aside.scale(COMES_DOWN_IN));
            if (clip(middle, from).getType() != HitResult.Type.MISS) {
                from = middle;
            }
            if (clip(from, lands).getType() != HitResult.Type.MISS) {
                aside = aside.scale(-0.15);
                lands = from.add(aside.scale(COMES_DOWN_IN));
            }
            double floor = floorUnder(lands);
            from = new Vec3(from.x, Math.max(from.y, floor + size / 2.0), from.z);
            pieces.add(new Piece(from, new FlyingPiece(aside.add(0.0, up, 0.0), (float) (PIECES_LIE * between(0.8, 1.2)), random.nextFloat() * 6.0F), size, floor, i % 2 == 0 ? ground : under));
        }
    }

    private HitResult clip(Vec3 from, Vec3 to) {
        return stone.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, stone));
    }

    /** How high the ground under this place is; endlessly far down where none is near: then what falls goes on falling. */
    private double floorUnder(Vec3 place) {
        HitResult below = clip(place, place.subtract(0.0, FLOOR_WITHIN, 0.0));
        return below.getType() == HitResult.Type.MISS ? Double.NEGATIVE_INFINITY : below.getLocation().y;
    }

    /** @return whether it is still seen */
    private boolean lies(Brush brush, Piece piece, double after) {
        double left = piece.piece().seconds() - after;
        if (left <= 0.0) {
            return false;
        }
        double size = piece.size() * Math.min(1.0, left / 0.25);
        Vec3 place = piece.piece().at(piece.from(), after, 0.8, PIECES_FALL);
        double rests = piece.floor() + size / 2.0;
        // How long it was in the air: from then on it neither moves nor turns.
        double up = piece.piece().speed().y;
        double falls = Math.min(after, (up + Math.sqrt(up * up + 2.0 * PIECES_FALL * Math.max(0.0, piece.from().y - rests))) / PIECES_FALL);
        Vec3 aside = piece.piece().at(piece.from(), falls, 0.8, PIECES_FALL);
        boolean lies = place.y <= rests || falls < after;
        Quaternionf turned = lies ? new Quaternionf().rotationY(piece.piece().turn()) : new Quaternionf().rotationXYZ(piece.piece().turn() + (float) after * 6.0F, piece.piece().turn(), 0.0F);
        brush.gameBlock(piece.block(), stone.level(), new Vec3(aside.x, lies ? rests : place.y, aside.z), size, turned, light);
        return true;
    }
}
