package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.cemoves.BareHandGuard;
import com.sorcery.epicfightsorcery.client.VanishView;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.types.GuardAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Cursed energy stands before his guard: while he guards and the skill key has been on in that guard, violet blocks run in from the ground and lock into a
 * wall before his forearms. A blow that the energy pays for turns the ones it meets white, and they fly off; the wall closes again. When
 * he lets go they lose their hold and drop.
 * <p>
 * It has no grey plates ({@link BlockedBlow}), for those say that his body alone has held. From his own eyes only what flies off is
 * drawn, or he would see nothing of the enemy.
 */
final class EnergyWall implements DrawnEffect {

    private static final double FARTHEST = 48.0;
    private static final int WIDE = 9;
    private static final int HIGH = 5;
    /** Blocks from one to the next, and how large each is. */
    private static final double APART = 0.143;
    private static final double SIZE = 0.131;
    private static final double DEEP = 0.06;
    /** Its sides bend back round him: blocks backwards for one block aside, squared. */
    private static final double BENDS = 0.80;
    private static final double BEFORE_THE_FISTS = 0.20;
    /** Seconds in which one runs in, and how much later the last one sets out. */
    private static final double RUNS_IN = 0.16;
    private static final double LATEST = 0.10;
    /** Seconds in which it stands on without his guard being seen: while a recoil shakes his arms the game does not tell that he guards. */
    private static final double HOLDS_ON = 0.45;
    private static final double LETS_GO = 0.05;
    private static final double DROPS = 0.35;
    private static final double FALLS = 6.0;
    /** A blow: how long the struck ones are white, when they stand there again, how far it pushes the wall and how wide it reaches, in blocks of the wall. */
    private static final double WHITE_FOR = 0.10;
    private static final double CLOSES_AFTER = 0.55;
    private static final double CLOSES_IN = 0.12;
    private static final double PUSHES = 0.09;
    private static final double TURNS_WHITE = 2.3;
    private static final double FLIES_OFF = 1.5;
    /** From behind him the middle is hidden by his body, so a blow is seen to land beside it. */
    private static final double BESIDE = 2.5;
    /** A wall that a blow calls has to be there at once. */
    private static final double AT_ONCE = -1.0;

    /**
     * One block of it.
     *
     * @param x      from the middle to his right
     * @param late   seconds after the first
     * @param angle  round him, where it leaves the ground
     * @param radius blocks from him, there
     */
    private record Stone(int x, int y, double late, double angle, double radius, double turns) {}

    private static final Map<Integer, EnergyWall> STANDING = new HashMap<>();

    private final AbstractClientPlayer player;
    private final LivingEntityPatch<?> patch;
    private final RandomSource random = RandomSource.create();
    private final List<Stone> stones = new ArrayList<>();
    private final List<Flight> flights = new ArrayList<>();
    /** When its first block set out. */
    private final double began;
    private double lastUp;
    /** When it lost its hold; or no time as yet. */
    private double dropsAt = Double.MAX_VALUE;
    /** A blow that is not yet taken up by a picture, and the last one. */
    private boolean isStruck;
    private double struckAt = -10.0;
    private double struckX;
    private double struckY;
    private float now;
    /** Where it stands, kept for the moment in which it drops. */
    private boolean hasStood;
    private Vec3 middle = Vec3.ZERO;
    private Vec3 ahead = new Vec3(0.0, 0.0, 1.0);

    private record Flight(Scatter thrown, float at) {}

    private EnergyWall(AbstractClientPlayer player, LivingEntityPatch<?> patch, double began) {
        this.player = player;
        this.patch = patch;
        this.began = began;
        for (int i = 0; i < WIDE * HIGH; i++) {
            int x = i % WIDE - WIDE / 2;
            int y = i / WIDE - HIGH / 2;
            // Without corners.
            if (Math.abs(x) < WIDE / 2 || Math.abs(y) < HIGH / 2) {
                stones.add(new Stone(x, y, LATEST * random.nextDouble(), i * 2.399, 0.55 + 0.4 * random.nextDouble(), 2.0 * random.nextDouble() - 1.0));
            }
        }
    }

    static void onClientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            STANDING.clear();
            return;
        }
        for (AbstractClientPlayer player : minecraft.level.players()) {
            if (!STANDING.containsKey(player.getId()) && player.distanceToSqr(minecraft.player) < FARTHEST * FARTHEST && SorceryPlayers.view(player).skillKey()) {
                LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
                if (patch != null && isUp(player, patch)) {
                    build(player, patch, 0.0);
                }
            }
        }
    }

    /**
     * Energy has paid for a blow that this one blocked.
     *
     * @return false when there is no picture of it, and the block has to be shown in another way
     */
    static boolean holds(@Nullable Entity somebody) {
        if (!(somebody instanceof AbstractClientPlayer player) || !EffectSwitches.ENERGY_WALL.isOn()) {
            return false;
        }
        EnergyWall wall = STANDING.get(player.getId());
        if (wall == null || wall.player != player || wall.dropsAt != Double.MAX_VALUE) {
            LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
            wall = patch == null ? null : build(player, patch, AT_ONCE);
        }
        if (wall == null) {
            return false;
        }
        wall.isStruck = true;
        return true;
    }

    /** The same for a shot, when a wall stands before him: what it is paid with is not told for those. */
    static boolean holdsAShot(@Nullable Entity somebody) {
        return somebody != null && STANDING.containsKey(somebody.getId()) && holds(somebody);
    }

    @Nullable
    private static EnergyWall build(AbstractClientPlayer player, LivingEntityPatch<?> patch, double began) {
        EnergyWall wall = new EnergyWall(player, patch, began);
        if (!DrawnEffects.start(wall, 0.0F)) {
            return null;
        }
        STANDING.put(player.getId(), wall);
        return wall;
    }

    private static boolean isUp(AbstractClientPlayer player, LivingEntityPatch<?> patch) {
        return EffectSwitches.ENERGY_WALL.isOn() && DrawnEffects.isThere(player) && SorceryPlayers.view(player).skillKey() && patch.currentCompositeMotion == LivingMotions.BLOCK
            && BareHandGuard.blocksWithArms(patch.getPrimaryItemCapability()) && SorceryConfig.GUARD.energyPays.get() && !DebtSigns.owes(player);
    }

    /** A blow or a shot has just shaken his arms, or is about to: a block and a parry have a clip for it. */
    private boolean recoils() {
        return patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof GuardAnimation;
    }

    /** The world is left. */
    static void forgetAll() {
        STANDING.clear();
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        now = seconds;
        if (!DrawnEffects.isThere(player)) {
            STANDING.remove(player.getId(), this);
            return false;
        }
        if (isUp(player, patch) || isStruck) {
            lastUp = seconds;
        }
        boolean drops = dropsAt != Double.MAX_VALUE;
        if (!drops && seconds - lastUp > (recoils() || seconds - struckAt < HOLDS_ON ? HOLDS_ON : LETS_GO)) {
            dropsAt = seconds;
            drops = true;
            // Whoever raises his guard again gets a new one.
            STANDING.remove(player.getId(), this);
        }
        // In the first picture in any case: a wall that drops has to have stood somewhere.
        if (!drops || !hasStood) {
            hasStood = true;
            stand(partialTick);
        }
        if (isStruck) {
            isStruck = false;
            struck();
        }
        boolean hidden = VanishView.isUnseen(patch) || BlackFlashView.hidesEnergy(player, partialTick);
        if (!hidden && !LimbPlace.isHisOwnView(player)) {
            wall(brush);
        }
        boolean flies = false;
        for (Flight flight : flights) {
            flies |= !hidden && flight.thrown().draw(brush, seconds - flight.at());
        }
        return flies || !drops || seconds - dropsAt < DROPS + LATEST * 2.0;
    }

    private void stand(float partialTick) {
        Pose pose = patch.getAnimator().getPose(partialTick);
        Vec3 fists = LimbPlace.seen(patch, pose, "Hand_R", new Vec3(0.0, LimbPlace.FIST, 0.0), partialTick)
            .lerp(LimbPlace.seen(patch, pose, "Hand_L", new Vec3(0.0, LimbPlace.FIST, 0.0), partialTick), 0.5);
        ahead = Vec3.directionFromRotation(0.0F, Mth.rotLerp(partialTick, patch.getYRotO(), patch.getYRot()));
        middle = fists.add(ahead.scale(BEFORE_THE_FISTS));
    }

    /** The blow meets the wall beside the middle, on one side or the other, and what it knocks out flies away from him. */
    private void struck() {
        struckAt = now;
        struckX = random.nextBoolean() ? BESIDE : -BESIDE;
        struckY = random.nextDouble() - 0.5;
        Vec3 right = GuardPieces.toTheRight(ahead);
        Vec3 place = at(struckX, struckY).add(ahead.scale(0.1));
        Vec3 way = right.scale(Math.signum(struckX) * 0.7).add(ahead.scale(0.5)).add(0.0, 0.45, 0.0).normalize();
        double floor = player.getY() + 0.01;
        flights.add(new Flight(Scatter.of(place, floor, way, 11, 3.6, 0.12, 0.60, EffectColors.CURSED_ENERGY, random), now));
        flights.add(new Flight(Scatter.of(place, floor, way, 9, 3.4, 0.08, 0.35, EffectColors.WHITE, random), now));
    }

    private Vec3 at(double x, double y) {
        double aside = x * APART;
        return middle.add(GuardPieces.toTheRight(ahead).scale(aside)).subtract(ahead.scale(BENDS * aside * aside)).add(0.0, y * APART, 0.0);
    }

    private void wall(Brush brush) {
        float yaw = (float) Mth.atan2(ahead.x, ahead.z);
        double sinceBlow = now - struckAt;
        double pushed = PUSHES * Math.exp(-sinceBlow * 9.0);
        Vec3 feet = player.position();
        for (Stone stone : stones) {
            double comes = (now - began - stone.late()) / RUNS_IN;
            if (comes <= 0.0) {
                continue;
            }
            Vec3 place = at(stone.x(), stone.y());
            double size = SIZE * Math.min(1.0, 0.35 + 0.65 * comes);
            float tumbles = 0.0F;
            if (comes < 1.0) {
                Vec3 ground = new Vec3(feet.x + Math.cos(stone.angle()) * stone.radius(), feet.y + 0.15, feet.z + Math.sin(stone.angle()) * stone.radius());
                place = ground.lerp(place, comes * comes * (3.0 - 2.0 * comes));
                tumbles = (float) ((1.0 - comes) * 4.0 * stone.turns());
            }
            double fromTheBlow = Math.hypot(stone.x() - struckX, stone.y() - struckY);
            boolean white = sinceBlow < WHITE_FOR && fromTheBlow < TURNS_WHITE;
            if (sinceBlow >= WHITE_FOR && fromTheBlow < FLIES_OFF) {
                size *= Math.clamp((sinceBlow - CLOSES_AFTER) / CLOSES_IN, 0.0, 1.0);
            }
            place = place.subtract(ahead.scale(pushed * Math.exp(-0.5 * fromTheBlow)));
            double falls = now - dropsAt - stone.late() * 2.0;
            if (falls > 0.0) {
                place = place.add(GuardPieces.toTheRight(ahead).scale(0.5 * stone.turns() * falls)).subtract(0.0, 0.5 * FALLS * 2.0 * falls * falls, 0.0);
                size *= 1.0 - falls / DROPS;
                tumbles += (float) (falls * 5.0 * stone.turns());
            }
            if (size > 0.01) {
                Quaternionf turned = new Quaternionf().rotationY(yaw).rotateX(tumbles).rotateZ(tumbles * 0.7F);
                // One in four is lighter, so that single blocks are seen and not a board.
                brush.block(place, new Vector3f((float) size, (float) size, (float) (DEEP * size / SIZE)), turned, white ? EffectColors.WHITE : EffectColors.CURSED_ENERGY,
                    white ? 1 : (stone.x() + 3 * stone.y() & 3) == 0 ? 0 : -1);
            }
        }
    }
}
