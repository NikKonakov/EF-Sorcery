package com.sorcery.epicfightsorcery.client.fx;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Ricochet: violet blocks close round a shot at his palm, burst as it is driven off, and it flies on with a thin violet tail. */
final class ShotSentBack implements DrawnEffect {

    private static final int BLOCKS = 9;
    private static final double CLOSES_IN = 0.10;
    private static final double SIZE = 0.075;
    private static final double RING_LASTS = 0.20;
    /** Farther than this from his palm, and fast on the way to the enemy, it is on its way; before that it may still be coming in here. */
    private static final double HAS_LEFT = 0.6;
    private static final double FAST = 0.5;
    /** It never left him as far as this client saw. */
    private static final float WAITS_LONGEST = 0.6F;
    /** It flies past every enemy, or stands still in a wall: its tail ends. */
    private static final float FLIES_LONGEST = 2.5F;
    private static final double HARDLY_MOVES = 0.1;
    /** The tail begins so many seconds before the picture in which it is first seen on its way. */
    private static final float TAIL_BEFORE = 0.05F;

    private final Entity shot;
    @Nullable private final LivingEntity enemy;
    private final Vec3 palm;
    private final Vec3 goes;
    private final double speed;
    private final RandomSource random;
    private final Wake tail = new Wake(0.075);
    private float leftAt = Float.MAX_VALUE;
    private Vec3 way = Vec3.ZERO;
    @Nullable private Scatter burst;
    private boolean arrived;

    /**
     * @param ids   the shot, and then into whom it flies
     * @param goes  the way there from his palm, one block long
     * @param speed in blocks a tick
     */
    static void at(ClientLevel level, List<Integer> ids, Vec3 palm, Vec3 goes, double speed, int seed) {
        Entity shot = ids.isEmpty() ? null : level.getEntity(ids.getFirst());
        if (shot != null && EffectSwitches.RICOCHET.isOn()) {
            DrawnEffects.start(new ShotSentBack(shot, ids.size() > 1 && level.getEntity(ids.get(1)) instanceof LivingEntity living ? living : null, palm, goes, speed, RandomSource.create(seed)), 0.0F);
        }
    }

    private ShotSentBack(Entity shot, @Nullable LivingEntity enemy, Vec3 palm, Vec3 goes, double speed, RandomSource random) {
        this.shot = shot;
        this.enemy = enemy;
        this.palm = palm;
        this.goes = goes;
        this.speed = speed;
        this.random = random;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (shot.level() != Minecraft.getInstance().level) {
            return false;
        }
        Vec3 place = shot.getPosition(partialTick).add(0.0, shot.getBbHeight() / 2.0, 0.0);
        boolean there = !shot.isRemoved();
        if (burst == null) {
            Vec3 motion = shot.getDeltaMovement();
            if (!there) {
                // An enemy who stands near is hit in its first tick, and it is gone before it was seen on its way.
                leaves(goes, palm, enemy == null ? palm.add(goes.scale(2.0)) : LimbPlace.chestOf(enemy, partialTick), seconds);
            } else if (place.distanceTo(palm) > HAS_LEFT && motion.length() > FAST * speed && motion.normalize().dot(goes) > 0.5) {
                Vec3 flies = motion.normalize();
                // To an enemy far to the side it starts out of the player's middle and not at the palm.
                boolean pastThePalm = place.subtract(palm).normalize().dot(flies) > 0.9;
                leaves(flies, pastThePalm ? palm : place.subtract(flies.scale(0.3)), place, seconds);
            } else {
                closesIn(brush, seconds);
                return seconds < WAITS_LONGEST;
            }
        }
        arrived |= !there || seconds - leftAt > FLIES_LONGEST || seconds > leftAt && shot.getDeltaMovement().length() < HARDLY_MOVES;
        if (!arrived) {
            tail.goesOn(place, seconds);
        }
        brush.energyRing(palm, way, (seconds - leftAt) / RING_LASTS, 0.08, 0.45, 0.14);
        boolean flies = burst.draw(brush, seconds - leftAt);
        return tail.draw(brush, seconds) | flies | !arrived;
    }

    private void leaves(Vec3 flies, Vec3 from, Vec3 to, float seconds) {
        leftAt = seconds;
        way = flies;
        burst = Scatter.of(palm, palm.y - 1.1, flies, 12, 4.5, 0.085, 0.45, EffectColors.CURSED_ENERGY, random);
        tail.goesOn(from, seconds - TAIL_BEFORE);
        tail.goesOn(to, seconds);
    }

    private void closesIn(Brush brush, double seconds) {
        double near = Math.min(1.0, seconds / CLOSES_IN);
        for (int i = 0; i < BLOCKS; i++) {
            double angle = i * 2.399 + seconds * 9.0;
            double high = (i + 0.5) / BLOCKS * 2.0 - 1.0;
            double wide = Math.sqrt(1.0 - high * high);
            Vec3 aside = new Vec3(Math.cos(angle) * wide, high, Math.sin(angle) * wide).scale(0.34 - 0.18 * near);
            brush.block(palm.add(aside), SIZE * (0.5 + 0.5 * near), new Quaternionf().rotationXYZ((float) angle, i, 0.0F), i % 3 == 0 ? EffectColors.WHITE : EffectColors.CURSED_ENERGY);
        }
    }
}
