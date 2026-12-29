package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.TransformSheet;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.registry.entries.EpicFightSynchedAnimationVariableKeys;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The way of the Trickster's leap out of a run with Focus: over whoever stands in front, onto the enemy he looks at. He takes off as in the ordinary one,
 * and from there he flies straight to where that enemy is by then. The server chooses that one ({@link #whom}) and tells his own client, which moves him.
 */
public final class LongLeap {
    private LongLeap() {}

    /** Seconds in the clip: he takes off, and the sole arrives. */
    public static final float TAKES_OFF = 0.4833F;
    public static final float ARRIVES = 0.950F;
    /** Between his middle and the enemy's when it does. */
    private static final double STAND_OFF = 1.05;
    /** The kick of the ordinary leap finds somebody up to so many blocks away. */
    private static final double ORDINARY_REACHES = 8.0;
    /** Whoever stands at most so much higher or lower is on the same floor to him. */
    private static final double LEVEL = 1.5;
    /** So much wider than he is somebody counts as looked at: from behind the shoulder nobody looks along a line to the block. */
    private static final double LOOKS_WIDE = 0.4;
    /** He never flies further in one tick; more would be a jump of the picture. */
    private static final double MOST_IN_A_TICK = 1.6;
    /** Up to so near in front of the first one he runs before he takes off; with one nearer than that at the press there is no room for a run. */
    private static final double RUNS_UP_TO = 0.9;
    private static final double ROOM_TO_RUN = 2.0;
    /** He goes up first and then ahead, or he would fly through the heads of those in front. */
    private static final double UP_FIRST = 1.4;
    /** So deep a hole stops him once he has landed. */
    private static final double TOO_DEEP = 2.5;

    /**
     * Whom he would leap at: of those his look passes through the furthest one, so that nobody in front hides him. Empty when the ordinary leap reaches him as
     * well, because he is near and nobody stands between them, and with no room above for the way there.
     */
    static Optional<LivingEntity> whom(LivingEntityPatch<?> patch) {
        LivingEntity mover = patch.getOriginal();
        if (!SpecialPaths.hasRoomAbove(mover)) {
            return Optional.empty();
        }
        double reach = SorceryConfig.STRENGTHENED.longLeapBlocks.get();
        Vec3 eye = mover.getEyePosition();
        Vec3 look = eye.add(mover.getViewVector(1.0F).scale(2.0 * reach));
        List<LivingEntity> there = mover.level().getEntitiesOfClass(LivingEntity.class, mover.getBoundingBox().inflate(reach, LEVEL, reach),
            other -> other != mover && other.isAlive() && other.isPickable() && BlowTargets.isWorthAChase(patch, other)
                && other.position().subtract(mover.position()).horizontalDistance() <= reach && Math.abs(other.getY() - mover.getY()) <= LEVEL
                && isLookedAt(other.getBoundingBox(), eye, look) && mover.hasLineOfSight(other));
        return there.stream().max(Comparator.comparingDouble(mover::distanceToSqr)).filter(enemy -> {
            double blocks = enemy.position().subtract(mover.position()).horizontalDistance();
            double first = SpecialPaths.distanceToFirst(mover, mover.position(), SpecialPaths.yawTo(mover, enemy), blocks, other -> other != enemy);
            return first >= ROOM_TO_RUN && (blocks > ORDINARY_REACHES || first < blocks - STAND_OFF);
        });
    }

    static boolean isLookedAt(AABB body, Vec3 eye, Vec3 look) {
        AABB wide = body.inflate(LOOKS_WIDE);
        return wide.contains(eye) || wide.clip(eye, look).isPresent();
    }

    /** Server, before the clip is sent. With several in one line his own client would choose another one, and the leap would miss. */
    static void tellsWhom(LivingEntityPatch<?> patch, AnimationAccessor<? extends StaticAnimation> clip, LivingEntity enemy) {
        patch.getAnimator().getVariables().put(EpicFightSynchedAnimationVariableKeys.TARGET_ENTITY.get(), clip, enemy.getId());
    }

    /** One tick of the way, in blocks of the world. For {@code COORD_GET}. */
    public static Vec3f goes(DynamicAnimation self, LivingEntityPatch<?> patch, TransformSheet sheet, float before, float now) {
        Vec3f drawn = SpecialPaths.stopsAtEdges(ARRIVES, TOO_DEEP).get(self, patch, sheet, before, now);
        LivingEntity mover = patch.getOriginal();
        if (self.isLinkAnimation() || before >= ARRIVES || !(self.getRealAnimation().get() instanceof SpecialAnimation clip)) {
            return drawn;
        }
        if (now <= TAKES_OFF) {
            double blocks = Math.sqrt(drawn.x * drawn.x + drawn.z * drawn.z);
            double room = SpecialPaths.distanceToFirst(mover, mover.position(), patch.getYRot(), blocks + RUNS_UP_TO, other -> true) - RUNS_UP_TO;
            float share = room < blocks ? (float) (Math.max(0.0, room) / blocks) : 1.0F;
            return new Vec3f(drawn.x * share, drawn.y, drawn.z * share);
        }
        Entity enemy = mover.level().getEntity(patch.getAnimator().getVariables().get(EpicFightSynchedAnimationVariableKeys.TARGET_ENTITY.get(), clip.getAccessor()).orElse(-1));
        if (enemy == null) {
            return drawn; // He is gone: as far as the drawing goes.
        }
        // The part of what is left that belongs to this tick, so that he is there with the sole and follows whoever walks.
        double part = partOfTheFlight(before, now, UP_FIRST);
        Vec3 way = enemy.position().subtract(mover.position()).multiply(1.0, 0.0, 1.0);
        double left = way.length() - STAND_OFF;
        double blocks = Mth.clamp(left * part, 0.0, MOST_IN_A_TICK);
        Vec3 step = way.normalize().scale(blocks);
        float upAsDrawn = clip.getCoord().getInterpolatedTranslation(ARRIVES).y - clip.getCoord().getInterpolatedTranslation(before).y;
        double up = (enemy.getY() + clip.getCoord().getInterpolatedTranslation(ARRIVES).y - mover.getY() - upAsDrawn) * partOfTheFlight(before, now, 1.0);
        return new Vec3f((float) step.x, (float) (drawn.y + up), (float) step.z);
    }

    private static double partOfTheFlight(double before, double now, double later) {
        return AirDropRules.partOf((before - TAKES_OFF) / (ARRIVES - TAKES_OFF), (now - TAKES_OFF) / (ARRIVES - TAKES_OFF), 1.0, later);
    }
}
