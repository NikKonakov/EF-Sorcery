package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.property.MoveCoordFunctions.MoveCoordGetter;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.registry.entries.EpicFightSynchedAnimationVariableKeys;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The way of {@link ZoneShadow} to one enemy. The server picks that one ({@link #whom}) and tells the clients with each of the three clips: the player's own client
 * moves him, straight to wherever that enemy is by then, and past everybody else.
 */
public final class ShadowWay {
    private ShadowWay() {}

    /** He looks for somebody who stands at most so much higher or lower. */
    private static final double LEVEL = 3.0;
    /** The cosine of the angle to each side in which somebody is in front of him, when he looks at nobody. */
    private static final double AHEAD = 0.7;
    /** On the way he goes up a step of a block, in halves, and sinks back to the floor so much in a tick. */
    private static final double CLIMBS = 1.0;
    private static final double HALF_A_STEP = 0.5;
    private static final float SINKS = 0.4F;
    /** A drop deeper than this stops him, as in every special. */
    private static final double TOO_DEEP = 2.5;

    /** The enemy he looks at, else the nearest one in front of him. Any side may ask. */
    static Optional<LivingEntity> whom(LivingEntityPatch<?> patch) {
        LivingEntity mover = patch.getOriginal();
        double reach = SorceryConfig.STRENGTHENED.zoneShadowBlocks.get();
        Vec3 eye = mover.getEyePosition();
        Vec3 look = mover.getViewVector(1.0F);
        Vec3 ahead = look.multiply(1.0, 0.0, 1.0).normalize();
        List<LivingEntity> there = mover.level().getEntitiesOfClass(LivingEntity.class, mover.getBoundingBox().inflate(reach, LEVEL, reach),
            other -> other != mover && other.isAlive() && other.isPickable() && SpecialPaths.isWorthAChase(patch, other) && mayBeHurt(mover, other) && flat(mover, other).length() <= reach
                && Math.abs(other.getY() - mover.getY()) <= LEVEL && mover.hasLineOfSight(other));
        Comparator<LivingEntity> nearest = Comparator.comparingDouble(mover::distanceToSqr);
        return there.stream().filter(other -> LongLeap.isLookedAt(other.getBoundingBox(), eye, eye.add(look.scale(2.0 * reach)))).min(nearest)
            .or(() -> there.stream().filter(other -> flat(mover, other).normalize().dot(ahead) >= AHEAD).min(nearest));
    }

    /** Another player who is no team mate and can be hurt at all, and every other living thing. Both sides. */
    static boolean mayBeHurt(LivingEntity mover, LivingEntity other) {
        return !(other instanceof Player rival) || !rival.isCreative() && !rival.isSpectator() && mover instanceof Player player && player.canHarmPlayer(rival);
    }

    /** Whom this clip was told of; null when it was told of nobody, or he is not there any more. Any side. */
    @Nullable
    static LivingEntity target(LivingEntityPatch<?> patch, AnimationAccessor<? extends StaticAnimation> clip) {
        int id = patch.getAnimator().getVariables().get(EpicFightSynchedAnimationVariableKeys.TARGET_ENTITY.get(), clip).orElse(-1);
        return patch.getOriginal().level().getEntity(id) instanceof LivingEntity there && there.isAlive() ? there : null;
    }

    /** While nobody sees him: as fast as it takes to be there in time, up and down steps on the way. A wall stops him, and so does a deep hole. For {@code COORD_GET}. */
    public static MoveCoordGetter toHim(AnimationAccessor<? extends StaticAnimation> clip, double standOff) {
        return (self, patch, sheet, before, now) -> {
            LivingEntity mover = patch.getOriginal();
            LivingEntity enemy = self.isLinkAnimation() ? null : target(patch, clip);
            Vec3 step = enemy == null ? Vec3.ZERO : step(mover, enemy, standOff, before, now, ZoneShadowRules.IS_GONE_FOR, ZoneShadowRules.MOST_IN_A_TICK);
            return new Vec3f((float) step.x, goesUp(mover, step), (float) step.z);
        };
    }

    /**
     * The last step, in the open: at whoever it is, and no further than a step can be. After the blow as drawn, but not through him. For {@code COORD_GET}.
     *
     * @param arrives seconds in the clip at which the fist does
     * @param most    blocks in a tick
     */
    public static MoveCoordGetter upToHim(AnimationAccessor<? extends StaticAnimation> clip, double standOff, float arrives, double most) {
        MoveCoordGetter drawn = SpecialPaths.stopsAtEdges(0.0F, TOO_DEEP);
        return (self, patch, sheet, before, now) -> {
            Vec3f asDrawn = drawn.get(self, patch, sheet, before, now);
            LivingEntity mover = patch.getOriginal();
            LivingEntity enemy = self.isLinkAnimation() ? null : target(patch, clip);
            if (enemy == null) {
                return asDrawn;
            }
            if (before < arrives) {
                Vec3 step = step(mover, enemy, standOff, before, now, arrives, most);
                return new Vec3f((float) step.x, 0.0F, (float) step.z);
            }
            double room = flat(mover, enemy).length() - away(enemy, standOff);
            return room < Math.sqrt(asDrawn.x * asDrawn.x + asDrawn.z * asDrawn.z) ? new Vec3f(0.0F, asDrawn.y, 0.0F) : asDrawn;
        };
    }

    private static Vec3 step(LivingEntity mover, LivingEntity enemy, double standOff, float before, float now, float arrives, double most) {
        Vec3 way = flat(mover, enemy);
        Vec3 step = way.normalize().scale(ZoneShadowRules.blocks(way.length() - away(enemy, standOff), before, now, arrives, most));
        boolean overAHole = mover.level().noCollision(mover, mover.getBoundingBox().move(step).expandTowards(0.0, -TOO_DEEP, 0.0));
        return overAHole ? Vec3.ZERO : step;
    }

    /** Blocks up for a step that is in his way, else down to the floor. */
    private static float goesUp(LivingEntity mover, Vec3 step) {
        AABB here = mover.getBoundingBox();
        if (!mover.level().noCollision(mover, here.move(step))) {
            for (double up = HALF_A_STEP; up <= CLIMBS; up += HALF_A_STEP) {
                if (mover.level().noCollision(mover, here.expandTowards(0.0, up, 0.0)) && mover.level().noCollision(mover, here.move(step).move(0.0, up, 0.0))) {
                    return (float) up;
                }
            }
        }
        return -SINKS;
    }

    private static double away(LivingEntity enemy, double standOff) {
        return VanishRules.fromTheMiddle(standOff, enemy.getBbWidth());
    }

    private static Vec3 flat(LivingEntity from, LivingEntity to) {
        return to.position().subtract(from.position()).multiply(1.0, 0.0, 1.0);
    }
}
