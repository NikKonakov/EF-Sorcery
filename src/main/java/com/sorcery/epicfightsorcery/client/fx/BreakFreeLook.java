package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.VanishView;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Breaking free: for a moment one sees what held him, square hoops of cursed energy that pull tight round his body, and then all of
 * them burst. A violet line stays round him for as long as no blow stuns him, and is white for a moment when one tries.
 */
final class BreakFreeLook implements DrawnEffect {

    private static final double BURST_AT = 0.09;
    private static final double PULLS_TIGHT = 0.07;
    private static final double FLIES = 0.42;
    private static final double RING_LASTS = 0.28;
    private static final double CRACKS_LAST = 0.8;
    private static final double RIM = 0.034;
    private static final double RIM_GOES = 0.18;
    /** Seconds in which the line is white after a blow that did not stun him. */
    private static final double TRIED = 0.12;
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

    /** @param part of {@link BodyShape#PARTS} @param along where on it, in blocks @param across half its width @param depth half its depth */
    private record Hoop(int part, double along, double across, double depth) {}

    private static final List<Hoop> HOOPS = List.of(new Hoop(1, 0.16, 0.32, 0.22), new Hoop(2, 0.06, 0.31, 0.21), new Hoop(3, 0.12, 0.18, 0.18), new Hoop(4, 0.12, 0.18, 0.18),
        new Hoop(7, 0.18, 0.18, 0.18), new Hoop(8, 0.18, 0.18, 0.18), new Hoop(9, 0.18, 0.17, 0.17), new Hoop(10, 0.18, 0.17, 0.17));

    /** One side of a hoop after the burst. */
    private record Splinter(Vec3 middle, Vec3 half, Vec3 speed, double turns) {}

    private final LivingEntity player;
    private final LivingEntityPatch<?> patch;
    private final boolean hasHoops;
    private final double freeFor;
    private final RandomSource random;
    private final Vec3 floor;
    private final Scatter thrown;
    private final boolean stood;
    private int hurtBefore;
    /** When a blow met him last since he is free. */
    private float struckAt = -1.0F;
    @Nullable private List<Splinter> splinters;

    /** @param ticks in which no blow stuns him */
    static void at(@Nullable Entity player, int ticks, int seed) {
        LivingEntityPatch<?> patch = player == null || !EffectSwitches.BREAK_FREE.isOn() ? null : EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
        if (patch != null) {
            DrawnEffects.start(new BreakFreeLook(patch, ticks / 20.0, RandomSource.create(seed)), 0.0F);
        }
    }

    private BreakFreeLook(LivingEntityPatch<?> patch, double freeFor, RandomSource random) {
        this.player = patch.getOriginal();
        this.patch = patch;
        this.hasHoops = BodyShape.isKnown(patch);
        this.freeFor = freeFor;
        this.random = random;
        this.stood = player.onGround();
        this.hurtBefore = player.hurtTime;
        this.floor = player.position().add(0.0, 0.02, 0.0);
        this.thrown = Scatter.of(floor.add(0.0, 0.3, 0.0), floor.y, UP, 16, 4.5, 0.09, 0.6, EffectColors.CURSED_ENERGY, random);
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (!DrawnEffects.isThere(player)) {
            return false;
        }
        double since = seconds - BURST_AT;
        // It counts down after each hurt: higher than before is a new one.
        struckAt = player.hurtTime > hurtBefore ? seconds : struckAt;
        hurtBefore = player.hurtTime;
        boolean ownEyes = LimbPlace.isHisOwnView(player);
        if (hasHoops && !ownEyes && !VanishView.isUnseen(patch)) {
            BodyShape stands = BodyShape.of(patch, partialTick);
            if (since < 0.0) {
                hoops(brush, stands, seconds);
            } else {
                if (splinters == null) {
                    splinters = burst(stands);
                }
                if (since < freeFor) {
                    boolean tried = struckAt >= 0.0F && seconds - struckAt < TRIED;
                    double strength = Math.min(1.0, since / 0.1) * Mth.clamp((freeFor - since) / RIM_GOES, 0.0, 1.0);
                    stands.rim(brush, player, RIM * strength * (tried ? 1.7 : 1.0), tried ? EffectColors.WHITE.at(4) : EffectColors.CURSED_ENERGY.at(3));
                }
            }
        }
        if (since >= 0.0) {
            brush.energyRing(floor.add(0.0, 0.45, 0.0), UP, since / RING_LASTS, 0.5, 1.7, 0.30);
            if (since < CRACKS_LAST && stood) {
                brush.onTheFloor(EffectSheet.cracks(since < 0.25), floor, EffectSheet.CRACKS_BLOCKS * Math.min(1.0, (CRACKS_LAST - since) / 0.2));
            }
        }
        if (splinters != null && since < FLIES) {
            splinters.forEach(splinter -> flies(brush, splinter, since));
        }
        return thrown.draw(brush, since) || since < Math.max(freeFor, CRACKS_LAST);
    }

    /** The four corners of a hoop. @param wider than the limb by this factor */
    private static Vec3[] corners(BodyShape stands, Hoop hoop, double wider) {
        Vec3 middle = stands.place(hoop.part(), hoop.along());
        double large = wider * stands.scale(hoop.part());
        Vec3[] corners = new Vec3[4];
        for (int i = 0; i < corners.length; i++) {
            Vector3f corner = new Vector3f((float) (hoop.across() * large * (i == 0 || i == 3 ? 1 : -1)), 0.0F, (float) (hoop.depth() * large * (i < 2 ? 1 : -1)));
            corners[i] = middle.add(new Vec3(stands.turned(hoop.part()).transform(corner)));
        }
        return corners;
    }

    private static void hoops(Brush brush, BodyShape stands, float seconds) {
        double tight = Math.min(1.0, (seconds + 0.02) / PULLS_TIGHT);
        for (Hoop hoop : HOOPS) {
            Vec3[] corners = corners(stands, hoop, 1.5 - 0.5 * tight * tight);
            for (int i = 0; i < corners.length; i++) {
                brush.bar(corners[i], corners[(i + 1) % corners.length], 0.055 * tight, 0.055 * tight, EffectColors.CURSED_ENERGY, tight < 1.0 ? 1 : 2);
            }
        }
    }

    private List<Splinter> burst(BodyShape stands) {
        List<Splinter> all = new ArrayList<>();
        for (Hoop hoop : HOOPS) {
            Vec3 middle = stands.place(hoop.part(), hoop.along());
            Vec3[] corners = corners(stands, hoop, 1.0);
            for (int i = 0; i < corners.length; i++) {
                Vec3 next = corners[(i + 1) % corners.length];
                Vec3 side = corners[i].lerp(next, 0.5);
                all.add(new Splinter(side, next.subtract(corners[i]).scale(0.5), side.subtract(middle).normalize().scale(3.5 + 2.5 * random.nextDouble()).add(0.0, 0.6 + 1.8 * random.nextDouble(), 0.0),
                    (8.0 + 8.0 * random.nextDouble()) * (i % 2 == 0 ? -1 : 1)));
            }
        }
        return all;
    }

    private void flies(Brush brush, Splinter splinter, double since) {
        double left = 1.0 - since / FLIES;
        Vec3 middle = splinter.middle().add(splinter.speed().scale((1.0 - Math.exp(-4.0 * since)) / 4.0)).add(0.0, -3.5 * since * since, 0.0);
        Vec3 out = splinter.speed().normalize();
        double turned = since * splinter.turns();
        Vec3 half = splinter.half().scale(Math.cos(turned)).add(out.cross(splinter.half()).scale(Math.sin(turned))).scale(left);
        middle = new Vec3(middle.x, Math.max(middle.y, floor.y + 0.05), middle.z);
        brush.bar(middle.subtract(half), middle.add(half), 0.075 * left, 0.075 * left, EffectColors.CURSED_ENERGY, 1);
    }
}
