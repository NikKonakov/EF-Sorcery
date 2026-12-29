package com.sorcery.epicfightsorcery.combat.fist;

import com.mojang.datafixers.util.Pair;
import com.sorcery.epicfightsorcery.combat.flash.FlashHold;
import com.sorcery.epicfightsorcery.combat.rules.Airborne;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.registry.SorceryFightingStyles;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.property.AnimationProperty.PoseModifier;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.types.AirSlashAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.GuardAnimation;
import yesman.epicfight.api.animation.types.MainFrameAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * The pause after a blow: the fighter stands in the struck pose for half a second, and only then the arm comes
 * back as drawn. The author's rule for every attack of the mod. {@link #hold} puts it on a
 * clip; a new drawing needs no new key frames for it, only the moment at which he stops.
 * {@link BlowPauseRules} is the clock, {@link PauseMotion} how he moves in it.
 * <p>
 * <b>It is a buffer for a decision, not a lock and not an endlag.</b> Only the last hit of a series has one before it
 * ({@link SeriesEnd}). The player goes on with the series, or
 * ends it with a special, or dodges, or blocks. Whatever the clip allows after its "next" it allows in the
 * pause, at the same moment as without one, and nothing in the game takes him for busy. What ends the pause:
 * <ul>
 *   <li>Epic Fight itself plays another clip: the next hit, a special, a dodge, a jump, a fall, crouching,
 *       a stun. A held movement key does not end it ({@link #holdsTheLegs}, {@code client/LegsInThePause}):
 *       in a fight he would never be seen standing.</li>
 *   <li>{@link #hasSomethingElseToDo} for the things that would leave him frozen: something in the hands (a
 *       block, food), which is drawn below the blow's clip, and a push without a stun.</li>
 * </ul>
 */
public final class BlowPause {

    /** The pause of a clip, on the clip itself. */
    private static final StaticAnimationProperty<BlowPause> OF_CLIP = new StaticAnimationProperty<>();

    /**
     * Blocks a tick, half of a walk. Whoever is moved faster than that does not stand. A mob that only
     * leans on him moves him by about 0.05: a crowd must not end the pause.
     */
    private static final double PUSHED = 0.12;

    private static final float TICK = 0.05F;

    private final StaticAnimation clip;
    private final float stands;
    private final boolean onHisFeet;
    /** A parry: the guard behind it is still up, and that is no reason to end the pose. */
    private final boolean overTheGuard;
    /** The last blow before the pose was a kick: he had to throw himself into it. */
    private final boolean withALeg;
    private final Function<LivingEntityPatch<?>, BlowPauseRules> rules;

    private BlowPause(StaticAnimation clip, float stands, boolean onHisFeet, Function<LivingEntityPatch<?>, BlowPauseRules> rules) {
        this.clip = clip;
        this.stands = stands;
        this.onHisFeet = onHisFeet;
        this.overTheGuard = clip instanceof GuardAnimation;
        this.withALeg = clip instanceof AttackAnimation blow && strikesWithALeg(blow);
        this.rules = rules;
    }

    private static boolean strikesWithALeg(AttackAnimation blow) {
        for (AttackAnimation.JointColliderPair limb : blow.phases[blow.phases.length - 1].getColliders()) {
            if (limb.getFirst().getName().startsWith("Leg")) {
                return true;
            }
        }
        return false;
    }

    /**
     * Gives a clip its pause. Call it when the clip has its states and its pose modifier.
     *
     * @param turnsUntil seconds in the clip from which the player cannot turn any more; in the pause he can again
     * @param stands     seconds in the clip at which he stops: the limb out, the body behind it, the feet down
     * @param next       seconds in the clip, as drawn, from which something else may follow. When he stops
     *                   earlier, the clip itself has to be built with {@link BlowPauseRules#freeAt} there
     * @param chosen     real seconds he stands, 2 at most. Asked every tick, so a changed setting counts at once.
     *                   He always stands until "next", also with 0
     */
    public static <A extends MainFrameAnimation> A hold(A clip, float turnsUntil, float stands, float next, DoubleSupplier chosen) {
        return hold(clip, turnsUntil, stands, next, chosen, () -> 0.0, true);
    }

    /**
     * The same for a blow with a weapon. Feet and hands stay where they are drawn: the balance of a bare-hand style ({@link BodySettles})
     * would take the left hand off the haft.
     */
    public static <A extends MainFrameAnimation> A holdWithWeapon(A clip, float turnsUntil, float stands, float next, DoubleSupplier chosen) {
        return hold(clip, turnsUntil, stands, next, chosen, () -> 0.0, false);
    }

    /**
     * The same for a clip that keeps him busy in the first part of the pose. It has to answer for its states itself ({@link SeriesEnd}).
     *
     * @param endlag real seconds of the pose in which he can do nothing, 0 for none. He stands at least that long, and the pause is
     *               not added to it
     * @param settles he finds his balance in the pose as the style's bare hands do; false = only his chest gives a little
     */
    static <A extends MainFrameAnimation> A hold(A clip, float turnsUntil, float stands, float next, DoubleSupplier chosen, DoubleSupplier endlag, boolean settles) {
        float free = BlowPauseRules.freeAt(stands, next);
        return hold(clip, turnsUntil, stands, free, settles, patch -> {
            float costs = (float) endlag.getAsDouble();
            return new BlowPauseRules(stands, free, clip.getTotalTime(),
                BlowPauseRules.secondsOf(Math.max((float) chosen.getAsDouble(), costs), stands, next), costs);
        });
    }

    /**
     * The same for a clip whose pose differs from one time to the next ({@link PhasedClip}).
     *
     * @param free      the earliest moment on the clip's clock from which something else may follow
     * @param onHisFeet false for a pose in which he sits or lies: then his feet stay where they are drawn
     * @param rules     the clock for this fighter now
     */
    static <A extends MainFrameAnimation> A hold(A clip, float turnsUntil, float stands, float free, boolean onHisFeet,
                                              Function<LivingEntityPatch<?>, BlowPauseRules> rules) {
        if (clip.getProperty(StaticAnimationProperty.ELAPSED_TIME_MODIFIER).isPresent()) {
            throw new IllegalStateException("This clip has a clock of its own already: " + clip);
        }
        BlowPause pause = new BlowPause(clip, stands, onHisFeet, rules);
        float busyUntil = BlowPauseRules.busyUntil(stands, free);
        // Epic Fight calls the player busy until the clip ends, and lets him move with the clip only as long as
        // that. So he is free in the pause, and "busy" again on the way back, or his feet would skate.
        clip.removeState(EntityState.INACTION);
        clip.newTimePair(0.0F, busyUntil);
        clip.addState(EntityState.INACTION, true);
        clip.newTimePair(BlowPauseRules.busyAgainFrom(stands), Float.MAX_VALUE);
        clip.addState(EntityState.INACTION, true);
        // Without this the body, and with a locked target the camera, would stare at where the enemy was.
        clip.removeState(EntityState.TURNING_LOCKED);
        clip.newTimePair(turnsUntil, busyUntil);
        clip.addState(EntityState.TURNING_LOCKED, true);
        clip.addProperty(StaticAnimationProperty.ELAPSED_TIME_MODIFIER, pause::tickClock);
        PoseModifier drawn = clip.getProperty(StaticAnimationProperty.POSE_MODIFIER).orElse(null);
        clip.addProperty(StaticAnimationProperty.POSE_MODIFIER, (playing, body, patch, time, partialTicks) -> {
            if (drawn != null) {
                drawn.modify(playing, body, patch, time, partialTicks);
            }
            pause.settle(playing, body, patch, time);
        });
        clip.addProperty(OF_CLIP, pause);
        return clip;
    }

    /** The pause of this clip, if it has one. */
    public static Optional<BlowPause> of(StaticAnimation clip) {
        return clip.getProperty(OF_CLIP);
    }

    /** Seconds in the clip at which he stops. */
    public float standsAt() {
        return this.stands;
    }

    private BlowPauseRules rules(LivingEntityPatch<?> patch) {
        return this.rules.apply(patch);
    }

    /** Both sides, every tick of the clip: Epic Fight has moved the clock, here it may stand. */
    private Pair<Float, Float> tickClock(DynamicAnimation playing, LivingEntityPatch<?> patch, float speed, float before, float after) {
        // The blend into the blow has a clock of its own.
        if (playing.isLinkAnimation()) {
            return Pair.of(before, after);
        }
        if (FlashHold.standsInABlow(patch.getOriginal())) {
            // The picture of a Black Flash: it lets go of the pose it has held, and the clip goes on from there.
            return Pair.of(before, FlashHold.clipOf(patch.getOriginal(), before, after));
        }
        BlowPauseRules rules = rules(patch);
        boolean inTheAir = !patch.getOriginal().onGround() && !patch.getOriginal().isPassenger();
        // After a hit out of a sprint the next one has to wait, but a block may go up while he stands, and it has to
        // be seen. So a client drops the picture; the server's clip goes on and still refuses the next hit.
        boolean raisesHands = patch.isLogicalClient() && rules.isStanding(before) && patch.getEntityState().canUseSkill()
            && handsEndThePose(patch);
        if (raisesHands || rules.isStandingFree(before) && hasSomethingElseToDo(patch, inTheAir, rules.hasSettled(before))) {
            return Pair.of(before, this.clip.getTotalTime() + TICK);
        }
        // Only the attack in the air waits for the landing. Whoever walks off an edge or jumps after a hit on the
        // ground does not: the server does not see Epic Fight's jump clip, and the pause would last as long as the fall.
        return Pair.of(before, rules.tick(before, after, inTheAir && this.clip instanceof AirSlashAnimation));
    }

    /** Both sides. Does he block, eat, or hold the key of a skill? */
    public static boolean hasBusyHands(LivingEntityPatch<?> patch) {
        // A skill that is held is a block, or a weapon's charged attack. Of another player's skills a client knows
        // only that the guard is active.
        return patch.getOriginal().isUsingItem()
            || patch instanceof PlayerPatch<?> player && (player.isHoldingAny() || player.getSkill(SkillSlots.GUARD).isActivated());
    }

    private boolean handsEndThePose(LivingEntityPatch<?> patch) {
        return this.overTheGuard ? patch.getOriginal().isUsingItem() : hasBusyHands(patch);
    }

    private boolean hasSomethingElseToDo(LivingEntityPatch<?> patch, boolean inTheAir, boolean settled) {
        if (handsEndThePose(patch)) {
            return true;
        }
        // Nobody lands here: the pause would wait for the floor for ever.
        if (inTheAir && (patch.getOriginal().isInWater() || patch.getOriginal().isInLava() || patch.getOriginal().onClimbable()
                || patch instanceof PlayerPatch<?> player && player.getOriginal().getAbilities().flying)) {
            return true;
        }
        if (!patch.isLogicalClient()) {
            return false;
        }
        // A jump. Epic Fight's own jump clip has replaced this one, but not after a kick that is about to land. A blow that throws
        // him up is none.
        if (inTheAir && patch.getOriginal().getY() > patch.getYOld() && !(patch.getOriginal() instanceof Player thrown && thrown.isLocalPlayer() && Airborne.isThrown(thrown))) {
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
        if (patch.currentCompositeMotion != legs && patch.currentCompositeMotion != LivingMotions.NONE
                && !(this.overTheGuard && patch.currentCompositeMotion == LivingMotions.BLOCK)) {
            return true;
        }
        // Only the player himself: how others move arrives late, and the last step of their own blow would count.
        if (!(patch.getOriginal() instanceof Player player) || !player.isLocalPlayer()) {
            return false;
        }
        double x = patch.getOriginal().getX() - patch.getXOld();
        double z = patch.getOriginal().getZ() - patch.getZOld();
        return settled && !inTheAir && x * x + z * z > PUSHED * PUSHED;
    }

    /**
     * Nobody stands in the middle of a step, and nobody turns to stone: the raised foot comes down, the weight runs on into the
     * blow and he gathers himself, as {@link PauseMotion} has it for the style whose name the clip carries.
     */
    private void settle(DynamicAnimation playing, Pose body, LivingEntityPatch<?> patch, float time) {
        if (playing.isLinkAnimation() || time <= this.stands) {
            return;
        }
        BlowPauseRules rules = rules(patch);
        float stood = rules.stoodFor(time);
        if (!(stood > 0.0F)) {
            return;
        }
        FightingStyle style = PauseMotion.styleOf(this.clip.getRegistryName().getPath());
        PauseMotion motion = hasLanded() ? PauseMotion.LANDS : PauseMotion.of(style);
        Armature armature = patch.getArmature();
        if (this.onHisFeet) {
            FeetOnTheFloor.plant(body, armature, rules.footing(time));
            Pose stance = SorceryFightingStyles.living(style).idle().get().getRawPose(0.0F);
            if (BodySettles.isWhole(body) && BodySettles.isWhole(stance)) {
                BodySettles.Blow blow = BodySettles.blow(this.clip.getRawPose(this.stands), armature);
                BodySettles.settle(body, stance, armature, asItWas(blow), style, stood, rules.letsGo(time));
                return;
            }
        }
        // Sitting, lying, or on a server that knows only the arm that strikes: the chest alone.
        BodySettles.leanOn(body, motion.lean(stood) * rules.letsGo(time));
    }

    /** Is the pose not the blow but the landing after it? */
    private boolean hasLanded() {
        return this.clip instanceof PhasedClip phased && phased.endsInALanding();
    }

    private BodySettles.Blow asItWas(BodySettles.Blow blow) {
        if (hasLanded()) {
            return blow.landed();
        }
        return this.overTheGuard ? blow.overTheGuard() : this.withALeg ? blow.withALeg() : blow;
    }

    /** Client, the player himself. Do his legs wait although a movement key is held? */
    public static boolean holdsTheLegs(LivingEntityPatch<?> patch) {
        return ask(patch, BlowPauseRules::holdsTheLegs);
    }

    /** Both sides. Does he stand in the pause after his last blow, free to do something else? */
    public static boolean isStandingFree(LivingEntityPatch<?> patch) {
        return ask(patch, BlowPauseRules::isStandingFree);
    }

    /** Both sides. Can he do nothing yet but the special that follows, because his last blow ended a series? True from the beginning of that blow. */
    public static boolean isInEndlag(LivingEntityPatch<?> patch) {
        return ask(patch, BlowPauseRules::isInEndlag);
    }

    /** Both sides. Is he in the pause after his last blow, or is only the arm of it still coming back? For the specials. */
    public static boolean hasBegun(LivingEntityPatch<?> patch) {
        return ask(patch, BlowPauseRules::hasBegun);
    }

    /** Both sides. Is the pause of the blow he is in over? False before it, in it, and for a clip without one. */
    public static boolean isOver(LivingEntityPatch<?> patch) {
        return ask(patch, BlowPauseRules::isOver);
    }

    private static boolean ask(LivingEntityPatch<?> patch, BiPredicate<BlowPauseRules, Float> question) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        if (playing.isEnd() || !(playing.getAnimation().get() instanceof StaticAnimation clip)) {
            return false;
        }
        return of(clip).map(pause -> question.test(pause.rules(patch), playing.getElapsedTime())).orElse(false);
    }
}
