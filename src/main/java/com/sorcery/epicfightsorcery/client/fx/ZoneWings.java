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
 * The Zone, as everybody near sees it: frozen black and red bolts stand out of his back like wings, one for each second that is left.
 * They are its only clock. A bolt whose second is over crumbles, one that a blow takes is torn away, the last one breaks apart, and a
 * further Black Flash lets them grow again.
 * <p>
 * How much is left comes from what everybody is told of his Zone ({@code combat/flash/ZoneView}). Its clock stands while the picture of a further
 * Black Flash does, and so do they. In first person they are not seen: they stand behind his eyes.
 */
final class ZoneWings implements DrawnEffect {

    /** A longer Zone keeps the fan full until so many seconds are left. */
    private static final int MOST = 10;
    /** For each pair, the lowest second first: how far from upright, in degrees, its length in blocks, and how far it leans backwards. */
    private static final double[] ANGLE = {63.0, 95.0, 42.0, 122.0, 22.0};
    private static final double[] LONG = {0.72, 0.56, 0.52, 0.44, 0.46};
    private static final double[] BACKWARDS = {0.24, 0.36, 0.30, 0.34, 0.26};
    /** The bends: how far along, and how far aside for each block of length. */
    private static final double[] ALONG = {0.0, 0.34, 0.56, 0.80, 1.0};
    private static final double[] ASIDE = {0.0, 0.1275, -0.1125, 0.0825, -0.015};
    private static final double[] EDGE = {2.0, 2.3, 2.0, 1.5, 0.0};
    private static final double[] HEART = {1.0, 1.35, 1.1, 0.75, 0.0};
    private static final double WIDE = 0.072;
    /** On the player's own back, with its switch on: whole, they stand before about a third of an enemy in front of him. */
    private static final double SMALLER = 0.62;
    /** Out of his back, behind the skin; behind armor or an elytra a little more. */
    private static final double BEHIND = 0.185;
    private static final double BEHIND_CLOTHES = 0.27;
    /** The bolts come after his body by about so many seconds. */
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

    private static final double FARTHEST = 48.0;
    /** With the camera nearer to his back than this they would stand before everything. */
    private static final double CLEAR_VIEW = 1.0;

    /** By network id. */
    private static final Map<Integer, ZoneWings> SEEN = new HashMap<>();

    /** A bolt that has gone. */
    private final class Gone {
        private final List<Vec3> places;
        private final double from;
        private final boolean torn;
        private final boolean last;
        private final int seed;
        private final List<FlyingPiece> pieces = new ArrayList<>();
        private final List<Vec3> starts = new ArrayList<>();

        private Gone(List<Vec3> places, double from, boolean torn, boolean last, int seed) {
            this.places = places;
            this.from = from;
            this.torn = torn;
            this.last = last;
            this.seed = seed;
            Vec3 way = places.getLast().subtract(places.getFirst());
            Vec3 out = way.normalize();
            for (int i = FlyingPiece.asMany(torn ? 8 : last ? 9 : 4); i > 0; i--) {
                starts.add(places.getFirst().add(way.scale(random.nextDouble())));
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
                Lightning.burst(brush, places.get(2), places.getLast().subtract(places.getFirst()).normalize(), 0.4, Lightning.fewer(torn ? 5 : 3), torn ? 0.75 : 0.4, 0.05,
                    Lightning.now((float) seconds, seed));
            }
            boolean goesOn = age < FLIES_OFF;
            for (int i = 0; i < pieces.size(); i++) {
                FlyingPiece piece = pieces.get(i);
                if (age < piece.seconds()) {
                    goesOn = true;
                    double large = size * (torn ? 0.075 : last ? 0.065 : 0.038) * (1.0 - age / piece.seconds());
                    brush.block(piece.at(starts.get(i), age, 0.8, torn ? 9.0 : 7.0), large, new Quaternionf().rotationXYZ(piece.turn() + (float) age * 8.0F, piece.turn(), 0.0F), EffectColors.BLACK_FLASH);
                }
            }
            return goesOn;
        }

        /** The whole bolt goes up and turns, white at first. */
        private void fliesOff(Brush brush, double age) {
            Vec3 middle = places.get(2);
            Vec3 out = places.getLast().subtract(places.getFirst()).normalize();
            Vec3 now = middle.add(out.x * 1.6 * age, 4.2 * age - 6.5 * age * age, out.z * 1.6 * age);
            Quaternionf turned = new Quaternionf().rotationAxis((float) (age * 9.0), brush.right().cross(new Vec3(0.0, 1.0, 0.0)).toVector3f());
            List<Vec3> flying = places.stream().map(place -> now.add(new Vec3(turned.transform(place.subtract(middle).toVector3f())))).toList();
            strips(brush, flying, size * 0.08 * (1.0 - age / 0.6), EffectColors.BLACK_FLASH.at(age < 0.12 ? 4 : 3), EffectColors.BLACK_FLASH.at(age < 0.12 ? 3 : 0));
        }

        /** Three pieces of it drop. */
        private void breaks(Brush brush, double age) {
            double wide = size * 0.07 * (1.0 - age / 0.36);
            for (int i = 0; i < 3; i++) {
                Vec3 falls = new Vec3(0.0, -3.6 * age * age * (1.0 + 0.4 * i), 0.0);
                List<Vec3> piece = List.of(places.get(i).add(falls), places.get(i + 1).add(falls));
                brush.strip(piece, new double[] {wide * 2.2, wide * 1.6}, EffectColors.BLACK_FLASH.at(age < 0.1 ? 4 : 3), 0.0);
                brush.strip(piece, new double[] {wide * 1.1, wide * 0.8}, EffectColors.BLACK_FLASH.at(0), 0.02);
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
        Vec3 root = root(partialTick);
        shows &= brush.distanceTo(root) > CLEAR_VIEW;
        for (int i = standing - 1; i >= now; i--) {
            if (shows) {
                gone.add(new Gone(bolt(root, i, seconds, size), seconds, torn, i == 0, player.getId() * 31 + i));
            }
        }
        for (int i = standing; i < now; i++) {
            born[i] = seconds + (i - standing) * ONE_AFTER_THE_OTHER;
        }
        standing = now;
        if (shows) {
            for (int i = 0; i < standing; i++) {
                stands(brush, root, i, seconds);
            }
            gone.removeIf(bolt -> !bolt.draw(brush, seconds));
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

    /** Where on his back they come out. It sits fast; only what stands out comes late. */
    private Vec3 root(float partialTick) {
        double behind = player.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? BEHIND : BEHIND_CLOTHES;
        return LimbPlace.inTheWorld(patch, patch.getAnimator().getPose(partialTick), "Chest", new Vec3(0.0, 0.03, behind), partialTick)
            .add(HitStopClient.shownAt(player, partialTick).subtract(player.getPosition(partialTick)));
    }

    /** @param share of its length */
    private List<Vec3> bolt(Vec3 root, int which, double seconds, double share) {
        int pair = which / 2;
        double side = which % 2 == 0 ? 1.0 : -1.0;
        double angle = Math.toRadians(ANGLE[pair]) + 0.03 * Math.sin(seconds * 2.1 + which);
        // Each of the ten is a little different, and always the same.
        double odd = 0.5 + 0.5 * Math.sin(which * 4.7 + 1.3);
        double length = LONG[pair] * (0.88 + 0.24 * odd) * share;
        Vec3 out = aside.scale(side * Math.sin(angle)).add(upwards.scale(Math.cos(angle)));
        Vec3 across = aside.scale(side * Math.cos(angle)).subtract(upwards.scale(Math.sin(angle)));
        List<Vec3> places = new ArrayList<>();
        for (int i = 0; i < ALONG.length; i++) {
            double bends = ASIDE[i] * (0.6 + 0.4 * (i % 2 == 0 ? odd : 1.0 - odd));
            places.add(root.add(out.scale(0.15 + length * ALONG[i])).add(across.scale(length * bends)).add(backwards.scale(BACKWARDS[pair] * share * ALONG[i])));
        }
        return places;
    }

    private void stands(Brush brush, Vec3 root, int which, double seconds) {
        double age = seconds - born[which];
        if (age < 0.0) {
            return;
        }
        double share = age < GROWS ? age / GROWS * 1.15 : 1.15 - 0.15 * Math.min(1.0, (age - GROWS) / SWINGS_BACK);
        // Its own second runs: it gets thin.
        double wide = WIDE * (0.45 + 0.55 * Mth.clamp(left - which, 0.0, 1.0));
        boolean blinks = left < BLINKS_BELOW && (int) (left / (left > 1.0 ? 0.2 : 0.1)) % 2 == 1;
        boolean bright = age < 0.22 || blinks;
        boolean lightRuns = ((int) (seconds * 10.0) + which * 5) % 23 == 0;
        strips(brush, bolt(root, which, seconds, share * size), wide * size, EffectColors.BLACK_FLASH.at(bright ? 4 : lightRuns ? 3 : 2), EffectColors.BLACK_FLASH.at(bright ? 3 : 0));
    }

    private static void strips(Brush brush, List<Vec3> places, double wide, int edge, int heart) {
        brush.strip(places, times(EDGE, wide), edge, 0.0);
        brush.strip(places, times(HEART, wide), heart, 0.02);
    }

    private static double[] times(double[] shares, double wide) {
        double[] widths = shares.clone();
        for (int i = 0; i < widths.length; i++) {
            widths[i] *= wide;
        }
        return widths;
    }
}
