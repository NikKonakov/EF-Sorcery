package com.sorcery.epicfightsorcery.client.fx;

import com.mojang.math.Axis;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.FastColor;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A blow with Focus goes straight through a tiny mob ({@code combat/special/TornApart}): a jagged slit of light for a blink, then two halves turn
 * their torn sides, violet with cursed energy, to whoever struck, go on with the blow and fall into pieces. It is his own model that is torn, no blood, and it is
 * over in about a second: in a crowd it says that the blow was not stopped, and is no show of its own.
 * <p>
 * He is torn in the plane the limb moves in: a fist parts him left and right, a round kick above and below. So from behind the fighter, whose body
 * hides the mob, both halves come out beside him.
 */
public final class TornMob implements DrawnEffect {

    /** More at once are only a heap: the oldest go. */
    private static final int MOST = 4;
    /** Seconds: he stands with the slit in him, then the halves part. */
    private static final double SLIT = 0.05;
    private static final double OPENS = 0.13;
    /** So long the torn sides glow; the light goes out block by block. */
    private static final double GLOWS = 0.55;
    private static final double LASTS_LEAST = 0.55;
    private static final double LASTS_MORE = 0.35;
    /** One piece sets out later than another by up to so many seconds. */
    private static final double LATE = 0.05;
    private static final double DRAG = 1.6;
    private static final double FALLS = 10.4;
    private static final double TURNS_SLOWER = 2.2;
    /** From this share of its time on a piece gets smaller. */
    private static final double SHRINKS_FROM = 0.55;
    /** The edge of a piece, about, in blocks, and how many of them there are each way. */
    private static final double PIECE = 0.34;
    private static final int PIECES_LEAST = 2;
    private static final int PIECES_MOST = 3;
    /** Blocks of light across the longer edge of the torn side. */
    private static final int LIGHTS_ACROSS = 8;
    /** So far before the torn side lies its light, in blocks. */
    private static final double BEFORE = 0.004;
    private static final int THREADS = 4;
    private static final double THREAD = 0.05;
    /** His inside is as dark as this share of his skin. */
    private static final int INSIDE = 0xFF9E9E9E;
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

    private static final Deque<TornMob> SHOWN = new ArrayDeque<>();

    /** A small block of light on a torn side: where layers of his model lie over each other, they have the same ones. @param goesOut 0 = with the first ones, 1 = with the last */
    private record Light(List<Vec3> corners, int color, double goesOut) {}

    /**
     * Places are measured from his feet, before anything has moved.
     *
     * @param half    1 or -1: the half it belongs to
     * @param tumbles radians a second round each axis of the world
     */
    private record Piece(List<MobSkin> layers, List<Light> lights, Vec3 middle, int half, Vec3 speed, Vector3f tumbles, double lasts, double late) {}

    /** One tooth of the slit. */
    private record Tooth(Vec3 middle, Vector3f size) {}

    /** @param from the share of the torn side at which it hangs @param snaps so much of the opening it holds */
    private record Thread(Vec3 from, double snaps) {}

    /** How the halves part. @param apart and {@code on}: blocks, for a mob a block wide @param turn radians @param speed of the pieces */
    private record Parting(double apart, double on, double turn, double speed) {}

    private static final Parting BY_THE_FIST = new Parting(1.35, 0.80, 0.95, 5.0);
    /** His leg is long and goes on to the side: so do they. */
    private static final Parting BY_THE_FOOT = new Parting(0.80, 1.45, 0.75, 12.0);

    private final ClientLevel level;
    private final Vec3 feet;
    private final double floor;
    private final int light;
    private final Parting parting;
    /** From one half to the other, the way of the blow, and across both. */
    private final Vec3 apart;
    private final Vec3 way;
    private final Vec3 across;
    /** From his feet. */
    private final Vec3 middle;
    private final double wide;
    /** The torn sides turn there. */
    private final Vec3 toTheFighter;
    private final Quaternionf turned;
    private final List<Piece> pieces = new ArrayList<>();
    private final List<Tooth> teeth = new ArrayList<>();
    private final List<Thread> threads = new ArrayList<>();
    private final Scatter sparks;
    private boolean isOver;
    /** When it was drawn first. Its message may come just before a tick, and then the slit would be over before anybody saw it. */
    private float began = Float.NaN;

    /**
     * He is still in the world here, and is taken out of it right after this.
     *
     * @param striker where the fighter stands
     * @param foot    the foot has met him, and not the fist
     */
    static void at(ClientLevel level, LivingEntity mob, Vec3 striker, Vec3 way, boolean foot, int seed) {
        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        int light = Minecraft.getInstance().getEntityRenderDispatcher().getPackedLightCoords(mob, partialTick);
        List<MobSkin> skins = EffectSwitches.TORN_MOBS.isOn() && way.lengthSqr() > 0.0 ? MobSkin.of(mob, partialTick, light) : List.of();
        // One that nobody has seen yet does not go for another: then so many are torn by one blow.
        boolean tooMany = SHOWN.size() == MOST && Float.isNaN(SHOWN.getFirst().began);
        TornMob torn = skins.isEmpty() || tooMany ? null : new TornMob(level, mob.getPosition(partialTick), light, skins, striker, way, foot, RandomSource.create(seed));
        if (torn == null || !DrawnEffects.start(torn, partialTick)) {
            mob.handleEntityEvent(EntityEvent.POOF); // What the game shows when a body goes.
            return;
        }
        SHOWN.addLast(torn);
        if (SHOWN.size() > MOST) {
            SHOWN.removeFirst().isOver = true;
        }
    }

    /** Is one to be seen right now that a foot, or a fist, has met? For the check of the game. */
    public static boolean isSeen(boolean foot) {
        return SHOWN.stream().anyMatch(torn -> torn.parting == (foot ? BY_THE_FOOT : BY_THE_FIST));
    }

    /** The world is left. */
    static void forgetAll() {
        SHOWN.clear();
    }

    private TornMob(ClientLevel level, Vec3 feet, int light, List<MobSkin> skins, Vec3 striker, Vec3 way, boolean foot, RandomSource random) {
        this.level = level;
        this.feet = feet;
        this.light = light;
        parting = foot ? BY_THE_FOOT : BY_THE_FIST;
        Vec3 flat = new Vec3(way.x, 0.0, way.z);
        apart = foot ? UP : flat.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : flat.cross(UP).normalize();
        this.way = across(way, apart);
        across = this.way.cross(apart);
        toTheFighter = across(striker.subtract(feet), apart);
        turned = new Quaternionf().setFromNormalized(new Matrix3f(apart.toVector3f(), across.toVector3f(), this.way.toVector3f()));

        double[] from = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
        double[] to = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        Vec3[] axes = {apart, across, this.way};
        skins.forEach(skin -> skin.boxes().forEach(box -> box.sides().forEach(side -> side.corners().forEach(corner -> {
            for (int i = 0; i < axes.length; i++) {
                from[i] = Math.min(from[i], corner.at().dot(axes[i]));
                to[i] = Math.max(to[i], corner.at().dot(axes[i]));
            }
        }))));
        wide = to[0] - from[0];
        middle = apart.scale((from[0] + to[0]) / 2.0).add(across.scale((from[1] + to[1]) / 2.0)).add(this.way.scale((from[2] + to[2]) / 2.0));
        double below = BlocksOnTheFloor.floorAt(level, feet.add(middle), 0.5, 8.0);
        floor = Double.isNaN(below) ? feet.y - 8.0 : below;

        double block = Math.max(to[1] - from[1], to[2] - from[2]) / LIGHTS_ACROSS;
        int rows = pieces(to[1] - from[1]);
        int columns = pieces(to[2] - from[2]);
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                // The two halves have teeth: what was cut would be smooth.
                double jag = wide * (0.07 + 0.05 * random.nextDouble()) * ((row + column) % 2 == 0 ? 1.0 : -1.0);
                double tears = (from[0] + to[0]) / 2.0 + jag;
                double[] high = {from[1] + (to[1] - from[1]) * row / rows, from[1] + (to[1] - from[1]) * (row + 1) / rows};
                double[] deep = {from[2] + (to[2] - from[2]) * column / columns, from[2] + (to[2] - from[2]) * (column + 1) / columns};
                teeth.add(new Tooth(apart.scale(tears).add(across.scale((high[0] + high[1]) / 2.0)).add(this.way.scale((deep[0] + deep[1]) / 2.0)),
                    new Vector3f(0.0F, (float) (high[1] - high[0]), (float) (deep[1] - deep[0]))));
                for (int half = -1; half <= 1; half += 2) {
                    List<MobSkin> layers = new ArrayList<>();
                    for (MobSkin skin : skins) {
                        List<Solid> boxes = new ArrayList<>();
                        for (Solid box : skin.boxes()) {
                            Solid part = box.upTo(apart.scale(-half), -half * tears, Solid.Kind.TORN);
                            part = row == 0 ? part : cut(part, across.reverse(), -high[0]);
                            part = row == rows - 1 ? part : cut(part, across, high[1]);
                            part = column == 0 ? part : cut(part, this.way.reverse(), -deep[0]);
                            part = column == columns - 1 ? part : cut(part, this.way, deep[1]);
                            if (part != null) {
                                boxes.add(part);
                            }
                        }
                        if (!boxes.isEmpty()) {
                            layers.add(new MobSkin(skin.type(), skin.color(), boxes));
                        }
                    }
                    if (!layers.isEmpty()) {
                        pieces.add(piece(layers, half, from, block, foot, random));
                    }
                }
            }
        }
        for (int i = FlyingPiece.asMany(THREADS); i > 0; i--) {
            threads.add(new Thread(across.scale((random.nextDouble() - 0.5) * 0.76 * (to[1] - from[1])).add(this.way.scale((random.nextDouble() - 0.5) * 0.76 * (to[2] - from[2]))), 0.45 + 0.55 * random.nextDouble()));
        }
        sparks = Scatter.of(feet.add(middle), floor, this.way, 8, 3.2, 0.08, 0.35, EffectColors.CURSED_ENERGY, random);
    }

    /** How many pieces lie side by side here; fewer with fewer particles in the game's settings. */
    private static int pieces(double blocks) {
        return Math.clamp(Math.round(blocks / PIECE), PIECES_LEAST, Math.max(PIECES_LEAST, FlyingPiece.asMany(PIECES_MOST)));
    }

    private static Solid cut(Solid box, Vec3 across, double far) {
        return box == null ? null : box.upTo(across, far, Solid.Kind.INSIDE);
    }

    /** What is left of a direction without its part along the axis, one block long; any way across when nothing is. */
    private static Vec3 across(Vec3 direction, Vec3 axis) {
        Vec3 left = direction.subtract(axis.scale(direction.dot(axis)));
        return left.lengthSqr() > 1.0E-6 ? left.normalize() : Math.abs(axis.y) < 0.9 ? UP : new Vec3(0.0, 0.0, 1.0);
    }

    private Piece piece(List<MobSkin> layers, int half, double[] from, double block, boolean foot, RandomSource random) {
        double[] least = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
        double[] most = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        List<Light> lights = new ArrayList<>();
        for (MobSkin layer : layers) {
            for (Solid box : layer.boxes()) {
                for (Solid.Side side : box.sides()) {
                    for (Solid.Corner corner : side.corners()) {
                        double[] at = {corner.at().x, corner.at().y, corner.at().z};
                        for (int i = 0; i < at.length; i++) {
                            least[i] = Math.min(least[i], at[i]);
                            most[i] = Math.max(most[i], at[i]);
                        }
                    }
                    if (side.kind() == Solid.Kind.TORN) {
                        lightsOn(side, from, block, half, lights);
                    }
                }
            }
        }
        Vec3 speed = way.scale(parting.speed() * (0.35 + 0.95 * random.nextDouble()))
            .add(apart.scale(half * (foot ? 0.2 + random.nextDouble() : 0.6 + 2.6 * random.nextDouble())))
            .add(1.1 * random.nextGaussian(), foot ? 2.2 * random.nextDouble() - 0.6 : 0.2 + 2.8 * random.nextDouble(), 1.1 * random.nextGaussian());
        return new Piece(layers, lights, new Vec3((least[0] + most[0]) / 2.0, (least[1] + most[1]) / 2.0, (least[2] + most[2]) / 2.0), half, speed,
            new Vector3f(random.nextFloat() - 0.5F, random.nextFloat() - 0.5F, random.nextFloat() - 0.5F).mul(14.0F),
            LASTS_LEAST + LASTS_MORE * random.nextDouble(), LATE * random.nextDouble());
    }

    /** The torn side in small blocks of light, in one grid over the whole of it. */
    private void lightsOn(Solid.Side side, double[] from, double block, int half, List<Light> lights) {
        Vec3 before = apart.scale(-half * BEFORE);
        List<Vec3> nowhere = new ArrayList<>();
        for (int row = 0; row <= LIGHTS_ACROSS; row++) {
            List<Solid.Corner> line = strip(side.corners(), across, from[1] + row * block, block, nowhere);
            for (int column = 0; column <= LIGHTS_ACROSS && line.size() >= 3; column++) {
                List<Solid.Corner> tile = strip(line, way, from[2] + column * block, block, nowhere);
                if (tile.size() >= 3) {
                    RandomSource random = RandomSource.create(row * 31L + column * 17L + half);
                    random.nextInt();
                    double bright = random.nextDouble();
                    lights.add(new Light(tile.stream().map(corner -> corner.at().add(before)).toList(), EffectColors.CURSED_ENERGY.at(bright > 0.80 ? 4 : bright > 0.35 ? 3 : 2), random.nextDouble()));
                }
            }
        }
    }

    private static List<Solid.Corner> strip(List<Solid.Corner> corners, Vec3 way, double from, double wide, List<Vec3> nowhere) {
        return Solid.clip(Solid.clip(corners, way, from + wide, nowhere), way.reverse(), -from, nowhere);
    }

    @Override
    public boolean draw(Brush brush, float sinceTheMessage, float partialTick) {
        began = Float.isNaN(began) ? sinceTheMessage : began;
        float seconds = sinceTheMessage - began;
        if (isOver || Minecraft.getInstance().level != level || !EffectSwitches.TORN_MOBS.isOn() || seconds >= SLIT + OPENS + LATE + LASTS_LEAST + LASTS_MORE) {
            SHOWN.remove(this);
            return false;
        }
        double opened = seconds - SLIT;
        for (Piece piece : pieces) {
            draws(brush, piece, opened);
        }
        if (opened < 0.0) {
            double gap = wide * (0.02 + 0.05 * seconds / SLIT);
            for (Tooth tooth : teeth) {
                Vec3 at = feet.add(tooth.middle());
                // The white one is longer and thinner, so that each looks out of the other.
                brush.block(at, new Vector3f(tooth.size()).add((float) gap + 0.05F, 0.14F, 0.14F), turned, EffectColors.CURSED_ENERGY, 0);
                brush.block(at, new Vector3f(tooth.size()).add((float) gap, 0.22F, 0.22F), turned, EffectColors.WHITE, 4);
            }
        } else {
            for (Thread thread : threads) {
                double held = opened / (OPENS * thread.snaps());
                if (held < 1.0) {
                    brush.bar(onHalf(thread.from().add(middle), -1, opened), onHalf(thread.from().add(middle), 1, opened), THREAD * (1.0 - 0.7 * held), THREAD * (1.0 - 0.7 * held), EffectColors.CURSED_ENERGY, 2);
                }
            }
            sparks.draw(brush, opened);
        }
        return true;
    }

    /** Where a place on one half is now, in the world. */
    private Vec3 onHalf(Vec3 place, int half, double opened) {
        return feet.add(middle).add(goneBy(half, opened)).add(turn(turnOf(half, opened), place.subtract(middle)));
    }

    /** From 0 to 1: fast at first. */
    private static double openness(double opened) {
        return 1.0 - Math.pow(1.0 - Math.clamp(opened / OPENS, 0.0, 1.0), 1.6);
    }

    private Vec3 goneBy(int half, double opened) {
        double open = openness(opened);
        double size = Math.max(0.6, wide);
        return apart.scale(half * (0.05 * wide + (0.50 + 0.25 * size) * parting.apart() * open)).add(way.scale(parting.on() * open));
    }

    /** The torn side of a half looks at the other half; it turns away from there to the fighter. */
    private Quaternionf turnOf(int half, double opened) {
        Vec3 round = apart.scale(-half).cross(toTheFighter);
        return Axis.of(round.toVector3f()).rotation((float) (parting.turn() * openness(opened)));
    }

    private static Vec3 turn(Quaternionf by, Vec3 place) {
        return new Vec3(by.transform(place.toVector3f()));
    }

    private void draws(Brush brush, Piece piece, double opened) {
        double starts = OPENS + piece.late();
        double flies = Math.max(0.0, opened - starts);
        double size = Math.min(1.0, (piece.lasts() - flies) / (piece.lasts() * (1.0 - SHRINKS_FROM)));
        if (size <= 0.02) {
            return;
        }
        Vec3 place;
        Quaternionf turn;
        if (opened < 0.0) {
            place = feet.add(piece.middle()).add(apart.scale(piece.half() * wide * (0.01 + 0.04 * (1.0 + opened / SLIT))));
            turn = new Quaternionf();
        } else {
            double open = Math.min(opened, starts);
            place = onHalf(piece.middle(), piece.half(), open);
            turn = turnOf(piece.half(), open);
        }
        if (flies > 0.0) {
            place = place.add(piece.speed().scale((1.0 - Math.exp(-DRAG * flies)) / DRAG)).add(0.0, -FALLS * flies * flies / 2.0, 0.0);
            // It does not sink into the floor on which it lands. A mob that stood there may have begun a little lower.
            place = new Vec3(place.x, Math.max(place.y, Math.min(feet.y + piece.middle().y, floor + 0.12 * size)), place.z);
            float tumbled = (float) ((1.0 - Math.exp(-TURNS_SLOWER * flies)) / TURNS_SLOWER);
            turn = new Quaternionf().rotationXYZ(piece.tumbles().x * tumbled, piece.tumbles().y * tumbled, piece.tumbles().z * tumbled).mul(turn);
        }
        for (MobSkin layer : piece.layers()) {
            int inside = FastColor.ARGB32.multiply(layer.color(), INSIDE);
            for (Solid box : layer.boxes()) {
                for (Solid.Side side : box.sides()) {
                    List<Solid.Corner> corners = new ArrayList<>(side.corners().size());
                    for (Solid.Corner corner : side.corners()) {
                        corners.add(new Solid.Corner(moved(corner.at(), piece, place, turn, size), corner.u(), corner.v()));
                    }
                    brush.skin(layer.type(), corners, turn(turn, side.looks()), side.kind() == Solid.Kind.SKIN ? layer.color() : inside, light);
                }
            }
        }
        double dark = Math.max(0.0, opened) / GLOWS;
        for (Light block : piece.lights()) {
            // All of them are there for the first third of the time.
            if (dark < 0.35 + 0.65 * block.goesOut()) {
                List<Vec3> corners = new ArrayList<>(block.corners().size());
                for (Vec3 corner : block.corners()) {
                    corners.add(moved(corner, piece, place, turn, size));
                }
                brush.flat(corners, block.color());
            }
        }
    }

    private static Vec3 moved(Vec3 corner, Piece piece, Vec3 place, Quaternionf turn, double size) {
        return place.add(turn(turn, corner.subtract(piece.middle())).scale(size));
    }
}
