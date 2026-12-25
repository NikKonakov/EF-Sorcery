package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.fist.PhaseClock;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.AnimationVariables;
import yesman.epicfight.api.animation.AnimationVariables.IndependentVariableKey;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.Keyframe;
import yesman.epicfight.api.animation.TransformSheet;
import yesman.epicfight.api.animation.property.MoveCoordFunctions;
import yesman.epicfight.api.animation.property.MoveCoordFunctions.MoveCoordSetter;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The way of a special out of a sprint whose clip is drawn as one charge: run, gather, push off, drive on.
 * <ul>
 *   <li>With nobody in the way he goes as drawn, so that no foot slides.</li>
 *   <li>With somebody near, the clip begins later ({@link Later}) and the run-up is one curve of speed that ends at him
 *       when the attack begins ({@link RunUpRules#next}).</li>
 *   <li>From there on he goes as drawn, and gathers speed when he was slow ({@link RunUpRules#drives}).</li>
 * </ul>
 * Where the attack begins is {@code Moments.strikes}; the hit window has to open there too. The player's own client
 * moves him, as in {@link SpecialPaths}.
 *
 * @param phases   whose distance counts
 * @param standOff blocks between the player and the enemy's middle when the attack begins
 * @param later    the later beginnings, the one for the nearest enemy first
 */
public record RunUp(SpecialPhases phases, float standOff, List<Later> later) implements SprintWay {

    /**
     * A later beginning of the clip.
     *
     * @param upTo   for an enemy up to so many blocks away at the press
     * @param skips  seconds of the clip that are left out
     * @param windUp how much of the wind-up's seconds are left, 0 to 1
     */
    public record Later(float upTo, float skips, float windUp) {}

    /** Blocks per second of the run in the clips. */
    private static final float DRAWN_SPEED = 5.6F;
    /** Whoever is a little further away than a run at this speed carries him is run up to a little faster. */
    private static final float HURRIES = 1.35F;

    /** Blocks per second he had after the last tick. */
    private static final IndependentVariableKey<Float> SPEED = AnimationVariables.unsyncIndependent(animator -> 0.0F, true);

    @Override
    public MoveCoordSetter begins() {
        return MoveCoordFunctions.RAW_COORD;
    }

    @Override
    public MoveCoordSetter way() {
        return (self, patch, sheet) -> {
            AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
            if (self.getRealAnimation().get() instanceof SpecialAnimation clip) {
                sheet.readFrom(step(self, clip, patch, playing.getPrevElapsedTime(), playing.getElapsedTime()));
            }
        };
    }

    /** The way of this one tick, from one moment of the clip to a later one. */
    private TransformSheet step(DynamicAnimation self, SpecialAnimation clip, LivingEntityPatch<?> patch, float from, float to) {
        PhaseClock clock = clip.clock(patch);
        TransformSheet drawn = clip.getCoord();
        float strikes = clock.drawn().strikes();
        boolean blends = self.isLinkAnimation();
        // Real seconds, also when a hit has stopped the picture for a moment.
        float seconds = blends ? to - from : clock.secondsBetween(from, to);
        float left = blends ? self.getTotalTime() - from + clock.secondsBetween(clock.drawn().start().enters(), strikes)
            : from < strikes ? clock.secondsBetween(from, strikes) : 0.0F;
        float speed = patch.getAnimator().getVariables().get(SPEED, clip.getAccessor()).orElse(SorceryConfig.specialRunUpSpeed());

        float blocks = 0.0F;
        if (left > 0.0F) {
            float tick = Math.min(seconds, left);
            RunUpRules.Step step = clock.drawn().start().skips() > 0.0F ? upToHim(patch, speed, left, tick)
                : asDrawn(self, clock, drawn, patch, from, Math.min(to, strikes), tick);
            blocks = step.blocks();
            speed = step.speed();
        }
        if (!blends && to > strikes) {
            float begins = Math.max(from, strikes);
            RunUpRules.Step step = RunUpRules.drives(speed, blocksAt(drawn, clock, to) - blocksAt(drawn, clock, begins),
                clock.secondsBetween(begins, to));
            blocks += step.blocks();
            speed = step.speed();
        }
        patch.getAnimator().getVariables().put(SPEED, clip.getAccessor(), speed);

        Vec3f before = blends ? new Vec3f() : drawn.getInterpolatedTranslation(from);
        Vec3f after = blends ? new Vec3f() : drawn.getInterpolatedTranslation(to);
        // In a loaded clip "forward" is minus z.
        return new TransformSheet(List.of(
            new Keyframe(from, JointTransform.translation(new Vec3f(before.x, before.y, 0.0F))),
            new Keyframe(to, JointTransform.translation(new Vec3f(after.x, after.y, -blocks)))));
    }

    private RunUpRules.Step upToHim(LivingEntityPatch<?> patch, float speed, float left, float seconds) {
        float runs = SorceryConfig.specialRunUpSpeed() * left;
        double enemy = distanceToFirst(patch, runs * HURRIES + standOff);
        return RunUpRules.next(speed, Double.isInfinite(enemy) ? runs : (float) enemy - standOff, left, seconds);
    }

    /** With the whole wind-up. Somebody at its far end makes every step a little shorter. */
    private RunUpRules.Step asDrawn(DynamicAnimation self, PhaseClock clock, TransformSheet drawn, LivingEntityPatch<?> patch, float from, float to,
                                    float seconds) {
        float runs = SorceryConfig.specialRunUpSpeed();
        float enters = clock.drawn().start().enters();
        float step = self.isLinkAnimation() ? runs * seconds : blocksAt(drawn, clock, to) - blocksAt(drawn, clock, from);
        float whole = blocksAt(drawn, clock, clock.drawn().strikes()) - (self.isLinkAnimation()
            ? blocksAt(drawn, clock, enters) - runs * (self.getTotalTime() - from) : blocksAt(drawn, clock, from));
        float share = SpecialRules.shareOfTheWay((float) distanceToFirst(patch, whole + standOff), whole, standOff);
        return new RunUpRules.Step(step * share, seconds > 0.0F ? step * share / seconds : runs);
    }

    private static double distanceToFirst(LivingEntityPatch<?> patch, float reach) {
        LivingEntity mover = patch.getOriginal();
        return SpecialPaths.distanceToFirst(mover, mover.position(), patch.getYRot(), reach, other -> true);
    }

    /**
     * Blocks from the beginning of the clip to this moment of it with nobody there. As drawn; the two settings, the speed
     * of the run-up and the distance of the attack, make their part longer or shorter.
     */
    private float blocksAt(TransformSheet drawn, PhaseClock clock, float time) {
        float strikes = clock.drawn().strikes();
        float closes = clock.drawn().closes();
        float runUp = SorceryConfig.specialRunUpSpeed() / DRAWN_SPEED;
        if (time <= strikes) {
            return runUp * drawnAt(drawn, time);
        }
        float attack = drawnAt(drawn, closes) - drawnAt(drawn, strikes);
        float longer = attack > 0.0F ? SorceryConfig.specialAttackBlocks(phases) / attack : 1.0F;
        return runUp * drawnAt(drawn, strikes) + longer * (drawnAt(drawn, Math.min(time, closes)) - drawnAt(drawn, strikes))
            + Math.max(0.0F, drawnAt(drawn, time) - drawnAt(drawn, closes));
    }

    private static float drawnAt(TransformSheet drawn, float time) {
        return drawn.getInterpolatedTranslation(0.0F).z - drawn.getInterpolatedTranslation(time).z;
    }

    @Override
    public float blocks(PhaseClock clock) {
        // About the speed of the run all the way: he gathers in the middle and pushes off at the end.
        return SorceryConfig.specialRunUpSpeed() * clock.secondsUntil(clock.drawn().strikes()) + SorceryConfig.specialAttackBlocks(phases);
    }

    @Override
    public float leavesOut(LivingEntityPatch<?> patch, SpecialAnimation clip) {
        double enemy = distanceToFirst(patch, later.get(later.size() - 1).upTo());
        return later.stream().filter(begin -> enemy <= begin.upTo()).findFirst().map(Later::skips).orElse(0.0F);
    }

    @Override
    public PhaseClock clock(PhaseClock whole, float leftOut) {
        return later.stream().filter(begin -> begin.skips() == leftOut).findFirst()
            .map(begin -> whole.begunLater(begin.skips(), begin.windUp())).orElse(whole);
    }
}
