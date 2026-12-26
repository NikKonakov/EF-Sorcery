package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.HumanoidMobPatch;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * A curse on a mob: red blocks creep out of his body, rise and get small, and a thread of red light runs out of each eye. Only a
 * mob with the head of a human has the eyes; the others, such as the spider, have the blocks alone.
 */
final class CurseOnMob implements DrawnEffect {

    private static final int BLOCKS = 12;
    private static final double COMES_AND_GOES = 0.3;
    /** Where on a human-like body they come out: Epic Fight's joints. */
    private static final String[] JOINTS = {"Chest", "Torso", "Arm_R", "Arm_L", "Thigh_R", "Thigh_L", "Head"};
    /** An eye in the space of the head's joint: to the side, up, and in front of the face. */
    private static final Vec3 EYE = new Vec3(0.10, 0.20, -0.285);
    /** How much larger Epic Fight draws the head of a child. */
    private static final double HEAD_OF_A_CHILD = 1.25;
    private static final double BEHIND_THE_CAMERA = -2.0;
    private static final int THREAD = 6;
    private static final double THREAD_THICK = 0.055;
    private static final double THREAD_APART = 0.022;

    /**
     * One block that comes again and again, each time at another place.
     *
     * @param lives seconds from coming out to being gone
     * @param phase how far it is at the start, 0 to 1
     */
    private record Drop(double lives, double phase, double size, int seed) {}

    private final LivingEntity mob;
    private final List<Drop> drops = new ArrayList<>();
    private double strength;
    private float last;

    CurseOnMob(LivingEntity mob) {
        this.mob = mob;
        ParticleStatus particles = Minecraft.getInstance().options.particles().get();
        int count = particles == ParticleStatus.ALL ? BLOCKS : particles == ParticleStatus.DECREASED ? BLOCKS / 2 : BLOCKS / 4;
        RandomSource random = RandomSource.create(mob.getId());
        for (int i = 0; i < count; i++) {
            drops.add(new Drop(0.8 + 0.5 * random.nextDouble(), random.nextDouble(), 0.045 + 0.04 * random.nextDouble(), random.nextInt()));
        }
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        double passed = Math.max(0.0, seconds - last) / COMES_AND_GOES;
        last = seconds;
        strength = Mth.clamp(strength + (CursedLook.looksCursed(mob) ? passed : -passed), 0.0, 1.0);
        if (mob.isRemoved() || strength <= 0.0 && seconds > 0.0F) {
            CursedLook.isOver(mob);
            return false;
        }
        if (brush.distanceTo(mob.position()) < BEHIND_THE_CAMERA) {
            return true;
        }
        HumanoidMobPatch<?> human = EpicFightCapabilities.getEntityPatch(mob, HumanoidMobPatch.class);
        Pose pose = human == null ? null : human.getAnimator().getPose(partialTick);
        for (Drop drop : drops) {
            rises(brush, drop, seconds, human, pose, partialTick);
        }
        if (human != null) {
            eye(brush, human, pose, 1.0, seconds, partialTick);
            eye(brush, human, pose, -1.0, seconds, partialTick);
        }
        return true;
    }

    private void rises(Brush brush, Drop drop, float seconds, @Nullable LivingEntityPatch<?> human, @Nullable Pose pose, float partialTick) {
        double times = seconds / drop.lives() + drop.phase();
        double risen = times % 1.0;
        RandomSource random = RandomSource.create(drop.seed() + 31L * (long) times);
        random.nextDouble(); // The first number hardly changes from one seed to the next.
        double angle = random.nextDouble() * 2.0 * Math.PI;
        double high = random.nextDouble();
        Vec3 from;
        if (human == null || pose == null) {
            double half = mob.getBbWidth() * 0.45;
            from = mob.getPosition(partialTick).add(Math.cos(angle) * half, mob.getBbHeight() * (0.3 + 0.6 * high), Math.sin(angle) * half);
        } else {
            from = LimbPlace.inTheWorld(human, pose, JOINTS[random.nextInt(JOINTS.length)], new Vec3(0.17 * Math.cos(angle), 0.02 + 0.18 * high, 0.16 * Math.sin(angle)), partialTick);
        }
        double size = drop.size() * strength * Math.min(1.0, risen / 0.15) * Math.min(1.0, (1.0 - risen) / 0.35);
        if (size < 0.008) {
            return;
        }
        Vec3 place = from.add(0.0, 0.55 * risen * risen + 0.12 * risen, 0.0);
        Quaternionf turned = new Quaternionf().rotationY((float) (angle + seconds * 2.0));
        brush.block(place, size, turned, EffectColors.CURSE);
        // It draws a tail behind it, down to where it came from.
        for (int i = 1; i <= 2; i++) {
            brush.block(place.add(0.0, -size * (0.2 + 0.6 * i), 0.0), size * (0.8 - 0.22 * i), turned, EffectColors.CURSE);
        }
    }

    private void eye(Brush brush, LivingEntityPatch<?> human, Pose pose, double side, float seconds, float partialTick) {
        double head = mob.isBaby() ? HEAD_OF_A_CHILD : 1.0;
        Vec3 eye = LimbPlace.inTheWorld(human, pose, "Head", new Vec3(EYE.x * side, EYE.y, EYE.z).scale(head), partialTick);
        Vec3 outwards = LimbPlace.inTheWorld(human, pose, "Head", new Vec3(EYE.x * side + side, EYE.y, EYE.z).scale(head), partialTick).subtract(eye).normalize();
        // It hangs back when he moves, but never further than a hand.
        Vec3 goes = new Vec3(mob.getX() - mob.xo, mob.getY() - mob.yo, mob.getZ() - mob.zo).scale(0.6);
        Vec3 back = goes.lengthSqr() > 0.0009 ? goes.normalize().scale(-0.03) : goes.reverse();
        Quaternionf turned = new Quaternionf().rotationY((float) -Math.toRadians(mob.getYHeadRot()));
        for (int i = 0; i < THREAD; i++) {
            double wind = Math.sin(seconds * 6.0 - i * 0.8 + side) * 0.005 * i;
            Vec3 place = eye.add(outwards.scale(THREAD_APART * 0.8 * i)).add(back.scale(i)).add(0.0, 0.012 * i + wind, 0.0);
            brush.block(place, THREAD_THICK * strength * (1.0 - (double) i / THREAD), turned, EffectColors.CURSE);
        }
    }
}
