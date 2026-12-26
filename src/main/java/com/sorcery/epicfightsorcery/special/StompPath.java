package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationVariables;
import yesman.epicfight.api.animation.AnimationVariables.IndependentVariableKey;
import yesman.epicfight.api.animation.TransformSheet;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The way of the Trickster's special in the air, tick by tick on his own client: out of any height a hop up, over to whoever stands in front
 * of him, a moment at the top, and down like a stone. The clip lifts nobody. Pressed high up he goes ahead no further than out of a
 * jump, and all of it before he drops, so he never slides through the air.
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
     */
    private record Leap(@Nullable Vec3 from, double ahead, double rise) {}

    private static final IndependentVariableKey<Optional<Leap>> LEAP = AnimationVariables.unsyncIndependent(animator -> Optional.empty(), true);

    /** His own client, when the clip begins: how fast he was. A tick later the clip has taken his speed away. */
    public static void begins(LivingEntityPatch<?> patch, AssetAccessor<? extends StaticAnimation> clip) {
        LivingEntity mover = patch.getOriginal();
        double speed = new Vec3(mover.getX() - mover.xo, 0.0, mover.getZ() - mover.zo).dot(SpecialPaths.ahead(patch.getYRot()));
        double ahead = Mth.lerp(Mth.clamp(speed / SPRINTS, 0.0, 1.0), AHEAD, AHEAD_OUT_OF_A_SPRINT);
        if (clip.get() instanceof SpecialAnimation stomp) {
            patch.getAnimator().getVariables().put(LEAP, stomp.getAccessor(), Optional.of(new Leap(null, ahead, 0.0)));
        }
    }

    /** One tick of the way, in blocks of the world. For {@code COORD_GET}. */
    public static Vec3f goes(DynamicAnimation self, LivingEntityPatch<?> patch, TransformSheet sheet, float before, float now) {
        if (!(self.getRealAnimation().get() instanceof SpecialAnimation clip)) {
            return new Vec3f();
        }
        LivingEntity mover = patch.getOriginal();
        boolean blends = self.isLinkAnimation();
        Leap leap = patch.getAnimator().getVariables().getOrDefault(LEAP, clip.getAccessor()).orElse(new Leap(null, AHEAD, 0.0));
        if (!blends && before >= DROPS - 0.001F) {
            if (now <= LANDS || !SpecialPaths.isCaught(mover)) {
                return new Vec3f(0.0F, SpecialPaths.isCaught(mover) ? 0.0F : drop(leap, mover, now), 0.0F);
            }
            // He is down: from here on he goes as drawn.
            Vec3f drawn = SpecialPaths.stopsAtEdges(0.0F, 2.5).get(self, patch, sheet, before, now);
            return new Vec3f(drawn.x, 0.0F, drawn.z);
        }
        if (leap.from() == null) {
            leap = new Leap(mover.position(), leap.ahead(), SpecialPaths.roomAbove(mover, mover.position(), SorceryConfig.SPECIAL.stompHop.get()));
            patch.getAnimator().getVariables().put(LEAP, clip.getAccessor(), Optional.of(leap));
        }
        // While he blends into the clip he is on his way already, or a run would stop dead.
        float blend = clip.getTransitionTime();
        double from = blends ? before - blend : before;
        double to = blends ? now - blend : now;
        Vec3 ahead = SpecialPaths.ahead(patch.getYRot());
        double blocks = left(patch, leap, ahead) * AirDropRules.partOf(from, to, DROPS);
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
        double enemy = Math.min(inTheWay, SpecialPaths.distanceToFirst(mover, floor, patch.getYRot(), most, other -> SpecialPaths.isWorthAChase(patch, other)));
        return Double.isInfinite(enemy) ? drawn : Math.max(0.0, enemy - STAND_OFF);
    }
}
