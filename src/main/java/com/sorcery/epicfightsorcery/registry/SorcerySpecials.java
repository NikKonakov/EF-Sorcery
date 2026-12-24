package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.special.Lifting;
import com.sorcery.epicfightsorcery.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.special.SpecialHit;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialPaths;
import com.sorcery.epicfightsorcery.special.TurnRound;
import java.util.List;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.property.MoveCoordFunctions;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation.JointColliderPair;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.KnockdownAnimation;
import yesman.epicfight.api.animation.types.LongHitAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.api.collider.MultiOBBCollider;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.gameasset.ColliderPreset;
import yesman.epicfight.model.armature.HumanoidArmature;
import yesman.epicfight.registry.entries.EpicFightSounds;

/**
 * The clips of the special moves (build plan, block 3; package {@code special/} runs them): the
 * author's picks of Dec 23 for the four fighting styles. The numbers are seconds on
 * each clip's own timeline and belong to the drawing. Where they come from is in
 * {@code docs/animations.md}.
 * <p>
 * To swap a clip for a new drawing, replace its file and the numbers in its row here; nothing
 * else in the code knows them.
 */
public final class SorcerySpecials {
    private SorcerySpecials() {}

    public static AnimationAccessor<SpecialAnimation> RETURN_BLOW;
    public static AnimationAccessor<SpecialAnimation> GUARD_CRASH;
    /** The end of Guard Crash when the ram met nobody: he stumbles on and stands open for half a second. */
    public static AnimationAccessor<ActionAnimation> GUARD_CRASH_MISS;
    public static AnimationAccessor<SpecialAnimation> FINAL_BLOW;
    public static AnimationAccessor<SpecialAnimation> SLIDE;
    /** The end of the slide when the sole has touched somebody. */
    public static AnimationAccessor<SpecialAnimation> SLIDE_KICK;
    /** The hands go out. Then one of the next two. */
    public static AnimationAccessor<ActionAnimation> GRAB;
    public static AnimationAccessor<SpecialAnimation> LIFT_SLAM;
    public static AnimationAccessor<SpecialAnimation> SMASH;
    /** The lifted enemy's own clip. It begins in the same tick as {@link #LIFT_SLAM} and leaves him on his back. */
    public static AnimationAccessor<KnockdownAnimation> LIFT_SLAM_TARGET;
    public static AnimationAccessor<SpecialAnimation> DROPKICK;
    public static AnimationAccessor<SpecialAnimation> ELBOW_DROP;
    /** Mahito's chase: the slow leap from standing, and the three that follow a hit that landed. */
    public static AnimationAccessor<SpecialAnimation> CHASE_START;
    public static AnimationAccessor<SpecialAnimation> CHASE_FORWARD;
    public static AnimationAccessor<SpecialAnimation> CHASE_UP;
    public static AnimationAccessor<SpecialAnimation> CHASE_DOWN;
    /** The three a movement key chooses after a combo hit. Round the enemy there is a clip for each side. */
    public static AnimationAccessor<SpecialAnimation> CHASE_ROUND_RIGHT;
    public static AnimationAccessor<SpecialAnimation> CHASE_ROUND_LEFT;
    public static AnimationAccessor<SpecialAnimation> CHASE_OFF;
    public static AnimationAccessor<SpecialAnimation> CHASE_LOW;
    /** The end of the first two when the kick met nobody: he flies past and stands open for almost a second. */
    public static AnimationAccessor<ActionAnimation> CHASE_MISS;
    /** Epic Fight's knockdown, but a push still moves whoever falls: see {@link #thrown}. */
    public static AnimationAccessor<KnockdownAnimation> THROWN;
    /** Epic Fight's long stagger, but only a push moves whoever staggers: see {@link #staggered}. */
    public static AnimationAccessor<LongHitAnimation> STAGGERED;
    /** The last part of Epic Fight's knockdown: a slammed enemy gets up again. */
    public static AnimationAccessor<KnockdownAnimation> STANDS_UP;

    /** In {@link #GRAB}: the hands close. From here the clip crawls until the next one arrives. */
    public static final float GRIP = 0.28F;
    /** In {@link #GUARD_CRASH}: with nobody hit by now, {@link #GUARD_CRASH_MISS} goes on from this picture. */
    public static final float CRASH_MISSED = 0.533F;
    /** In {@link #GUARD_CRASH}: the forearms open and whoever they carried flies ahead. */
    public static final float CRASH_THROWS = 0.620F;
    /** In {@link #CHASE_FORWARD} and {@link #CHASE_START}: the kick is over; with nobody hit, {@link #CHASE_MISS} goes on from here. */
    private static final float FORWARD_KICKED = 0.467F;
    private static final float START_KICKED = 0.827F;
    /** In {@link #CHASE_ROUND_RIGHT} and {@link #CHASE_ROUND_LEFT}: the heel is at the enemy's back. */
    public static final float ROUND_HEEL_ARRIVES = 0.52F;
    /** In {@link #ELBOW_DROP}: what is left out when the key is pressed in the air, the crouch before a jump. */
    public static final float ELBOW_SKIPS = 0.12F;

    /** Seconds the body takes to blend into a special, as into a combo hit and into a sprint attack. */
    private static final float BLEND = 0.08F;
    private static final float RUNNING_BLEND = 0.06F;

    /** The leaps begin in many poses, so the body gets a little longer. */
    private static final float LEAP_BLEND = 0.10F;

    /** When the elbow drop leaves the floor, blocks per tick upward, and from how low it still pushes off. */
    private static final float ELBOW_PUSH_AT = 0.20F;
    private static final double ELBOW_PUSH = 0.34;
    private static final double ELBOW_PUSH_BELOW = 2.0;
    /** When a slammed enemy is handed over to {@link #STANDS_UP}, and how far into that clip he lies already. */
    private static final float TARGET_LIES_UNTIL = 1.30F;
    private static final float STANDS_UP_FROM = 1.55F;

    // The clips that are Epic Fight's own files, played a second time with other rules. Not
    // written inside nextAccessor(...): tools/ci/check_repo.py takes a name there for a file of ours.
    private static final String THROWN_ID = "biped/skill/thrown_down";
    private static final String STAGGERED_ID = "biped/skill/staggered";
    private static final String STANDS_UP_ID = "biped/skill/slammed_stands_up";

    /** The same foot as in {@code SorceryStyleHits}: a leg's joint is the knee, the foot is 0.39 blocks further down. */
    private static final Collider FOOT = new MultiOBBCollider(3, 0.4D, 0.4D, 0.4D, 0.0D, 0.3D, 0.0D);

    /**
     * The whole leg of the low sweep, from the knee joint on. It reaches 1.2 blocks from the player, half a
     * block further than the drawn shoe: a hit pushes the enemies apart, and the sweep is for all of them.
     */
    private static final Collider SWEEPING_LEG = new MultiOBBCollider(5, 0.35D, 0.6D, 0.35D, 0.0D, 0.35D, 0.0D);

    /** The clip a move begins with. Round an enemy it is the one for the right side. */
    public static AnimationAccessor<? extends StaticAnimation> of(SpecialMove move) {
        return switch (move) {
            case RETURN_BLOW -> RETURN_BLOW;
            case GUARD_CRASH -> GUARD_CRASH;
            case FINAL_BLOW -> FINAL_BLOW;
            case SLIDE -> SLIDE;
            case LIFT_SLAM -> GRAB;
            case DROPKICK -> DROPKICK;
            case ELBOW_DROP -> ELBOW_DROP;
            case CHASE_START -> CHASE_START;
            case CHASE_FORWARD -> CHASE_FORWARD;
            case CHASE_UP -> CHASE_UP;
            case CHASE_DOWN -> CHASE_DOWN;
            case CHASE_ROUND -> CHASE_ROUND_RIGHT;
            case CHASE_OFF -> CHASE_OFF;
            case CHASE_LOW -> CHASE_LOW;
        };
    }

    /**
     * Has the kick of the leap forward gone through empty air by now, so that {@link #CHASE_MISS} takes
     * over? The other leaps have no clip for a miss.
     *
     * @param time seconds in the move's clip
     */
    public static boolean fliesPast(SpecialMove move, float time) {
        return move == SpecialMove.CHASE_FORWARD && time >= FORWARD_KICKED - 0.001F
            || move == SpecialMove.CHASE_START && time >= START_KICKED - 0.001F;
    }

    /** Called once, after every other clip of the mod, so that none of their ids moves. */
    static void build(AnimationBuilder builder) {
        // --- Plain style ---
        // Forearms up from 0.15 to 0.50 (SpecialMove), then two punches in one breath.
        RETURN_BLOW = builder.nextAccessor("biped/skill/divergent_fist_b_return_blow", clip ->
            new SpecialAnimation(BLEND, clip, List.of(SpecialHit.RETURN_FIRST, SpecialHit.RETURN_SECOND), null,
                phase(0.0F, 0.60F, 0.785F, 0.900F, 0.950F, 0.950F, fist(body().toolR)),
                phase(0.950F, 0.950F, 1.000F, 1.100F, 1.470F, Float.MAX_VALUE, fist(body().toolR))));
        // Runs behind both forearms (shut from 0.08 to the end) and meets everybody in the way once. The
        // drawing meets a far enemy at 0.455; the window opens as soon as the arms are shut, or he would
        // run through one who stands near. His way is never shortened: whoever is hit goes along.
        GUARD_CRASH = builder.nextAccessor("biped/skill/divergent_fist_b_guard_ram", clip ->
            new SpecialAnimation(RUNNING_BLEND, clip, List.of(SpecialHit.CRASH_RAM), null,
                phase(0.0F, 0.10F, 0.100F, CRASH_MISSED, 0.800F, Float.MAX_VALUE, fist(body().handR), fist(body().handL))
                    .addProperty(AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.setter(3.0F)))
                .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD)
                .addProperty(ActionAnimationProperty.COORD_SET_TICK, null)
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5)));
        GUARD_CRASH_MISS = builder.nextAccessor("biped/skill/divergent_fist_b_guard_ram_miss", clip ->
            new ActionAnimation(0.0F, 0.60F, clip, Armatures.BIPED)
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5)));

        // --- Step-in (Itadori) ---
        // Turns with the player until the lunge begins: the open front hand aims.
        FINAL_BLOW = builder.nextAccessor("biped/skill/compact_b_final_blow", clip ->
            new SpecialAnimation(BLEND, clip, List.of(SpecialHit.FINAL_BLOW), null,
                phase(0.0F, 0.90F, 1.040F, 1.100F, 1.760F, Float.MAX_VALUE, fist(body().toolR))));
        SLIDE = builder.nextAccessor("biped/skill/compact_b_slide", clip -> slide(clip));
        // Both feet at once, and the whole body flies after them: 2.1 blocks through the place where the
        // enemy stood bent over the feet. The way is never shortened in front of the enemy, who is thrown
        // ahead faster than that. A wall stops him, and so does an edge.
        SLIDE_KICK = builder.nextAccessor("biped/skill/compact_b_slide_kick_follow", clip ->
            new SpecialAnimation(0.0F, clip, List.of(SpecialHit.SLIDE_KICK), Lifting::strikeTouched,
                phase(0.0F, 0.0F, 0.400F, 0.490F, 0.950F, Float.MAX_VALUE, foot(body().legR), foot(body().legL)))
                .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD)
                .addProperty(ActionAnimationProperty.COORD_SET_TICK, null)
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5)));

        // --- Braced (Todo) ---
        GRAB = builder.nextAccessor("biped/skill/planted_b_grab", clip ->
            // The clip counts from the enemy's place and so begins 1.1 blocks behind it; blending the
            // way as well would throw the player back that far.
            new ActionAnimation(BLEND, Float.MAX_VALUE, clip, Armatures.BIPED)
                .addProperty(ActionAnimationProperty.MOVE_ON_LINK, false)
                .addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, SpecialPaths.crawlsFrom(GRIP)));
        LIFT_SLAM = builder.nextAccessor("biped/skill/planted_b_lift_slam", clip ->
            slam(clip, SpecialHit.LIFT_SLAM, Lifting::strikeLifted));
        SMASH = builder.nextAccessor("biped/skill/planted_b_smash", clip ->
            slam(clip, SpecialHit.SMASH, Lifting::strikeFloor));
        LIFT_SLAM_TARGET = builder.nextAccessor("biped/skill/planted_b_lift_slam_target", clip ->
            new KnockdownAnimation(0.0F, clip, Armatures.BIPED)
                .addEvents(AnimationEvent.InTimeEvent.create(TARGET_LIES_UNTIL,
                    (AnimationEvent.E0) (patch, self, params) -> patch.playAnimationSynchronized(STANDS_UP, -STANDS_UP_FROM), AnimationEvent.Side.SERVER)));
        // The version in which the body follows the kick. The one before it, planted_b_dropkick, has the same
        // times and is kept until the author has picked: to go back, take "_follow" off this name.
        DROPKICK = builder.nextAccessor("biped/skill/planted_b_dropkick_follow", clip -> dropkick(clip));
        ELBOW_DROP = builder.nextAccessor("biped/skill/planted_b_elbow_drop", clip -> elbowDrop(clip));

        // --- Folding (Mahito) ---
        // In these four the leg that hits stands beside or above the body, so that the player sees it from behind.
        // One kick in two clips: after a hit that landed, and with a wind-up of a third of a second for a
        // press from standing. The numbers behind the hit limbs: where the next leap may begin (he has
        // landed), and how far from the enemy's middle he is when the heel arrives.
        CHASE_START = builder.nextAccessor("biped/skill/chase_b_forward_start", clip ->
            leap(clip, SpecialHit.CHASE_FORWARD, phase(0.0F, 0.40F, 0.727F, START_KICKED, 1.010F, Float.MAX_VALUE, foot(body().legR)),
                0.900F, SpecialPaths.shortenedUpTo(0.760F, 1.05F)));
        CHASE_FORWARD = builder.nextAccessor("biped/skill/chase_b_forward", clip ->
            leap(clip, SpecialHit.CHASE_FORWARD, phase(0.0F, 0.10F, 0.367F, FORWARD_KICKED, 0.650F, Float.MAX_VALUE, foot(body().legR)),
                0.550F, SpecialPaths.fittedTo(0.400F, 1.05F, SorceryConfig::chaseCatchUp)));
        // These two are drawn for an enemy who stands right there. After another leap he has been pushed
        // away, so they travel up to him. The one forward does it too: it follows the leap off the enemy.
        CHASE_UP = builder.nextAccessor("biped/skill/chase_b_up", clip ->
            leap(clip, SpecialHit.CHASE_UP, phase(0.0F, 0.10F, 0.240F, 0.340F, 0.700F, Float.MAX_VALUE, foot(body().legR)),
                0.600F, SpecialPaths.fittedTo(0.280F, 0.80F, SorceryConfig::chaseCatchUp)));
        CHASE_DOWN = builder.nextAccessor("biped/skill/chase_b_down", clip ->
            leap(clip, SpecialHit.CHASE_DOWN, phase(0.0F, 0.10F, 0.333F, 0.450F, 0.700F, Float.MAX_VALUE, foot(body().legR)),
                0.580F, SpecialPaths.fittedTo(0.383F, 0.95F, SorceryConfig::chaseCatchUp)));
        // The three with a movement key begin in the first picture of the leap forward.
        CHASE_ROUND_RIGHT = builder.nextAccessor("biped/skill/chase_b_round_right", clip -> round(clip, body().legR));
        CHASE_ROUND_LEFT = builder.nextAccessor("biped/skill/chase_b_round_left", clip -> round(clip, body().legL));
        // One foot on the enemy, then the other, and both legs push. After that the way leads back.
        CHASE_OFF = builder.nextAccessor("biped/skill/chase_b_off", clip ->
            leap(clip, SpecialHit.CHASE_OFF, phase(0.0F, 0.10F, 0.200F, 0.280F, 0.740F, Float.MAX_VALUE, foot(body().legR), foot(body().legL)),
                0.740F, SpecialPaths.fittedTo(0.200F, 0.76F, SorceryConfig::chaseCatchUp)));
        CHASE_LOW = builder.nextAccessor("biped/skill/chase_b_low_circle", clip -> sweep(clip));
        // Begins in the picture the kick ends with, a third of a block up; the game's gravity brings him down.
        CHASE_MISS = builder.nextAccessor("biped/skill/chase_b_forward_miss", clip ->
            new ActionAnimation(0.0F, 0.80F, clip, Armatures.BIPED)
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5)));

        // --- Whoever is hit ---
        STAGGERED = builder.nextAccessor(STAGGERED_ID, clip -> staggered(clip));
        THROWN = builder.nextAccessor(THROWN_ID, clip -> thrown(clip));
        STANDS_UP = builder.nextAccessor(STANDS_UP_ID, clip ->
            epicFightsKnockdown(clip)
                // He lies where he was slammed; the clip's own fall backwards is behind him.
                .addProperty(ActionAnimationProperty.MOVE_ON_LINK, false));
    }

    /**
     * The slide stops at the first enemy: {@link SpecialPaths#shortenedUpTo} brings the sole to his
     * shin at the moment the window opens. When nobody is there he comes up again and runs on: a
     * punch is free from 0.60, walking when the clip is over, and the sprint is given back.
     */
    private static SpecialAnimation slide(AnimationAccessor<SpecialAnimation> clip) {
        float opens = 0.250F;
        float next = 0.600F;
        float end = 0.833F;
        SpecialAnimation slide = new SpecialAnimation(RUNNING_BLEND, clip, List.of(SpecialHit.SLIDE_TOUCH), null,
            phase(0.0F, 0.10F, opens, 0.450F, next, Float.MAX_VALUE, foot(body().legR))
                // One enemy: the sole stops at him.
                .addProperty(AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.setter(1.0F))) {
            {
                this.stateSpectrumBlueprint.newTimePair(next, end).addState(EntityState.MOVEMENT_LOCKED, true);
            }
        };
        slide.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, SpecialPaths.shortenedUpTo(opens, 0.95F));
        slide.addProperty(ActionAnimationProperty.COORD_SET_TICK, SpecialPaths.shortenedUpTo(opens, 0.95F));
        slide.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        // The player's own client decides whether he sprints, and Epic Fight stops a sprint in every tick
        // in which he may not walk, so it comes back only when the clip is over. If he no longer holds
        // "forward", the game stops it again by itself.
        slide.addEvents(StaticAnimationProperty.ON_END_EVENTS, AnimationEvent.SimpleEvent.create(
            (AnimationEvent.E1<Boolean>) (patch, self, params) -> {
                // False when a punch or the kick has cut the clip off.
                if (params.first()) {
                    patch.getOriginal().setSprinting(true);
                }
            }, AnimationEvent.Side.LOCAL_CLIENT));
        return slide;
    }

    /** Both ends of the grab: one swing down, the floor is hit at 0.667. */
    private static SpecialAnimation slam(AnimationAccessor<SpecialAnimation> clip, SpecialHit hit, SpecialAnimation.Aim aim) {
        SpecialAnimation slam = new SpecialAnimation(0.0F, clip, List.of(hit), aim,
            phase(0.0F, 0.0F, 0.660F, 0.740F, 1.367F, Float.MAX_VALUE, fist(body().toolR), fist(body().toolL)));
        // Both clips count from the enemy's place or stand still, so their way is never shortened.
        slam.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD);
        slam.addProperty(ActionAnimationProperty.COORD_SET_TICK, null);
        return slam;
    }

    /**
     * The one clip that lifts the player: its file has a track of its own for the way ("Coord"),
     * with a hop of 0.6 blocks. After the hit he slides on his hip, but not over an edge.
     */
    private static SpecialAnimation dropkick(AnimationAccessor<SpecialAnimation> clip) {
        float opens = 0.480F;
        SpecialAnimation kick = new SpecialAnimation(RUNNING_BLEND, clip, List.of(SpecialHit.DROPKICK), null,
            phase(0.0F, 0.20F, opens, 0.560F, 1.200F, Float.MAX_VALUE, foot(body().legR), foot(body().legL))
                .addProperty(AttackPhaseProperty.SWING_SOUND, EpicFightSounds.ROCKET_JUMP.get()));
        kick.addProperty(ActionAnimationProperty.MOVE_VERTICAL, true);
        kick.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, SpecialPaths.shortenedUpTo(opens, 1.05F));
        kick.addProperty(ActionAnimationProperty.COORD_SET_TICK, SpecialPaths.shortenedUpTo(opens, 1.05F));
        kick.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.60F, 2.5));
        return kick;
    }

    /**
     * A leap of Mahito's chase. Like the dropkick it lifts the player: the file has a track for the
     * way ("Coord"). When its kick has landed, skills open again as soon as he is down, so that the
     * next leap can follow.
     *
     * @param landedFrom from here on the next leap may follow
     * @param way        fits the way up to the kick to where the enemy is
     */
    private static SpecialAnimation leap(AnimationAccessor<SpecialAnimation> clip, SpecialHit hit, Phase kick, float landedFrom,
                                         MoveCoordFunctions.MoveCoordSetter way) {
        SpecialAnimation leap = new SpecialAnimation(LEAP_BLEND, clip, List.of(hit), null, landedFrom, kick);
        leap.addProperty(ActionAnimationProperty.MOVE_VERTICAL, true);
        leap.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way);
        leap.addProperty(ActionAnimationProperty.COORD_SET_TICK, way);
        // Nobody leaps after an enemy over the edge he was kicked off. The leap down begins in the air,
        // about a jump above the floor, so for it the edge is that much deeper.
        leap.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, hit == SpecialHit.CHASE_DOWN ? 4.0 : 2.5));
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

    /**
     * Past the enemy on both hands, down behind him, and the heel into his back. He never leaves the
     * floor. The way is fitted so that he ends one block behind the enemy, however near that one stood;
     * half a block to the side is part of the drawing ({@link SpecialPaths#mayGoRound} asks for room).
     *
     * @param heel the knee of the leg that kicks
     */
    private static SpecialAnimation round(AnimationAccessor<SpecialAnimation> clip, Joint heel) {
        SpecialAnimation round = new SpecialAnimation(LEAP_BLEND, clip, List.of(SpecialHit.CHASE_ROUND), null,
            phase(0.0F, 0.10F, 0.500F, 0.620F, 0.765F, Float.MAX_VALUE, foot(heel)));
        MoveCoordFunctions.MoveCoordSetter way =
            SpecialPaths.fittedTo(ROUND_HEEL_ARRIVES, -SpecialPaths.BEHIND_THE_ENEMY, SorceryConfig::chaseCatchUp);
        round.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way);
        round.addProperty(ActionAnimationProperty.COORD_SET_TICK, way);
        round.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        TurnRound.addTo(round);
        return round;
    }

    /** Down on his hands, and the straight leg goes once round him. Each enemy is hit when it passes him, and only once. */
    private static SpecialAnimation sweep(AnimationAccessor<SpecialAnimation> clip) {
        SpecialAnimation sweep = new SpecialAnimation(LEAP_BLEND, clip, List.of(SpecialHit.CHASE_LOW), null,
            phase(0.0F, 0.10F, 0.150F, 0.540F, 0.690F, Float.MAX_VALUE, JointColliderPair.of(body().legR, SWEEPING_LEG))
                .addProperty(AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.setter(8.0F)));
        // He turns on the spot, so his way is as drawn.
        sweep.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD);
        sweep.addProperty(ActionAnimationProperty.COORD_SET_TICK, null);
        sweep.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return sweep;
    }

    /**
     * Falls with the game's own gravity: the clip waits with the elbow raised until the floor is
     * near. From a low hop he first pushes himself up, or there would be no time to turn over.
     */
    private static SpecialAnimation elbowDrop(AnimationAccessor<SpecialAnimation> clip) {
        float waitsAt = 0.450F;
        float floor = 0.630F;
        SpecialAnimation drop = new SpecialAnimation(BLEND, clip, List.of(SpecialHit.ELBOW_DROP), Lifting::strikeWithElbow,
            phase(0.0F, 0.0F, floor, 0.720F, 0.900F, Float.MAX_VALUE, fist(body().elbowL)));
        drop.addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, SpecialPaths.waitsForTheFloor(waitsAt, floor));
        drop.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD);
        drop.addProperty(ActionAnimationProperty.COORD_SET_TICK, null);
        drop.addEvents(AnimationEvent.InTimeEvent.create(ELBOW_PUSH_AT, (AnimationEvent.E0) (patch, self, params) -> {
            LivingEntity player = patch.getOriginal();
            Vec3 motion = player.getDeltaMovement();
            if (motion.y < ELBOW_PUSH && SpecialPaths.heightAboveFloor(player, ELBOW_PUSH_BELOW + 1.0) < ELBOW_PUSH_BELOW) {
                player.setDeltaMovement(motion.x, ELBOW_PUSH, motion.z);
            }
        }, AnimationEvent.Side.LOCAL_CLIENT));
        return drop;
    }

    /** Epic Fight stops a falling enemy where he stands, in every tick, so a push would do nothing. */
    private static KnockdownAnimation thrown(AnimationAccessor<KnockdownAnimation> clip) {
        KnockdownAnimation thrown = epicFightsKnockdown(clip);
        thrown.addProperty(ActionAnimationProperty.REMOVE_DELTA_MOVEMENT, false);
        thrown.addProperty(ActionAnimationProperty.STOP_MOVEMENT, false);
        return thrown;
    }

    /**
     * Epic Fight's long stagger moves whoever plays it 0.9 blocks back by itself and takes every push
     * away. Here it is the other way round, so that the blocks in the config are the blocks he goes.
     */
    private static LongHitAnimation staggered(AnimationAccessor<LongHitAnimation> clip) {
        LongHitAnimation staggered = new LongHitAnimation(BLEND, clip, Armatures.BIPED)
            .setResourceLocation(Animations.BIPED_HIT_LONG.registryName().getNamespace(), Animations.BIPED_HIT_LONG.registryName().getPath());
        staggered.addProperty(ActionAnimationProperty.REMOVE_DELTA_MOVEMENT, false);
        staggered.addProperty(ActionAnimationProperty.STOP_MOVEMENT, false);
        staggered.addProperty(ActionAnimationProperty.COORD_GET, (self, patch, sheet, before, now) -> new Vec3f());
        return staggered;
    }

    /** A second registration of Epic Fight's own knockdown file, read from Epic Fight and not copied. */
    private static KnockdownAnimation epicFightsKnockdown(AnimationAccessor<KnockdownAnimation> clip) {
        return new KnockdownAnimation(BLEND, clip, Armatures.BIPED)
            .setResourceLocation(Animations.BIPED_KNOCKDOWN.registryName().getNamespace(), Animations.BIPED_KNOCKDOWN.registryName().getPath());
    }

    // =====================================================================
    // Small helpers for the table above
    // =====================================================================

    private static HumanoidArmature body() {
        return Armatures.BIPED.get();
    }

    private static JointColliderPair fist(Joint joint) {
        return JointColliderPair.of(joint, ColliderPreset.FIST);
    }

    private static JointColliderPair foot(Joint knee) {
        return JointColliderPair.of(knee, FOOT);
    }

    /**
     * One strike of a clip.
     *
     * @param start   where this strike's part of the clip begins; the end of the one before
     * @param commits from here on the player cannot turn any more
     * @param opens   the hit window
     * @param closes  the hit window
     * @param next    from here on the next punch may start
     * @param end     where the part ends; {@code Float.MAX_VALUE} for the last one
     */
    private static Phase phase(float start, float commits, float opens, float closes, float next, float end, JointColliderPair... limbs) {
        return new Phase(start, commits, opens, closes, next, end, InteractionHand.MAIN_HAND, limbs);
    }
}
