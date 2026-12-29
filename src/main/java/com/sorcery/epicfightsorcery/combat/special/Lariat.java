package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationVariables;
import yesman.epicfight.api.animation.AnimationVariables.IndependentVariableKey;
import yesman.epicfight.api.animation.TransformSheet;
import yesman.epicfight.api.animation.property.AnimationProperty.PlaybackSpeedModifier;
import yesman.epicfight.api.animation.property.MoveCoordFunctions.MoveCoordGetter;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Powerhouse's special out of a jump: the arm goes far back, he flies stretched behind it and takes everybody in front of
 * him by the neck. {@link LariatRules} has the numbers.
 * <p>
 * The first half runs on the player's own client, which moves him; the second one on the server, which asks whom the arm meets.
 */
public final class Lariat {
    private Lariat() {}

    private static final float ONE_TICK = 0.05F;

    /** The picture with the arm back waits until he has come down to the height from which the rest is drawn. */
    public static final PlaybackSpeedModifier WAITS =
        SpecialPaths.waitsAt(LariatRules.THROWS, faller -> above(faller) <= LariatRules.FROM + 0.01);

    /** Out of the air an edge is a jump deeper. */
    private static final MoveCoordGetter AS_DRAWN = SpecialPaths.stopsAtEdges(0.0F, 4.0);

    /** The part of the flight he makes this time. It is settled as he throws himself forward, because then the enemy flies away himself. */
    private static final IndependentVariableKey<Optional<Double>> SHARE = AnimationVariables.unsyncIndependent(animator -> Optional.empty(), true);

    private static double above(LivingEntity mover) {
        return SpecialPaths.heightAboveFloor(mover, SpecialAims.MOST_ABOVE_FLOOR);
    }

    /** One tick of the way, in blocks of the world. For {@code COORD_GET}. */
    public static Vec3f flies(DynamicAnimation self, LivingEntityPatch<?> patch, TransformSheet sheet, float before, float now) {
        LivingEntity mover = patch.getOriginal();
        Vec3f step = AS_DRAWN.get(self, patch, sheet, before, now);
        boolean blends = self.isLinkAnimation();
        step.y = (float) LariatRules.sinks(above(mover), blends ? 0.0F : before, blends ? 0.0F : now, SpecialRules.fallsIn(mover.fallDistance, 1.0F));
        if (!blends && before < LariatRules.LANDS) {
            Vec3 ahead = SpecialPaths.ahead(patch.getYRot());
            double less = (step.x * ahead.x + step.z * ahead.z) * (1.0 - shareOfTheFlight(self, patch, before));
            step.x -= (float) (ahead.x * less);
            step.z -= (float) (ahead.z * less);
        }
        return step;
    }

    private static double shareOfTheFlight(DynamicAnimation self, LivingEntityPatch<?> patch, float before) {
        AnimationVariables variables = patch.getAnimator().getVariables();
        if (before <= LariatRules.THROWS) {
            double flight = SorceryConfig.SPECIAL.lariatBlocks.get();
            Optional<SpecialPaths.Ahead> there = SpecialPaths.whoIsAheadOrBeside(patch.getOriginal(), patch.getYRot(), LariatRules.looks(flight),
                LariatRules.BESIDE);
            variables.put(SHARE, self.getRealAnimation(), Optional.of(LariatRules.shareOfTheFlight(there.map(SpecialPaths.Ahead::blocks).orElse(Double.POSITIVE_INFINITY),
                there.map(ahead -> ahead.who().getBbHeight()).orElse(0.0F), before, flight)));
        }
        return variables.getOrDefault(SHARE, self.getRealAnimation()).orElse(1.0);
    }

    /**
     * Everybody the arm meets, and each in full. The hit box is not asked, because in a tick he flies half a block: in a crowd some would
     * be left standing. In the last tick he is as good as on the floor and the arm at his own knee, and it counts for all of the end of the way, also for
     * the part his own screen has already shown.
     */
    public static void takesThemByTheNeck(ServerPlayerPatch patch, SpecialAnimation clip, Phase phase) {
        ServerPlayer player = patch.getOriginal();
        SpecialCast cast = player.getData(SorceryAttachments.SPECIAL_CAST);
        float now = patch.getAnimator().getPlayerFor(null).getElapsedTime();
        boolean lands = now >= phase.contact - ONE_TICK;
        double feet = player.getY() - (lands ? above(player) : 0.0);
        Vec3 ahead = SpecialPaths.ahead(patch.getYRot());
        Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
        double times = SorceryConfig.STYLE.hitBoxTimes.get();
        double toGo = lands && cast.tookOff != null && cast.lastPlace != null
            ? LariatRules.stillToGo(player.position().subtract(cast.tookOff).dot(ahead), player.position().subtract(cast.lastPlace).dot(ahead),
                SorceryConfig.SPECIAL.lariatBlocks.get()) : 0.0;
        List<LivingEntity> near = FloorWave.inFrontOf(player, player.position(), patch.getYRot(), LariatRules.furthest(toGo, times), -1.0);
        for (LivingEntity other : near) {
            Vec3 to = other.position().subtract(player.getX(), feet, player.getZ());
            double half = other.getBbWidth() / 2.0;
            if (!LariatRules.meets(to.dot(ahead) - half - toGo, to.dot(ahead) + half, to.dot(right) - half, to.dot(right) + half, to.y, to.y + other.getBbHeight(),
                    lands ? phase.contact : now, times)) {
                continue;
            }
            // Only the first one gives cursed energy, or a crowd would pay for the next blow. Whoever is no enemy is met only when nobody else is there.
            boolean first = cast.target == null || cast.target == other;
            cast.target = first ? other : cast.target;
            if (first || BlowTargets.isEnemy(player, other)) {
                SpecialBlows.during(patch, clip.hitOf(phase), SorceryConfig.BALANCE.damage(clip.hitOf(phase)), null, first, () -> SpecialAims.hit(patch, clip, phase, other));
            }
        }
    }
}
