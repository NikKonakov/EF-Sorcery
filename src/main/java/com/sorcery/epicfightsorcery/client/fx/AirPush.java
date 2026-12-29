package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * A push off the air. For a blink a square plate of flat blocks stands under the sole, so that he has something to step on; then it breaks into a square ring that
 * opens and falls behind him. The leg that pushes burns for that blink and is dark at once: this push is used.
 */
final class AirPush implements DrawnEffect {

    private static final double PLATE_IS_WHOLE = 0.06;
    private static final double PLATE_LASTS = 0.12;
    private static final double PLATE_COMES = 0.03;
    /** From the middle of one of its blocks to the next. */
    private static final double APART = 0.15;
    private static final Vector3f BLOCK = new Vector3f(0.13F, 0.05F, 0.13F);

    private static final double RING_FROM = 0.04;
    private static final double RING_LASTS = 0.40;
    private static final double RING_SMALL = 0.16;
    private static final double RING_GROWS = 0.62;
    private static final double RING_THICK = 0.11;
    private static final double RING_FALLS = 0.35;
    private static final int PIECES_A_SIDE = 4;

    private static final double LEG_BURNS = 0.10;
    private static final double LEG_GOES = 0.05;
    private static final int PICTURES_A_SECOND = 20;
    private static final double OVER = 0.010;
    private static final double FLAME = 0.42;
    /** Blocks hang behind the ankle for so long. */
    private static final double TRAIL = 0.22;
    /** The plate leans this much ahead for each block up: he pushes himself up and on. */
    private static final double LEANS_AHEAD = 0.25;
    private static final int CHIPS = 12;
    private static final double PALE_RING_LASTS = 0.20;
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

    private final AbstractClientPlayer player;
    private final LivingEntityPatch<?> patch;
    private final boolean right;
    private final Wake trail = new Wake(0.10);
    /** Where the sole met the air, and how the plate lies there. */
    @Nullable private Vec3 sole;
    private Vec3 up = UP;
    private Quaternionf lies = new Quaternionf();
    @Nullable private Scatter chips;

    /** @param right the leg that pushes */
    static void at(@Nullable Entity somebody, boolean right) {
        if (EffectSwitches.AIR_PUSHES.isOn() && somebody instanceof AbstractClientPlayer player) {
            LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
            if (patch != null && BodyShape.isKnown(patch)) {
                DrawnEffects.start(new AirPush(player, patch, right), 0.0F);
            }
        }
    }

    private AirPush(AbstractClientPlayer player, LivingEntityPatch<?> patch, boolean right) {
        this.player = player;
        this.patch = patch;
        this.right = right;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        boolean there = DrawnEffects.isThere(player);
        if (!there && sole == null) {
            return false;
        }
        boolean goesOn = seconds < RING_FROM + RING_LASTS;
        if (there && seconds < TRAIL) {
            BodyShape body = BodyShape.of(patch, partialTick);
            int leg = right ? 9 : 10;
            BodyShape.Part part = BodyShape.PARTS.get(leg);
            if (sole == null) {
                sole = body.place(leg, part.end() + BodyShape.outside(player, part));
                // Not square to his shin, which is far from upright as he pushes, and in Epic Fight's run points anywhere.
                up = Vec3.directionFromRotation(0.0F, player.getYRot()).scale(LEANS_AHEAD).add(UP).normalize();
                lies = new Quaternionf().rotationTo(UP.toVector3f(), up.toVector3f()).rotateY((float) Math.toRadians(-player.getYRot()));
                Vec3 down = Vec3.directionFromRotation(0.0F, player.getYRot()).scale(-0.35).subtract(UP).normalize();
                chips = Scatter.of(sole, Double.NEGATIVE_INFINITY, down, CHIPS, 4.2, 0.085, 0.45, EffectColors.CURSED_ENERGY, player.getRandom());
            }
            // The cursed jump has a trail of its own, until he is on the ground.
            if (QuickLegsLook.isTrailing(player)) {
                trail.breaksOff();
            } else {
                trail.goesOn(body.place(leg, part.end()), seconds);
            }
            if (isShown(partialTick) && !LimbPlace.isHisOwnView(player)) {
                leg(brush, body, seconds, partialTick);
            }
        }
        if (isShown(partialTick)) {
            plate(brush, seconds);
            ring(brush, (seconds - RING_FROM) / RING_LASTS);
            double age = seconds / PALE_RING_LASTS;
            if (age < 1.0) {
                brush.wave(EffectSheet.wave(FightingStyle.DEFAULT, false, (int) (age * EffectSheet.WAVE_PICTURES)), sole.subtract(up.scale(0.10 * age)), up, 0.12 + 0.43 * (1.0 - Math.pow(1.0 - age, 2.4)), 0.10 * (1.0 - 0.55 * age), 0.6);
            }
            goesOn |= chips.draw(brush, seconds);
            goesOn |= trail.draw(brush, seconds);
        }
        return goesOn || there && seconds < TRAIL;
    }

    /** Whoever has vanished or is invisible is given away by nothing. */
    private boolean isShown(float partialTick) {
        return !BurningBody.isHidden(player, patch) && !BurningBody.keepsVioletBack(player) && !BlackFlashView.hidesEnergy(player, partialTick);
    }

    private void leg(Brush brush, BodyShape body, float seconds, float partialTick) {
        double strength = Math.min(1.0, 1.0 - (seconds - LEG_BURNS) / LEG_GOES);
        if (strength <= 0.0) {
            return;
        }
        Pose pose = patch.getAnimator().getPose(partialTick);
        for (int which : new int[] {right ? 9 : 10, right ? 7 : 8}) {
            BodyShape.Part part = BodyShape.PARTS.get(which);
            LimbCoat.draw(brush, patch, pose, part.joint(), part.end(), true, (int) (seconds * PICTURES_A_SECOND), strength, BodyShape.outside(player, part) + OVER, partialTick);
            if (Minecraft.getInstance().options.particles().get() != ParticleStatus.MINIMAL) {
                brush.flame(EffectSheet.flame(true, (int) (seconds * PICTURES_A_SECOND) + which), brush.nearer(body.place(which, right ? 0.11 : -0.11, part.end() / 2.0), -0.08), FLAME * strength, FLAME * strength, UP);
            }
        }
    }

    /** Whole for a moment, and then every second of its nine blocks is gone. */
    private void plate(Brush brush, float seconds) {
        if (seconds >= PLATE_LASTS) {
            return;
        }
        boolean isWhole = seconds < PLATE_IS_WHOLE;
        double comes = Math.min(1.0, seconds / PLATE_COMES);
        for (int i = 0; i < 9; i++) {
            if (isWhole || i % 2 == 0) {
                brush.block(at((i % 3 - 1) * APART * comes, 0.0, (i / 3 - 1) * APART * comes), BLOCK, lies, EffectColors.CURSED_ENERGY, isWhole ? 1 : 0);
            }
        }
    }

    /** @param age 0 to 1 */
    private void ring(Brush brush, double age) {
        if (age <= 0.0 || age >= 1.0) {
            return;
        }
        double out = RING_SMALL + RING_GROWS * (1.0 - Math.pow(1.0 - age, 2.4));
        double thick = RING_THICK * Math.pow(1.0 - age, 0.8);
        double gap = 0.12 * (1.0 + 4.0 * age);
        Vec3 falls = new Vec3(0.0, -RING_FALLS * age * age, 0.0);
        double[][] corners = {{-1.0, -1.0}, {1.0, -1.0}, {1.0, 1.0}, {-1.0, 1.0}};
        for (int side = 0; side < corners.length && gap < 0.5; side++) {
            double[] next = corners[(side + 1) % corners.length];
            Vec3 from = at(corners[side][0] * out, -0.10 * age, corners[side][1] * out).add(falls);
            Vec3 to = at(next[0] * out, -0.10 * age, next[1] * out).add(falls);
            for (int i = 0; i < PIECES_A_SIDE; i++) {
                brush.bar(from.lerp(to, (i + gap) / PIECES_A_SIDE), from.lerp(to, (i + 1.0 - gap) / PIECES_A_SIDE), thick, thick, EffectColors.CURSED_ENERGY, age < 0.5 ? 1 : 0);
            }
        }
    }

    private Vec3 at(double x, double y, double z) {
        return sole.add(new Vec3(lies.transform(new Vector3f((float) x, (float) y, (float) z))));
    }
}
