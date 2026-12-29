package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.combat.fist.RunUp;
import com.sorcery.epicfightsorcery.combat.fist.StruckPicture;
import com.sorcery.epicfightsorcery.combat.special.MissAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.combat.special.SpecialTiming;
import com.sorcery.epicfightsorcery.combat.special.TurnRound;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.List;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.property.MoveCoordFunctions;
import yesman.epicfight.api.animation.types.AttackAnimation.JointColliderPair;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.api.collider.MultiOBBCollider;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.gameasset.ColliderPreset;
import yesman.epicfight.model.armature.HumanoidArmature;

/**
 * What the clips of the special moves of several styles are made of: hands and feet, the way of a leap, how a clip begins.
 */
final class SpecialParts {
    private SpecialParts() {}

    /** Blocks the kicks out of the air and the uppercut go further than drawn at most to get to the enemy. */
    static final float LEAPS_FURTHER = 1.0F;
    /** Ticks after which the stone under a blow is heard: in the same tick the blow covers it. The foot of the headbutt stamps a moment before. */
    static final int STONE_FOLLOWS = 2;
    static final int STONE_FOLLOWS_THE_HEAD = 3;

    /** Seconds the body takes to blend into a special, as into a combo hit and into a sprint attack. */
    static final float BLEND = 0.08F;
    static final float RUNNING_BLEND = 0.06F;

    /** The leaps begin in many poses, so the body gets a little longer. */
    static final float LEAP_BLEND = 0.10F;

    /** The same foot as in {@code SorceryStyleHits}: a leg's joint is the knee, the foot is 0.39 blocks further down. */
    private static final Collider FOOT = new MultiOBBCollider(3, 0.4D, 0.4D, 0.4D, 0.0D, 0.3D, 0.0D);

    /** An ending in which he loses his balance and catches himself. */
    static MissAnimation staggers(AnimationAccessor<MissAnimation> clip, SpecialTiming timing) {
        MissAnimation ending = new MissAnimation(clip, timing.movingOn());
        ending.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return ending;
    }

    /**
     * The ending of a special out of a run that met nobody ({@code combat/special/RunEndings}).
     *
     * @param caught seconds in the clip at which he has caught himself
     * @param last   he is free no later than this in it; it is the end but for a moment
     */
    static MissAnimation catchesHimself(AnimationAccessor<MissAnimation> clip, SpecialPhases phases, float caught, float last) {
        return staggers(clip, SpecialTiming.missed(phases, caught, last).longAsDrawn());
    }

    /**
     * The way of a clip drawn as one charge, with the settings of its special. It is played from its first picture on however near the enemy is
     * (the author: "the frames of the run-up must not be skipped"): with less room he only goes less far in the same time.
     *
     * @param takesOff he leaves the floor; the same as {@code arrives} for a move that stays on it
     */
    static RunUp charge(SpecialPhases phases, float standOff, float takesOff, float arrives) {
        return new RunUp(SorceryConfig.SPECIAL::runUpSpeed, () -> SorceryConfig.SPECIAL.attackBlocks(phases), phases.defaultAttackBlocks(),
            standOff, takesOff, arrives, List.of());
    }

    /** What all leaps have in common: the clip lifts him, and he goes this way. */
    static SpecialAnimation offTheFloor(SpecialAnimation leap, MoveCoordFunctions.MoveCoordSetter way, double depthOfAnEdge) {
        leap.addProperty(ActionAnimationProperty.MOVE_VERTICAL, true);
        leap.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way);
        leap.addProperty(ActionAnimationProperty.COORD_SET_TICK, way);
        // Nobody leaps after an enemy over the edge he was kicked off.
        leap.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, depthOfAnEdge));
        // A leap out of a fall: Epic Fight stops the pull of the ground while a clip rises, but not the
        // speed he already falls with. Again in the first pictures, because gravity works during the blend.
        AnimationEvent.E0 stopFalling = (patch, self, params) -> {
            LivingEntity player = patch.getOriginal();
            Vec3 motion = player.getDeltaMovement();
            if (motion.y < 0.0) {
                player.setDeltaMovement(motion.x, 0.0, motion.z);
            }
        };
        leap.addEvents(StaticAnimationProperty.ON_BEGIN_EVENTS, AnimationEvent.SimpleEvent.create(stopFalling, AnimationEvent.Side.LOCAL_CLIENT));
        leap.addEvents(AnimationEvent.InPeriodEvent.create(0.0F, 0.15F, stopFalling, AnimationEvent.Side.LOCAL_CLIENT));
        return leap;
    }

    /** The ending of a miss goes on with the turn of the clip before, and not over an edge. */
    static MissAnimation endsTurned(MissAnimation miss, TurnRound.Turn turn) {
        miss.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        TurnRound.addTo(miss, turn);
        return miss;
    }

    /** He goes this way, and not over an edge. */
    static SpecialAnimation stopsAtEdges(SpecialAnimation clip, MoveCoordFunctions.MoveCoordSetter way) {
        clip.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, way)
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return clip;
    }

    static HumanoidArmature body() {
        return Armatures.BIPED.get();
    }

    static JointColliderPair fist(Joint joint) {
        return JointColliderPair.of(joint, ColliderPreset.FIST);
    }

    static JointColliderPair foot(Joint knee) {
        return JointColliderPair.of(knee, FOOT);
    }

    /**
     * Where the (last) blow of a clip goes when that is not ahead, or the very picture in which it has arrived: the hit-stop holds it.
     */
    static SpecialAnimation struck(StruckPicture picture, SpecialAnimation blow) {
        blow.phases[blow.phases.length - 1].addProperty(StruckPicture.OF_STRIKE, picture);
        return blow;
    }

    /**
     * The (last) strike of a clip.
     *
     * @param timing  where its attack ends and where he stands
     * @param start   where this strike's part of the clip begins; the end of the one before
     * @param commits from here on the player cannot turn any more
     * @param opens   the hit window; it closes when the attack ends
     */
    static Phase strike(SpecialTiming timing, float start, float commits, float opens, JointColliderPair... limbs) {
        return new Phase(start, commits, opens, timing.closes(), timing.opens(), Float.MAX_VALUE, InteractionHand.MAIN_HAND, limbs);
    }
}
