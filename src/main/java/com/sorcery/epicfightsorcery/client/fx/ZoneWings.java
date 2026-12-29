package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.VanishView;
import com.sorcery.epicfightsorcery.client.hitstop.HitStopClient;
import com.sorcery.epicfightsorcery.combat.flash.ZoneView;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The Zone, as everybody near sees it: ten black and red pieces on his body, one for each second that is left. What a piece is he chooses
 * himself ({@link ZoneShape}). They are the only clock of the Zone. A piece whose second is over crumbles, one that a blow takes is torn away, the last one breaks apart, and a
 * further Black Flash lets them grow again.
 * <p>
 * How much is left comes from what everybody is told of his Zone ({@code combat/flash/ZoneView}). Its clock stands while the picture of a further
 * Black Flash does, and so do they. In first person they are not seen: what is on his back stands behind his eyes.
 */
final class ZoneWings implements DrawnEffect {

    /** A longer Zone keeps the fan full until so many seconds are left. */
    private static final int MOST = 10;
    /** On the player's own back, with its switch on: whole, they stand before about a third of an enemy in front of him. */
    private static final double SMALLER = 0.62;
    /** Out of his back, behind the skin; behind armor or an elytra a little more. */
    private static final double BEHIND = 0.185;
    private static final double BEHIND_CLOTHES = 0.27;
    /** The pieces come after his body by about so many seconds. */
    private static final double COMES_AFTER = 0.05;
    private static final double GROWS = 0.08;
    private static final double SWINGS_BACK = 0.17;
    private static final double ONE_AFTER_THE_OTHER = 0.05;
    private static final double BLINKS_BELOW = 2.0;
    /** What is missing at once beyond this was taken by a blow and has not run out. */
    private static final double AT_ONCE = 0.35;
    /** A second has begun when a little more than this of it is there: two clocks are never quite the same. */
    private static final double HARDLY = 0.06;
    private static final double FLIES_OFF = 0.45;
    /** As wide as it flies off. */
    private static final double FLIES_WIDER = 1.11;
    /** A piece that goes is drawn as if so much of its second were still there: some of them have no length without it. */
    private static final double STILL_THERE = 0.3;

    private static final double FARTHEST = 48.0;
    /** With the camera nearer to his back than this they would stand before everything. */
    private static final double CLEAR_VIEW = 1.0;

    /** By network id. */
    private static final Map<Integer, ZoneWings> SEEN = new HashMap<>();

    /** A piece that has gone. */
    private final class Gone {
        private final List<Vec3> places;
        private final ZoneShape shape;
        private final ZoneShape.Piece piece;
        private final Vec3 middle;
        /** Away from him. */
        private final Vec3 out;
        private final double from;
        private final boolean torn;
        private final boolean last;
        private final int seed;
        private final List<FlyingPiece> pieces = new ArrayList<>();
        private final List<Vec3> starts = new ArrayList<>();

        private Gone(ZoneShape shape, ZoneShape.Piece piece, ZoneShape.Body body, boolean torn, int seed) {
            this.shape = shape;
            this.piece = piece;
            this.places = shape.places(body, piece);
            this.from = piece.seconds();
            this.torn = torn;
            this.last = piece.which() == 0;
            this.seed = seed;
            Vec3 way = places.getLast().subtract(places.getFirst());
            boolean isClosed = way.length() < 0.01;
            this.middle = isClosed ? places.getFirst().lerp(places.get(places.size() / 2), 0.5) : places.get(places.size() / 2);
            this.out = (isClosed ? middle.subtract(body.back()) : way).normalize();
            for (int i = FlyingPiece.asMany(torn ? 8 : last ? 9 : 4); i > 0; i--) {
                int at = random.nextInt(places.size() - 1);
                starts.add(places.get(at).lerp(places.get(at + 1), random.nextDouble()));
                Vec3 any = new Vec3(between(-0.4, 0.4), 0.0, between(-0.4, 0.4));
                pieces.add(torn ? new FlyingPiece(out.scale(between(0.8, 2.4)).add(any).add(0.0, between(2.0, 4.0), 0.0), (float) between(0.45, 0.75), random.nextFloat() * 6.0F)
                    : new FlyingPiece(any.add(0.0, between(-0.2, last ? 0.6 : 0.1), 0.0), (float) (last ? between(0.35, 0.60) : between(0.16, 0.24)), random.nextFloat() * 6.0F));
            }
        }

        /** @return false when nothing of it is left */
        private boolean draw(Brush brush, double seconds) {
            double age = seconds - from;
            if (torn && age < FLIES_OFF) {
                fliesOff(brush, age);
            } else if (last && age < 0.30) {
                breaks(brush, age);
            }
            if ((torn || last) && age < 0.15) {
                Lightning.burst(brush, middle, out, 0.4, Lightning.fewer(torn ? 5 : 3), torn ? 0.75 : 0.4, 0.05,
                    Lightning.now((float) seconds, seed));
            }
            boolean goesOn = age < FLIES_OFF;
            for (int i = 0; i < pieces.size(); i++) {
                FlyingPiece crumb = pieces.get(i);
                if (age < crumb.seconds()) {
                    goesOn = true;
                    double large = size * (torn ? 0.075 : last ? 0.065 : 0.038) * (1.0 - age / crumb.seconds());
                    brush.block(crumb.at(starts.get(i), age, 0.8, torn ? 9.0 : 7.0), large, new Quaternionf().rotationXYZ(crumb.turn() + (float) age * 8.0F, crumb.turn(), 0.0F), EffectColors.BLACK_FLASH);
                }
            }
            return goesOn;
        }

        /** The whole piece goes up and turns, white at first. */
        private void fliesOff(Brush brush, double age) {
            Vec3 now = middle.add(out.x * 1.6 * age, 4.2 * age - 6.5 * age * age, out.z * 1.6 * age);
            Quaternionf turned = new Quaternionf().rotationAxis((float) (age * 9.0), brush.right().cross(new Vec3(0.0, 1.0, 0.0)).toVector3f());
            List<Vec3> flying = places.stream().map(place -> now.add(new Vec3(turned.transform(place.subtract(middle).toVector3f())))).toList();
            shape.draw(brush, flying, piece.as(size * FLIES_WIDER * (1.0 - age / 0.6), age < 0.12 ? ZoneShape.Light.WHITE : ZoneShape.Light.RUNS_THROUGH));
        }

        /** Three pieces of it drop. */
        private void breaks(Brush brush, double age) {
            double wide = size * 0.07 * (1.0 - age / 0.36);
            int step = places.size() / 4;
            for (int i = 0; i < 3; i++) {
                Vec3 falls = new Vec3(0.0, -3.6 * age * age * (1.0 + 0.4 * i), 0.0);
                List<Vec3> broken = List.of(places.get(i * step).add(falls), places.get((i + 1) * step).add(falls));
                brush.strip(broken, new double[] {wide * 2.2, wide * 1.6}, EffectColors.BLACK_FLASH.at(age < 0.1 ? 4 : 3), 0.0);
                brush.strip(broken, new double[] {wide * 1.1, wide * 0.8}, EffectColors.BLACK_FLASH.at(0), 0.02);
            }
        }
    }

    private final AbstractClientPlayer player;
    private final LivingEntityPatch<?> patch;
    private final RandomSource random = RandomSource.create();
    private final double[] born = new double[MOST];
    private final List<Gone> gone = new ArrayList<>();
    /** Of their size in this picture. */
    private double size = 1.0;
    /** Seconds of the Zone, in the picture drawn last. */
    private double left;
    private int standing;
    private float drawnAt;
    /** The turn of his chest, a little late. */
    private Vec3 aside = Vec3.ZERO;
    private Vec3 upwards = Vec3.ZERO;
    private Vec3 backwards = Vec3.ZERO;

    private ZoneWings(AbstractClientPlayer player, LivingEntityPatch<?> patch) {
        this.player = player;
        this.patch = patch;
    }

    static void onClientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            SEEN.clear();
            return;
        }
        SEEN.values().removeIf(wings -> !DrawnEffects.isThere(wings.player));
        for (AbstractClientPlayer player : level.players()) {
            if (SEEN.containsKey(player.getId()) || !DrawnEffects.isThere(player) || SorceryPlayers.view(player).zone().secondsLeft(level.getGameTime()) <= 0.0F || player.distanceToSqr(minecraft.player) > FARTHEST * FARTHEST) {
                continue;
            }
            LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
            if (patch != null && patch.getArmature().hasJoint("Chest")) {
                ZoneWings wings = new ZoneWings(player, patch);
                if (DrawnEffects.start(wings, 0.0F)) {
                    SEEN.put(player.getId(), wings);
                }
            }
        }
    }

    /** The world is left. */
    static void forgetAll() {
        SEEN.clear();
    }

    private double between(double least, double most) {
        return least + (most - least) * random.nextDouble();
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (!DrawnEffects.isThere(player)) {
            SEEN.remove(player.getId(), this);
            return false;
        }
        double passed = seconds - drawnAt;
        drawnAt = seconds;
        chest(partialTick, passed);
        double before = left;
        ZoneView zone = SorceryPlayers.view(player).zone();
        double clock = player.level().getGameTime() + (double) partialTick;
        // A further Black Flash has added its time already, but they grow when its picture is over.
        left = before > 0.0 && zone.standsUntil() > clock && !zone.isEndless() ? before : zone.secondsLeft(clock);
        int now = Math.min(MOST, Mth.ceil(left - HARDLY));
        if (left - before <= AT_ONCE) {
            now = Math.min(now, standing); // The level's clock was put right by a tick or two; that brings none back.
        }
        // When the Zone is broken off nobody has struck him.
        boolean torn = zone.isOn() && before - left - passed > AT_ONCE;
        size = EffectSwitches.SMALL_OWN_WINGS.isOn() && player == Minecraft.getInstance().getCameraEntity() ? SMALLER : 1.0;
        boolean shows = EffectSwitches.ZONE_WINGS.isOn() && !LimbPlace.isHisOwnView(player) && !VanishView.isUnseen(patch) && !player.isInvisible();
        ZoneShape.Body body = body(partialTick);
        shows &= brush.distanceTo(body.back()) > CLEAR_VIEW;
        // His own choice counts at once on his own screen; the others are told of it with the Zone.
        ZoneShape shape = ZoneShape.of(player == Minecraft.getInstance().player ? ZoneBodyLook.chosen() : zone.look());
        boolean isStill = Minecraft.getInstance().options.hideLightningFlash().get();
        for (int i = standing - 1; i >= now; i--) {
            if (shows) {
                ZoneShape.Piece piece = ZoneShape.Piece.of(i, 1.0, size, Math.max(STILL_THERE, before - i), ZoneShape.Light.PLAIN, seconds, isStill);
                gone.add(new Gone(shape, piece, body, torn, player.getId() * 31 + i));
            }
        }
        for (int i = standing; i < now; i++) {
            born[i] = seconds + (i - standing) * ONE_AFTER_THE_OTHER;
        }
        standing = now;
        if (shows) {
            for (int i = 0; i < standing; i++) {
                stands(brush, shape, body, i, seconds, isStill);
            }
            gone.removeIf(piece -> !piece.draw(brush, seconds));
        } else {
            gone.clear();
        }
        if (standing == 0 && gone.isEmpty()) {
            SEEN.remove(player.getId(), this);
            return false;
        }
        return true;
    }

    private void chest(float partialTick, double passed) {
        Pose pose = patch.getAnimator().getPose(partialTick);
        Vec3 middle = LimbPlace.inTheWorld(patch, pose, "Chest", Vec3.ZERO, partialTick);
        double follows = aside.lengthSqr() == 0.0 ? 1.0 : 1.0 - Math.exp(-passed / COMES_AFTER);
        aside = aside.lerp(LimbPlace.inTheWorld(patch, pose, "Chest", new Vec3(1.0, 0.0, 0.0), partialTick).subtract(middle), follows);
        upwards = upwards.lerp(LimbPlace.inTheWorld(patch, pose, "Chest", new Vec3(0.0, 1.0, 0.0), partialTick).subtract(middle), follows);
        backwards = backwards.lerp(LimbPlace.inTheWorld(patch, pose, "Chest", new Vec3(0.0, 0.0, 1.0), partialTick).subtract(middle), follows);
    }

    /** What sits on him sits fast; only the directions, in which it stands out, come late. */
    private ZoneShape.Body body(float partialTick) {
        Pose pose = patch.getAnimator().getPose(partialTick);
        Vec3 shownAside = HitStopClient.shownAt(player, partialTick).subtract(player.getPosition(partialTick));
        double behind = player.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? BEHIND : BEHIND_CLOTHES;
        Vec3 back = LimbPlace.inTheWorld(patch, pose, "Chest", new Vec3(0.0, 0.03, behind), partialTick).add(shownAside);
        return new ZoneShape.Body(back, aside, upwards, backwards, List.of(arm(pose, "R", shownAside, partialTick), arm(pose, "L", shownAside, partialTick)));
    }

    private ZoneShape.Arm arm(Pose pose, String side, Vec3 shownAside, float partialTick) {
        return new ZoneShape.Arm(LimbPlace.inTheWorld(patch, pose, "Arm_" + side, Vec3.ZERO, partialTick).add(shownAside),
            LimbPlace.inTheWorld(patch, pose, "Hand_" + side, Vec3.ZERO, partialTick).add(shownAside),
            LimbPlace.inTheWorld(patch, pose, "Hand_" + side, new Vec3(0.0, LimbPlace.FIST, LimbPlace.leans("Hand_" + side) * LimbPlace.FIST), partialTick).add(shownAside));
    }

    private void stands(Brush brush, ZoneShape shape, ZoneShape.Body body, int which, double seconds, boolean isStill) {
        double age = seconds - born[which];
        if (age < 0.0) {
            return;
        }
        double grown = age < GROWS ? age / GROWS * 1.15 : 1.15 - 0.15 * Math.min(1.0, (age - GROWS) / SWINGS_BACK);
        boolean blinks = left < BLINKS_BELOW && (int) (left / (left > 1.0 ? 0.2 : 0.1)) % 2 == 1;
        boolean lightRuns = ((int) (seconds * 10.0) + which * 5) % 23 == 0;
        ZoneShape.Light light = age < 0.22 || blinks ? ZoneShape.Light.WHITE : lightRuns ? ZoneShape.Light.RUNS_THROUGH : ZoneShape.Light.PLAIN;
        ZoneShape.Piece piece = ZoneShape.Piece.of(which, grown, size, left - which, light, seconds, isStill);
        shape.draw(brush, shape.places(body, piece), piece);
    }
}
