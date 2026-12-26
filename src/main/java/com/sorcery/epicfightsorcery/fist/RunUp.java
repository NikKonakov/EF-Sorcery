package com.sorcery.epicfightsorcery.fist;

import com.sorcery.epicfightsorcery.special.SpecialPaths;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.AnimationVariables;
import yesman.epicfight.api.animation.AnimationVariables.IndependentVariableKey;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.Keyframe;
import yesman.epicfight.api.animation.TransformSheet;
import yesman.epicfight.api.animation.property.MoveCoordFunctions;
import yesman.epicfight.api.animation.property.MoveCoordFunctions.MoveCoordSetter;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The way of an attack out of a sprint whose clip is drawn as one charge: run, gather, push off or jump, drive on. For
 * specials ({@code special/SpecialAnimation}) and for ordinary hits ({@link SprintHit}).
 * <ul>
 *   <li>With nobody in the way he goes as drawn, so that no foot slides.</li>
 *   <li>With somebody near, the clip begins later ({@link Later}) and the run-up is one curve of speed that ends at him
 *       when the limb arrives ({@link RunUpRules#next}, and with a jump {@link RunUpRules#leaps}).</li>
 *   <li>From there on he goes as drawn. On the floor he gathers speed when he was slow ({@link RunUpRules#drives}); in the
 *       air he never gets faster ({@link RunUpRules#glides}), and whoever he hits takes some of his speed.</li>
 * </ul>
 * The player's own client moves him, as in {@code special/SpecialPaths}.
 *
 * @param speed        blocks per second of the run; asked while the clip plays, because it is a config value
 * @param attackBlocks blocks from the moment the attack begins to its end; the same
 * @param drawnBlocks  how many of them are drawn
 * @param standOff     blocks between the player and the enemy's middle when the limb arrives
 * @param takesOff     seconds in the clip at which he leaves the floor; {@code arrives} for a move that stays on it
 * @param arrives      seconds in the clip at which the limb arrives; the hit window is open then
 * @param later        the later beginnings, the one for the nearest enemy first; empty for a clip that always begins at its beginning
 * @param staysAtHim   from the arrival on he goes no further than up to the first one in the way
 * @param keeps        what is left of his speed when he kicks somebody in the air, 0 to 1
 * @param quickens     up to somebody he gets faster from step to step, in place of arriving at the speed of his run
 * @param looksAside   with nobody in the way he also stops at somebody this many blocks beside it; 0 = he runs past
 */
public record RunUp(Supplier<Float> speed, Supplier<Float> attackBlocks, float drawnBlocks, float standOff, float takesOff, float arrives,
                    List<Later> later, boolean staysAtHim, float keeps, boolean quickens, double looksAside) {

    public RunUp(Supplier<Float> speed, Supplier<Float> attackBlocks, float drawnBlocks, float standOff, float takesOff, float arrives, List<Later> later) {
        this(speed, attackBlocks, drawnBlocks, standOff, takesOff, arrives, later, false, AFTER_A_KICK, false, 0.0);
    }

    /** The same for a limb that stays at the first one it meets, wherever on the way that is: the sole of the slide. */
    public RunUp stayingAtHim() {
        return new RunUp(speed, attackBlocks, drawnBlocks, standOff, takesOff, arrives, later, true, keeps, quickens, looksAside);
    }

    /** The same for a kick into which he puts all of himself: more of his speed is left. */
    public RunUp keeping(float share) {
        return new RunUp(speed, attackBlocks, drawnBlocks, standOff, takesOff, arrives, later, staysAtHim, share, quickens, looksAside);
    }

    /** The same for a clip of few long strides, each longer than the one before ({@link RunUpRules#quickens}). */
    public RunUp quickening() {
        return new RunUp(speed, attackBlocks, drawnBlocks, standOff, takesOff, arrives, later, staysAtHim, keeps, true, looksAside);
    }

    /** The same for a blow that is wider than the way: he does not run past somebody whom it would meet. */
    public RunUp lookingAside(double blocks) {
        return new RunUp(speed, attackBlocks, drawnBlocks, standOff, takesOff, arrives, later, staysAtHim, keeps, quickens, blocks);
    }

    private Optional<SpecialPaths.Ahead> whoIsAhead(LivingEntity mover, float yaw, double reach) {
        return SpecialPaths.whoIsAhead(mover, yaw, reach).or(() -> SpecialPaths.whoIsAheadOrBeside(mover, yaw, reach, looksAside));
    }

    /**
     * A later beginning of the clip.
     *
     * @param upTo   for an enemy up to so many blocks away at the press; for one who walks towards him, when the blow arrives
     * @param skips  seconds of the clip that are left out
     * @param windUp how much of the wind-up's seconds are left, 0 to 1
     */
    public record Later(float upTo, float skips, float windUp) {}

    /** Blocks per second of the run in the clips: a sprint. */
    public static final float SPRINT = 5.6F;
    /** Whoever is a little further away than a run at this speed carries him is run up to a little faster. */
    private static final float HURRIES = 1.35F;
    /** And so many blocks further than his way goes he still makes it up to somebody. */
    private static final float STRETCHES = 1.1F;
    /** An enemy who comes towards him this fast, in blocks per second, is still seen in time. */
    private static final float FASTEST_ENEMY = 6.0F;
    /** What is left of it in most kicks. */
    private static final float AFTER_A_KICK = 0.75F;

    /** Both sides: seconds at the beginning of the clip that are left out this time. */
    public static final IndependentVariableKey<Float> LEFT_OUT = AnimationVariables.unsyncIndependent(animator -> 0.0F, true);

    /** Blocks per second he had after the last tick. */
    private static final IndependentVariableKey<Float> SPEED = AnimationVariables.unsyncIndependent(animator -> 0.0F, true);

    /** Epic Fight's hook, asked once before the clip begins. Nobody is moved by it. */
    public MoveCoordSetter begins() {
        return MoveCoordFunctions.RAW_COORD;
    }

    /** Epic Fight's hook for the way of a clip, asked in every tick, also while the body blends into the clip. */
    public MoveCoordSetter way() {
        return (self, patch, sheet) -> {
            AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
            if (self.getRealAnimation().get() instanceof AttackAnimation clip && clip instanceof PhasedClip phased) {
                sheet.readFrom(step(self, clip, phased.clock(patch), patch, playing.getPrevElapsedTime(), playing.getElapsedTime()));
            }
        };
    }

    /** The way of this one tick, from one moment of the clip to a later one. */
    private TransformSheet step(DynamicAnimation self, AttackAnimation clip, PhaseClock clock, LivingEntityPatch<?> patch, float from, float to) {
        Drawn drawn = new Drawn(clip.getCoord(), clock.drawn().strikes(), clock.drawn().closes());
        boolean blends = self.isLinkAnimation();
        float enters = clock.drawn().start().enters();
        // Real seconds, also when the clip stands still for a moment.
        float seconds = blends ? to - from : clock.secondsBetween(from, to);
        float blendLeft = blends ? self.getTotalTime() - from : 0.0F;
        float left = blends ? blendLeft + clock.secondsBetween(enters, arrives) : from < arrives ? clock.secondsBetween(from, arrives) : 0.0F;
        float now = patch.getAnimator().getVariables().get(SPEED, clip.getAccessor()).orElseGet(speed);

        float blocks = 0.0F;
        if (left > 0.0F) {
            float tick = Math.min(seconds, left);
            boolean beginsLater = clock.drawn().start().skips() > 0.0F;
            float whole = speed.get() * blendLeft + drawn.at(arrives) - drawn.at(blends ? enters : from);
            float reach = beginsLater ? speed.get() * HURRIES * left : whole;
            LivingEntity mover = patch.getOriginal();
            Optional<SpecialPaths.Ahead> enemy = whoIsAhead(mover, patch.getYRot(), reach + STRETCHES + standOff + FASTEST_ENEMY * left);
            float room = enemy.map(him -> RunUpRules.roomAtTheBlow((float) him.blocks() - standOff, him.comesNearer(patch.getYRot()), left))
                .orElse(Float.POSITIVE_INFINITY);
            boolean somebody = room <= reach + STRETCHES;
            RunUpRules.Step step;
            // With the limb out he only goes on: whoever it has met falls, and is nobody to run up to any more.
            boolean isOut = !blends && to >= clip.phases[0].preDelay;
            if (somebody && !isOut) {
                float air = takesOff < arrives ? clock.secondsBetween(Math.max(takesOff, blends ? enters : from), arrives) : 0.0F;
                step = air > 0.0F ? RunUpRules.leaps(now, room, left - air, air, tick)
                    : quickens ? RunUpRules.quickens(now, room, left, tick) : RunUpRules.next(now, room, left, tick);
            } else if (somebody || beginsLater) {
                step = new RunUpRules.Step(now * tick, now);
            } else {
                float ahead = blends ? speed.get() * tick : drawn.at(Math.min(to, arrives)) - drawn.at(from);
                // Whoever he had run up to may have died of the kick, so nobody is there any more. In the air he still gets no faster.
                step = isOut && takesOff < arrives ? RunUpRules.glides(now, ahead, tick) : new RunUpRules.Step(ahead, tick > 0.0F ? ahead / tick : now);
            }
            blocks = step.blocks();
            now = step.speed();
            if (somebody && takesOff < arrives && !blends && to >= arrives) {
                now *= keeps;
            }
        }
        if (!blends && to > arrives) {
            float begins = Math.max(from, arrives);
            float ahead = drawn.at(to) - drawn.at(begins);
            float rest = clock.secondsBetween(begins, to);
            RunUpRules.Step step = takesOff < arrives ? RunUpRules.glides(now, ahead, rest) : RunUpRules.drives(now, ahead, rest);
            blocks += step.blocks();
            now = step.speed();
        }
        if (staysAtHim && !blends && to >= clip.phases[0].preDelay && blocks > 0.0F) {
            LivingEntity mover = patch.getOriginal();
            double room = SpecialPaths.distanceToFirst(mover, mover.position(), patch.getYRot(), blocks + standOff, other -> true) - standOff;
            if (room < blocks) {
                blocks = (float) Math.max(0.0, room);
                now = seconds > 0.0F ? Math.min(now, blocks / seconds) : now;
            }
        }
        patch.getAnimator().getVariables().put(SPEED, clip.getAccessor(), now);
        return oneTick(clip, blends, from, to, blocks);
    }

    /** The way of one tick for Epic Fight: to the side and up as drawn, and so many blocks ahead. */
    public static TransformSheet oneTick(ActionAnimation clip, boolean blends, float from, float to, float ahead) {
        Vec3f before = blends ? new Vec3f() : clip.getCoord().getInterpolatedTranslation(from);
        Vec3f after = blends ? new Vec3f() : clip.getCoord().getInterpolatedTranslation(to);
        // In a loaded clip "forward" is minus z.
        return new TransformSheet(List.of(
            new Keyframe(from, JointTransform.translation(new Vec3f(before.x, before.y, 0.0F))),
            new Keyframe(to, JointTransform.translation(new Vec3f(after.x, after.y, -ahead)))));
    }

    /** The way of the clip. The two settings make their part of it longer or shorter; the rest stays as drawn. */
    private final class Drawn {
        private final TransformSheet way;
        private final float strikes;
        private final float closes;

        private Drawn(TransformSheet way, float strikes, float closes) {
            this.way = way;
            this.strikes = strikes;
            this.closes = closes;
        }

        /** Blocks from the beginning of the clip to this moment of it. */
        private float at(float time) {
            float longer = speed.get() / SPRINT;
            if (time <= strikes) {
                return longer * inTheClip(time);
            }
            return longer * inTheClip(strikes) + attackBlocks.get() / drawnBlocks * (inTheClip(Math.min(time, closes)) - inTheClip(strikes))
                + (time > closes ? inTheClip(time) - inTheClip(closes) : 0.0F);
        }

        private float inTheClip(float time) {
            return way.getInterpolatedTranslation(0.0F).z - way.getInterpolatedTranslation(time).z;
        }
    }

    /** Blocks from the press to the end of the attack with nobody in the way. */
    public float blocks(PhaseClock clock) {
        // About the speed of the run all the way: he gathers in the middle and pushes off at the end.
        return speed.get() * clock.secondsUntil(clock.drawn().strikes()) + attackBlocks.get();
    }

    /**
     * Server, at the press. Seconds at the beginning of the clip that are left out because somebody is near, or will be when
     * the blow arrives.
     *
     * @param whole the clock of the clip with nothing left out
     */
    public float leavesOut(LivingEntityPatch<?> patch, PhaseClock whole) {
        if (later.isEmpty()) {
            return 0.0F;
        }
        float furthest = later.getLast().upTo() + FASTEST_ENEMY * whole.secondsUntil(arrives);
        SpecialPaths.Ahead enemy = whoIsAhead(patch.getOriginal(), patch.getYRot(), furthest).orElse(null);
        if (enemy == null) {
            return 0.0F;
        }
        float nearer = enemy.comesNearer(patch.getYRot());
        return later.stream().filter(begin -> enemy.blocks() - nearer * clock(whole, begin.skips()).secondsUntil(arrives) <= begin.upTo())
            .findFirst().map(Later::skips).orElse(0.0F);
    }

    /** The clock of the clip when so much of it is left out. */
    public PhaseClock clock(PhaseClock whole, float leftOut) {
        return later.stream().filter(begin -> begin.skips() == leftOut).findFirst()
            .map(begin -> whole.begunLater(begin.skips(), begin.windUp())).orElse(whole);
    }
}
