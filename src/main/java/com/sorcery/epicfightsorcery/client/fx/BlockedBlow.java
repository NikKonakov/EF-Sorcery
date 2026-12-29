package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * A blow that his raised arms have stopped, with no cursed energy: grey plates break off at the guard, a hard line stands round his whole
 * body for a moment, because that is what holds, and his heels plough the floor while the blow pushes him back.
 */
final class BlockedBlow implements DrawnEffect {

    private static final double TOUCH_LASTS = 0.08;
    private static final double RIM = 0.042;
    private static final double RIM_LASTS = 0.16;
    private static final double SLIDES = 0.24;
    private static final double FURROWS_LAST = 1.5;
    private static final double LONGEST_FURROW = 2.0;
    private static final int CRUMBS = 9;
    /** The two soles in {@link BodyShape#PARTS}. */
    private static final int[] SOLES = {9, 10};
    private static final double SOLE = 0.36;

    private final LivingEntity player;
    private final LivingEntityPatch<?> patch;
    private final Vec3 ahead;
    private final boolean isHuman;
    private final boolean stood;
    private final double floor;
    private final int ground;
    private final int light;
    private final GuardPieces.Plates plates;
    private final List<FlyingPiece> crumbs = new ArrayList<>();
    /** Where each heel began and where it is now, or was when he stood again. */
    private final Vec3[] began = new Vec3[SOLES.length];
    private final Vec3[] came = new Vec3[SOLES.length];

    static void at(@Nullable Entity player, @Nullable Entity attacker, int seed) {
        LivingEntityPatch<?> patch = player == null || !EffectSwitches.PLAIN_BLOCK.isOn() ? null : EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
        if (patch != null) {
            DrawnEffects.start(new BlockedBlow(patch, attacker, RandomSource.create(seed)), 0.0F);
        }
    }

    private BlockedBlow(LivingEntityPatch<?> patch, @Nullable Entity attacker, RandomSource random) {
        this.player = patch.getOriginal();
        this.patch = patch;
        this.ahead = towards(player, attacker);
        this.isHuman = BodyShape.isKnown(patch);
        this.stood = player.onGround();
        this.floor = player.getY() + 0.01;
        BlockPos below = BlockPos.containing(player.getX(), player.getY() - 0.1, player.getZ());
        this.ground = GroundColor.of(player.level(), below, FloorWave.blockAt(player.level(), below));
        this.light = LevelRenderer.getLightColor(player.level(), below.above());
        // Wide enough to come out past his own body, which is all that is seen from behind him.
        this.plates = new GuardPieces.Plates(7, 1.10, 0.26, 0.28, -0.42, random);
        for (int i = 0; i < FlyingPiece.asMany(CRUMBS) * SOLES.length; i++) {
            Vec3 aside = GuardPieces.toTheRight(ahead).scale((i % 2 == 0 ? 1.0 : -1.0) * (0.5 + 1.5 * random.nextDouble()));
            crumbs.add(new FlyingPiece(ahead.scale(1.0 + 1.2 * random.nextDouble()).add(aside).add(0.0, 0.8 + 1.2 * random.nextDouble(), 0.0), 0.35F + 0.2F * random.nextFloat(), random.nextFloat() * 6.0F));
        }
    }

    /** Level, one block long; the way he looks when it is not known who that is. */
    static Vec3 towards(Entity player, @Nullable Entity other) {
        Vec3 way = other == null ? Vec3.ZERO : other.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
        return way.length() < 0.1 ? Vec3.directionFromRotation(0.0F, player.getYRot()) : way.normalize();
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (!DrawnEffects.isThere(player)) {
            return false;
        }
        boolean ownEyes = LimbPlace.isHisOwnView(player);
        Pose pose = patch.getAnimator().getPose(partialTick);
        Vec3 fists = LimbPlace.seen(patch, pose, "Hand_R", new Vec3(0.0, LimbPlace.FIST, 0.0), partialTick)
            .lerp(LimbPlace.seen(patch, pose, "Hand_L", new Vec3(0.0, LimbPlace.FIST, 0.0), partialTick), 0.5);
        Vec3 guard = fists.add(ahead.scale(ownEyes ? 0.35 : 0.13));
        GuardPieces.touch(brush, guard.add(ahead.scale(0.05)), ahead, 0.34, seconds / TOUCH_LASTS);
        plates.draw(brush, guard, ahead, seconds);
        if (isHuman && !ownEyes) {
            BodyShape stands = BodyShape.of(patch, partialTick);
            if (seconds < RIM_LASTS) {
                stands.rim(brush, player, RIM * (1.0 - 0.5 * seconds / RIM_LASTS), EffectColors.ASH.at(seconds < 0.05 ? 4 : 3));
            }
            if (stood) {
                heels(brush, stands, seconds);
            }
        }
        return seconds < FURROWS_LAST;
    }

    private void heels(Brush brush, BodyShape stands, double seconds) {
        double there = Math.clamp((FURROWS_LAST - seconds) / 0.5, 0.0, 1.0);
        for (int i = 0; i < SOLES.length; i++) {
            Vec3 sole = stands.place(SOLES[i], SOLE);
            Vec3 now = new Vec3(sole.x, floor, sole.z);
            began[i] = began[i] == null ? now : began[i];
            came[i] = seconds < SLIDES || came[i] == null ? now : came[i];
            double far = came[i].distanceTo(began[i]);
            // Whoever was put somewhere else has not slid there.
            if (far > 0.05 && far < LONGEST_FURROW) {
                brush.lineOnTheFloor(began[i], came[i], 0.15 * there, 0.11 * there, WeightlessAura.shaded(ground, -2));
            }
        }
        for (int i = 0; i < crumbs.size(); i++) {
            FlyingPiece crumb = crumbs.get(i);
            // One after the other, as he slides.
            double age = seconds - SLIDES * i / crumbs.size();
            if (age >= 0.0 && age < crumb.seconds()) {
                int which = i % SOLES.length;
                Vec3 place = crumb.at(began[which].lerp(came[which], (double) i / crumbs.size()), age, 1.2, 9.0);
                double size = (0.045 + 0.04 * (crumb.turn() / 6.0)) * (1.0 - age / crumb.seconds());
                brush.block(new Vec3(place.x, Math.max(place.y, floor), place.z), size, size, new Quaternionf().rotationXYZ(crumb.turn() + (float) age * 7.0F, crumb.turn(), 0.0F),
                    brightness -> WeightlessAura.shaded(ground, brightness), light);
            }
        }
    }
}
