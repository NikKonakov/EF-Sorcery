package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationVariables;
import yesman.epicfight.api.animation.AnimationVariables.IndependentVariableKey;
import yesman.epicfight.api.animation.TransformSheet;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.registry.entries.EpicFightSynchedAnimationVariableKeys;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The way of the Trickster's special in the air, tick by tick on his own client: out of any height a hop up, over to whoever stands in front
 * of him, a moment at the top, and down like a stone. The clip lifts nobody. Pressed high up he goes ahead no further than out of a
 * jump, and all of it before he drops, so he never slides through the air.
 * <p>
 * With Focus he hops higher and comes down where he looks ({@link #placeHeLooksAt}): over whoever stands in front, and also down from a roof.
 */
public final class StompPath {
    private StompPath() {}

    /** Seconds in the clip: he begins to rise, he is up, he lets himself fall, and feet and fists meet the floor. */
    private static final float RISES = 0.033F;
    private static final float IS_UP = 0.499F;
    /** On a whole tick, or the last step ahead would fall together with the first one down. */
    private static final float DROPS = 0.550F;
    public static final float LANDS = 0.700F;

    /** Between his middle and the enemy's when he lands: the fists come down 0.4 blocks ahead of him, at the enemy's feet. */
    private static final double STAND_OFF = 1.24;
    /** Blocks ahead out of a jump on the spot, and out of a sprint, which is so many blocks a tick. */
    private static final double AHEAD = 1.0;
    private static final double AHEAD_OUT_OF_A_SPRINT = 2.3;
    private static final double SPRINTS = 0.28;
    /** And so much further for somebody who is worth it. More would look like flying. */
    private static final double CATCHES_UP = 1.5;
    /** From higher up than this he does not look for anybody. */
    private static final double LOOKS_DOWN = 16.0;

    /**
     * @param from  where he pressed the key; null until his first tick
     * @param ahead blocks he goes with nobody there
     * @param rise  blocks he goes up
     * @param place where he comes down with Focus; null = as far ahead as he goes
     */
    private record Leap(@Nullable Vec3 from, double ahead, double rise, @Nullable Vec3 place) {}

    private static final IndependentVariableKey<Optional<Leap>> LEAP = AnimationVariables.unsyncIndependent(animator -> Optional.empty(), true);

    /** His own client, when the clip begins: how fast he was. A tick later the clip has taken his speed away. */
    public static void begins(LivingEntityPatch<?> patch, AssetAccessor<? extends StaticAnimation> clip) {
        LivingEntity mover = patch.getOriginal();
        double speed = new Vec3(mover.getX() - mover.xo, 0.0, mover.getZ() - mover.zo).dot(SpecialPaths.ahead(patch.getYRot()));
        double ahead = Mth.lerp(Mth.clamp(speed / SPRINTS, 0.0, 1.0), AHEAD, AHEAD_OUT_OF_A_SPRINT);
        if (clip.get() instanceof SpecialAnimation stomp) {
            patch.getAnimator().getVariables().put(LEAP, stomp.getAccessor(), Optional.of(new Leap(null, ahead, 0.0, null)));
        }
    }

    /** The same for the one with Focus: how fast he was does not matter, the server has told him where ({@link #tellsWhere}). */
    public static void beginsFar(LivingEntityPatch<?> patch, AssetAccessor<? extends StaticAnimation> clip) {
        if (clip.get() instanceof SpecialAnimation stomp) {
            patch.getAnimator().getVariables().put(LEAP, stomp.getAccessor(), Optional.of(new Leap(null, AHEAD, 0.0, null)));
        }
    }

    /** Server, before the clip is sent: his own client, which moves him, has turned his head by then. */
    static void tellsWhere(LivingEntityPatch<?> patch, AnimationAccessor<SpecialAnimation> clip, Vec3 place) {
        patch.getAnimator().getVariables().put(EpicFightSynchedAnimationVariableKeys.DESTINATION.get(), clip, place);
    }

    /** Whoever stands so near to that place is meant: he comes down in front of him. */
    private static final double IS_MEANT = 1.5;
    /** Somebody has to be about, or he would only travel. */
    private static final double ENEMIES_WITHIN = 8.0;
    /** So far his look finds the floor. */
    private static final double LOOKS = 32.0;
    /** A wall he looks at stops him so many blocks before it. */
    private static final double BEFORE_A_WALL = 0.5;

    /**
     * The floor he looks at, no further away than the setting says. Empty when the ordinary hop gets there too, no enemy is about, something is in the way
     * up there, or no floor is under it.
     */
    static Optional<Vec3> placeHeLooksAt(LivingEntityPatch<?> patch) {
        LivingEntity mover = patch.getOriginal();
        List<LivingEntity> enemies = mover.level().getEntitiesOfClass(LivingEntity.class, mover.getBoundingBox().inflate(ENEMIES_WITHIN, LOOKS_DOWN, ENEMIES_WITHIN),
            other -> other != mover && other.isAlive() && other.isPickable() && BlowTargets.isWorthAChase(patch, other));
        Vec3 eye = mover.getEyePosition();
        Vec3 look = mover.getViewVector(1.0F);
        BlockHitResult seen = mover.level().clip(new ClipContext(eye, eye.add(look.scale(LOOKS)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mover));
        double blocks = seen.getLocation().subtract(eye).horizontalDistance() - (seen.getType() != HitResult.Type.MISS && seen.getDirection().getAxis().isHorizontal() ? BEFORE_A_WALL : 0.0);
        // Whoever he looks at himself is meant, and not the floor behind him. In a jump his look goes over the heads of those in front.
        LivingEntity lookedAt = enemies.stream().filter(other -> other.getBoundingBox().clip(eye, seen.getLocation()).isPresent())
            .min(Comparator.comparingDouble(mover::distanceToSqr)).orElse(null);
        if (lookedAt != null) {
            blocks = Math.min(blocks, lookedAt.position().subtract(eye).horizontalDistance());
        }
        Vec3 way = look.multiply(1.0, 0.0, 1.0).normalize();
        double far = Math.min(blocks, SorceryConfig.STRENGTHENED.farStompBlocks.get());
        if (enemies.isEmpty() || far <= AHEAD_OUT_OF_A_SPRINT) {
            return Optional.empty();
        }
        double rise = SpecialPaths.roomAbove(mover, mover.position(), SorceryConfig.STRENGTHENED.farStompHopBlocks.get());
        Vec3 place = mover.position().add(way.scale(far));
        LivingEntity meant = enemies.stream().filter(other -> other.position().subtract(place).horizontalDistance() <= IS_MEANT)
            .min(Comparator.comparingDouble(other -> other.position().subtract(place).horizontalDistance())).orElse(null);
        Vec3 wanted = meant == null ? place : inFrontOf(mover, meant);
        if (wanted.subtract(mover.position()).horizontalDistance() <= AHEAD_OUT_OF_A_SPRINT) {
            return Optional.empty();
        }
        // Up there he goes straight; under the place there has to be a floor.
        Vec3 up = mover.position().add(0.0, rise + mover.getBbHeight() / 2.0, 0.0);
        Vec3 over = new Vec3(wanted.x, up.y, wanted.z);
        BlockHitResult floor = mover.level().clip(new ClipContext(over, over.subtract(0.0, rise + LOOKS_DOWN, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mover));
        boolean isFree = mover.level().clip(new ClipContext(up, over, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mover)).getType() == HitResult.Type.MISS;
        return isFree && floor.getType() != HitResult.Type.MISS ? Optional.of(floor.getLocation()) : Optional.empty();
    }

    private static Vec3 inFrontOf(LivingEntity mover, LivingEntity enemy) {
        Vec3 way = enemy.position().subtract(mover.position()).multiply(1.0, 0.0, 1.0);
        return enemy.position().subtract(way.normalize().scale(Math.min(STAND_OFF, way.length())));
    }

    /** One tick of the way, in blocks of the world. For {@code COORD_GET}. */
    public static Vec3f goes(DynamicAnimation self, LivingEntityPatch<?> patch, TransformSheet sheet, float before, float now) {
        if (!(self.getRealAnimation().get() instanceof SpecialAnimation clip)) {
            return new Vec3f();
        }
        LivingEntity mover = patch.getOriginal();
        boolean blends = self.isLinkAnimation();
        Leap leap = patch.getAnimator().getVariables().getOrDefault(LEAP, clip.getAccessor()).orElse(new Leap(null, AHEAD, 0.0, null));
        if (!blends && before >= DROPS - 0.001F) {
            if (now <= LANDS || !SpecialPaths.isCaught(mover)) {
                return new Vec3f(0.0F, SpecialPaths.isCaught(mover) ? 0.0F : drop(leap, mover, now), 0.0F);
            }
            // He is down: from here on he goes as drawn.
            Vec3f drawn = SpecialPaths.stopsAtEdges(0.0F, 2.5).get(self, patch, sheet, before, now);
            return new Vec3f(drawn.x, 0.0F, drawn.z);
        }
        if (leap.from() == null) {
            Vec3 told = patch.getAnimator().getVariables().get(EpicFightSynchedAnimationVariableKeys.DESTINATION.get(), clip.getAccessor()).orElse(null);
            double hop = told == null ? SorceryConfig.SPECIAL.stompHop.get() : SorceryConfig.STRENGTHENED.farStompHopBlocks.get();
            leap = new Leap(mover.position(), leap.ahead(), SpecialPaths.roomAbove(mover, mover.position(), hop), told);
            patch.getAnimator().getVariables().put(LEAP, clip.getAccessor(), Optional.of(leap));
        }
        // While he blends into the clip he is on his way already, or a run would stop dead.
        float blend = clip.getTransitionTime();
        double from = blends ? before - blend : before;
        double to = blends ? now - blend : now;
        // To that place he goes straight, however he turns; nobody in between stops him, because he is over them.
        Vec3 ahead = leap.place() == null ? SpecialPaths.ahead(patch.getYRot()) : leap.place().subtract(mover.position()).multiply(1.0, 0.0, 1.0).normalize();
        double left = leap.place() == null ? left(patch, leap, ahead) : leap.place().subtract(mover.position()).horizontalDistance();
        double blocks = left * AirDropRules.partOf(from, to, DROPS);
        double up = blends ? AirDropRules.brakes(true, SpecialRules.fallSpeed(mover.fallDistance))
            : leap.rise() * (AirDropRules.risen((to - RISES) / (IS_UP - RISES)) - AirDropRules.risen((from - RISES) / (IS_UP - RISES)));
        return new Vec3f((float) (ahead.x * blocks), (float) up + (blends ? 0.0F : drop(leap, mover, now)), (float) (ahead.z * blocks));
    }

    /**
     * What he falls in the tick that ends at this moment of the clip; nothing before he lets himself fall. How fast follows from how
     * far he has fallen, not from the clip, which stands still while he comes down from high up.
     */
    private static float drop(Leap leap, LivingEntity mover, float now) {
        if (now <= DROPS + 0.0005F) {
            return 0.0F;
        }
        double fallen = leap.from() == null ? 0.0 : leap.from().y + leap.rise() - mover.getY();
        return (float) -AirDropRules.drops(fallen < 0.45 ? 1.0 : fallen < 1.4 ? 2.0 : 3.0);
    }

    /** Blocks he still has to go ahead: up to the first one in his way, further for an enemy, else as far as he has begun to. */
    private static double left(LivingEntityPatch<?> patch, Leap leap, Vec3 ahead) {
        LivingEntity mover = patch.getOriginal();
        Vec3 place = mover.position();
        double drawn = Math.max(0.0, leap.ahead() - place.subtract(leap.from()).dot(ahead));
        Vec3 floor = place.subtract(0.0, SpecialPaths.heightAboveFloor(mover, LOOKS_DOWN), 0.0);
        double most = drawn + Math.min(CATCHES_UP, SorceryConfig.SPECIAL.chaseCatchUp()) + STAND_OFF;
        double inTheWay = SpecialPaths.distanceToFirst(mover, floor, patch.getYRot(), drawn + STAND_OFF, other -> true);
        double enemy = Math.min(inTheWay, SpecialPaths.distanceToFirst(mover, floor, patch.getYRot(), most, other -> BlowTargets.isWorthAChase(patch, other)));
        return Double.isInfinite(enemy) ? drawn : Math.max(0.0, enemy - STAND_OFF);
    }
}
