package com.sorcery.epicfightsorcery.fist;

import com.mojang.datafixers.util.Pair;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.player.ModifyComboCounter;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * One of the hits 1 to 3 of a ground combo. After it the fighter stands in the struck pose while the series
 * can go on, then the arm comes back as drawn. So a player sees how long the next click still counts.
 * <p>
 * Epic Fight's own clips simply end in the struck pose. Ours draw the way back, so the pose is held here:
 * a new drawing of a hit needs no new key frames for it, only the moment at which he stops
 * ({@code registry/SorceryStyleHits}). {@link SeriesPoseRules} is the clock.
 * <p>
 * <b>The pose is only seen.</b> The swing is over when it begins: the next hit starts at once out of it, and
 * nothing in the game takes him for busy any more. What ends it:
 * <ul>
 *   <li>Epic Fight itself plays another clip: a step, a jump, a fall, crouching, a dodge, a special, a stun.</li>
 *   <li>{@link #hasSomethingElseToDo} for the two things that would leave him frozen: something in the hands
 *       (a block, food), which is drawn below the hit's clip, and a push without a stun.</li>
 * </ul>
 * One number for all styles, {@code style.seriesPoseSeconds}, says how long. Epic Fight's memory of the series
 * follows it ({@link #keepTheSeries}), so the pose never promises a hit that would start the series anew.
 */
public class SeriesHit extends ComboAttackAnimation {

    /** Blocks a tick, a quarter of a slow walk. Whoever is moved faster than that does not stand. */
    private static final double PUSHED = 0.05;

    private static final float TICK = 0.05F;

    /** Seconds in the clip at which he stops. */
    private final float stands;

    /** @param stands seconds in the clip at which he stops, not before the next hit may start */
    public SeriesHit(float blend, AnimationAccessor<ComboAttackAnimation> accessor, float stands, Phase phase) {
        super(blend, accessor, Armatures.BIPED, phase);
        this.stands = stands;
        // Epic Fight calls the player busy until the clip ends. Here he is free once he stands.
        this.stateSpectrumBlueprint.removeState(EntityState.INACTION)
            .newTimePair(0.0F, stands).addState(EntityState.INACTION, true);
        this.addProperty(StaticAnimationProperty.ELAPSED_TIME_MODIFIER, this::tickClock);
    }

    /** Called once from the mod constructor. */
    public static void init() {
        EpicFightEventHooks.Player.MODIFY_COMBO_COUNTER.registerEvent(SeriesHit::keepTheSeries);
    }

    /** Seconds in the clip at which he stops. */
    public float standsAt() {
        return this.stands;
    }

    private SeriesPoseRules rules(float speed) {
        return new SeriesPoseRules(this.phases[0].recovery, this.stands, this.getTotalTime(),
            SorceryConfig.STYLE_SERIES_POSE_SECONDS.get().floatValue(), speed);
    }

    /** Both sides, every tick of the clip: Epic Fight has moved the clock, here it may stand. */
    private Pair<Float, Float> tickClock(DynamicAnimation playing, LivingEntityPatch<?> patch, float speed, float before, float after) {
        // The blend into the hit has a clock of its own.
        if (playing.isLinkAnimation()) {
            return Pair.of(before, after);
        }
        SeriesPoseRules rules = rules(speed);
        if (rules.isStanding(before) && hasSomethingElseToDo(patch)) {
            return Pair.of(before, this.getTotalTime() + TICK);
        }
        return Pair.of(before, rules.tick(before, after));
    }

    private static boolean hasSomethingElseToDo(LivingEntityPatch<?> patch) {
        // A skill that is held is a block, or a weapon's charged attack.
        if (patch.getOriginal().isUsingItem() || patch instanceof PlayerPatch<?> player && player.isHoldingAny()) {
            return true;
        }
        if (!patch.isLogicalClient()) {
            return false;
        }
        // "Composite": what Epic Fight draws the arms doing while the legs do something else. Another player's
        // block is known to this client only from it.
        boolean handsBusy = patch.currentCompositeMotion != patch.currentLivingMotion && patch.currentCompositeMotion != LivingMotions.NONE;
        return handsBusy || patch.getOriginal().getDeltaMovement().horizontalDistanceSqr() > PUSHED * PUSHED;
    }

    /** Nobody stands on one leg for a second: a foot that was in the air when he stopped comes down. */
    @Override
    public void modifyPose(DynamicAnimation playing, Pose pose, LivingEntityPatch<?> patch, float time, float partialTicks) {
        super.modifyPose(playing, pose, patch, time, partialTicks);
        if (!playing.isLinkAnimation() && time > this.stands) {
            FeetOnTheFloor.plant(pose, patch.getArmature(), rules(this.getPlaySpeed(patch, playing)).footing(time));
        }
    }

    /**
     * Both sides. True while the arm of this player's last hit would still be on its way back if the pose were
     * not held. For {@code special/SpecialMoves}: before Rhythm a special has to wait for it.
     */
    public static boolean isArmStillComingBack(PlayerPatch<?> patch) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return !playing.isEnd() && playing.getAnimation().get() instanceof SeriesHit hit
            && hit.rules(hit.getPlaySpeed(patch, hit)).isArmStillComingBack(playing.getElapsedTime());
    }

    /**
     * Server. Epic Fight is about to forget how far the series is, 17 ticks after the next hit could have
     * started. Not while the pose still says that it goes on.
     */
    private static void keepTheSeries(ModifyComboCounter event) {
        if (event.getCausal() == ModifyComboCounter.Causal.TIME_EXPIRED
                && SpecialMoves.styleInHand(event.getPlayerPatch()).isPresent()
                && event.getPlayerPatch().getTickSinceLastAction()
                    <= SeriesPoseRules.memoryTicks(SorceryConfig.STYLE_SERIES_POSE_SECONDS.get().floatValue())) {
            event.setNextValue(event.getPrevValue());
        }
    }
}
