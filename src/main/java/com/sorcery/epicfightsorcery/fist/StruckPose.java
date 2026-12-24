package com.sorcery.epicfightsorcery.fist;

import com.mojang.datafixers.util.Pair;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import java.util.Optional;
import java.util.function.BiPredicate;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.property.AnimationProperty.PoseModifier;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.QuaternionUtils;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * Holds the end of a blow for a moment: the fighter stands in the struck pose, and only then the arm comes
 * back as drawn. The author's rule of 2026-12-24 for every attack of the mod. {@link #hold} puts it on a
 * clip; a new drawing needs no new key frames for it, only the moment at which he stops.
 * {@link StruckPoseRules} is the clock.
 * <p>
 * <b>The pose is only seen.</b> Whatever the clip allows after its "next" it allows out of the pose, at the
 * same moment as without one, and nothing in the game takes him for busy any more. What ends the pose:
 * <ul>
 *   <li>Epic Fight itself plays another clip: the next hit, a special, a dodge, a jump, a fall, crouching,
 *       a stun, and a step. A movement key that is held waits for the first half second
 *       ({@link #holdsTheLegs}, {@code client/LegsInThePose}); in a fight he would never be seen standing.</li>
 *   <li>{@link #hasSomethingElseToDo} for the things that would leave him frozen: something in the hands (a
 *       block, food), which is drawn below the blow's clip, and a push without a stun.</li>
 * </ul>
 */
public final class StruckPose {

    /** The pose of a clip, on the clip itself. */
    private static final StaticAnimationProperty<StruckPose> OF_CLIP = new StaticAnimationProperty<>();

    /** Blocks a tick, a twentieth of a walk. Whoever is moved faster than that does not stand. */
    private static final double PUSHED = 0.01;

    private static final float TICK = 0.05F;

    /** How long he stands. Asked every tick, so a changed setting counts at once. */
    @FunctionalInterface
    public interface Length {
        /**
         * @param patch  who stands there
         * @param stands seconds in the clip at which he stops
         * @param next   seconds in the clip, as drawn, from which something else may follow
         * @param speed  how fast the clip runs
         * @return real seconds; 0 = he does not stop
         */
        float seconds(LivingEntityPatch<?> patch, float stands, float next, float speed);

        /** The moment "next" for this fighter now: a special keeps whoever has missed longer ({@link PhasedClip}). */
        default float next(LivingEntityPatch<?> patch, float next) {
            return next;
        }

        /** False for a pose in which he sits or lies: then his feet stay where they are drawn. */
        default boolean onHisFeet() {
            return true;
        }
    }

    private final StaticAnimation clip;
    private final float stands;
    private final float next;
    private final Length length;

    private StruckPose(StaticAnimation clip, float stands, float next, Length length) {
        this.clip = clip;
        this.stands = stands;
        this.next = next;
        this.length = length;
    }

    /**
     * Gives a clip its pose. Call it last, when the clip has all its other properties.
     *
     * @param turnsUntil seconds in the clip from which the player cannot turn any more; in the pose he can again
     * @param stands     seconds in the clip at which he stops: the limb out, the body behind it, the feet down
     * @param next       seconds in the clip, as drawn, from which something else may follow. When the pose
     *                   begins earlier, the clip itself has to be built with {@link StruckPoseRules#freeAt} there
     */
    public static <A extends ActionAnimation> A hold(A clip, float turnsUntil, float stands, float next, Length length) {
        if (clip.getProperty(StaticAnimationProperty.ELAPSED_TIME_MODIFIER).isPresent()) {
            throw new IllegalStateException("This clip has a clock of its own already: " + clip);
        }
        StruckPose pose = new StruckPose(clip, stands, next, length);
        float busyUntil = StruckPoseRules.busyUntil(stands, StruckPoseRules.freeAt(stands, next));
        // Epic Fight calls the player busy until the clip ends, and lets him move with the clip only as long as
        // that. So he is free in the pose, and "busy" again on the way back, or his feet would skate.
        clip.removeState(EntityState.INACTION);
        clip.newTimePair(0.0F, busyUntil);
        clip.addState(EntityState.INACTION, true);
        clip.newTimePair(StruckPoseRules.busyAgainFrom(stands), Float.MAX_VALUE);
        clip.addState(EntityState.INACTION, true);
        // Without this the body, and with a locked target the camera, would stare at where the enemy was.
        clip.removeState(EntityState.TURNING_LOCKED);
        clip.newTimePair(turnsUntil, busyUntil);
        clip.addState(EntityState.TURNING_LOCKED, true);
        clip.addProperty(StaticAnimationProperty.ELAPSED_TIME_MODIFIER, pose::tickClock);
        PoseModifier drawn = clip.getProperty(StaticAnimationProperty.POSE_MODIFIER).orElse(null);
        clip.addProperty(StaticAnimationProperty.POSE_MODIFIER, (playing, body, patch, time, partialTicks) -> {
            if (drawn != null) {
                drawn.modify(playing, body, patch, time, partialTicks);
            }
            pose.settle(playing, body, patch, time);
        });
        clip.addProperty(OF_CLIP, pose);
        return clip;
    }

    /** The pose this clip ends in, if it has one. */
    public static Optional<StruckPose> of(StaticAnimation clip) {
        return clip.getProperty(OF_CLIP);
    }

    /** Seconds in the clip at which he stops. */
    public float standsAt() {
        return this.stands;
    }

    private StruckPoseRules rules(LivingEntityPatch<?> patch, float speed) {
        float next = this.length.next(patch, this.next);
        return new StruckPoseRules(this.stands, StruckPoseRules.freeAt(this.stands, next), this.clip.getTotalTime(),
            this.length.seconds(patch, this.stands, next, speed), speed);
    }

    /** Both sides, every tick of the clip: Epic Fight has moved the clock, here it may stand. */
    private Pair<Float, Float> tickClock(DynamicAnimation playing, LivingEntityPatch<?> patch, float speed, float before, float after) {
        // The blend into the blow has a clock of its own.
        if (playing.isLinkAnimation()) {
            return Pair.of(before, after);
        }
        StruckPoseRules rules = rules(patch, speed);
        boolean inTheAir = !patch.getOriginal().onGround() && !patch.getOriginal().isPassenger();
        if (rules.isStandingFree(before) && hasSomethingElseToDo(patch, inTheAir, rules.hasSettled(before))) {
            return Pair.of(before, this.clip.getTotalTime() + TICK);
        }
        return Pair.of(before, rules.tick(before, after, inTheAir));
    }

    private static boolean hasSomethingElseToDo(LivingEntityPatch<?> patch, boolean inTheAir, boolean settled) {
        // A skill that is held is a block, or a weapon's charged attack.
        if (patch.getOriginal().isUsingItem() || patch instanceof PlayerPatch<?> player && player.isHoldingAny()) {
            return true;
        }
        // Nobody lands here: the pose would wait for the floor for ever.
        if (inTheAir && (patch.getOriginal().isInWater() || patch.getOriginal().isInLava() || patch.getOriginal().onClimbable()
                || patch instanceof PlayerPatch<?> player && player.getOriginal().getAbilities().flying)) {
            return true;
        }
        if (!patch.isLogicalClient()) {
            return false;
        }
        // A jump. Epic Fight's own jump clip has replaced this one, but not after a kick that is about to land.
        if (inTheAir && patch.getOriginal().getY() > patch.getYOld()) {
            return true;
        }
        // Epic Fight has mostly changed the clip itself by now. Not under the game rule that lets a player walk
        // while he hits: there the blow is drawn above the walk.
        LivingMotion legs = patch.currentLivingMotion;
        if (legs != LivingMotions.IDLE && legs != LivingMotions.INACTION) {
            return true;
        }
        // "Composite": what Epic Fight draws the arms doing while the legs do something else. Another player's
        // block is known to this client only from it.
        if (patch.currentCompositeMotion != legs && patch.currentCompositeMotion != LivingMotions.NONE) {
            return true;
        }
        // By the way he made, not by his speed: a client does not know the speed of other players.
        double x = patch.getOriginal().getX() - patch.getXOld();
        double z = patch.getOriginal().getZ() - patch.getZOld();
        return settled && !inTheAir && x * x + z * z > PUSHED * PUSHED;
    }

    /** Nobody stands on one leg, and nobody turns to stone: the raised foot comes down, the chest follows through and breathes. */
    private void settle(DynamicAnimation playing, Pose body, LivingEntityPatch<?> patch, float time) {
        if (playing.isLinkAnimation() || time <= this.stands) {
            return;
        }
        StruckPoseRules rules = rules(patch, this.clip.getPlaySpeed(patch, playing));
        if (this.length.onHisFeet()) {
            FeetOnTheFloor.plant(body, patch.getArmature(), rules.footing(time));
        }
        // The way Epic Fight itself bends the chest when the player looks up or down, and on top of that.
        body.orElseEmpty("Chest").frontResult(JointTransform.rotation(QuaternionUtils.XP.rotationDegrees(-rules.lean(time))),
            OpenMatrix4f::mulAsOriginInverse);
    }

    /** Client, the player himself. Do his legs wait although a movement key is held? */
    public static boolean holdsTheLegs(LivingEntityPatch<?> patch) {
        float legs = SorceryConfig.STYLE_POSE_HOLDS_THE_LEGS_SECONDS.get().floatValue();
        return ask(patch, (rules, clipTime) -> rules.holdsTheLegs(clipTime, legs));
    }

    /** Both sides. Does he stand in the pose of his last blow, free to do something else? */
    public static boolean isStandingFree(LivingEntityPatch<?> patch) {
        return ask(patch, StruckPoseRules::isStandingFree);
    }

    /**
     * Both sides. True while the arm of this player's last blow would still be on its way back if the pose were
     * not held. For {@code special/SpecialMoves}: before Rhythm a special has to wait for it.
     */
    public static boolean isArmStillComingBack(LivingEntityPatch<?> patch) {
        return ask(patch, StruckPoseRules::isArmStillComingBack);
    }

    private static boolean ask(LivingEntityPatch<?> patch, BiPredicate<StruckPoseRules, Float> question) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        if (playing.isEnd() || !(playing.getAnimation().get() instanceof StaticAnimation clip)) {
            return false;
        }
        return of(clip).map(pose -> question.test(pose.rules(patch, clip.getPlaySpeed(patch, clip)), playing.getElapsedTime())).orElse(false);
    }
}
