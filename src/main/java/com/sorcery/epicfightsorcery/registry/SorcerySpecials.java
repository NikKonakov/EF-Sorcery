package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.WhipAnimation;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.fist.HitSplash;
import com.sorcery.epicfightsorcery.fist.PhaseClock;
import com.sorcery.epicfightsorcery.fist.RunUp;
import com.sorcery.epicfightsorcery.fist.StruckPicture;
import com.sorcery.epicfightsorcery.hitstop.HitKind;
import com.sorcery.epicfightsorcery.special.AirDrop;
import com.sorcery.epicfightsorcery.special.HeavyImpact;
import com.sorcery.epicfightsorcery.special.Lariat;
import com.sorcery.epicfightsorcery.special.LariatRules;
import com.sorcery.epicfightsorcery.special.BraceAnimation;
import com.sorcery.epicfightsorcery.special.DrivenDown;
import com.sorcery.epicfightsorcery.special.FeintAnimation;
import com.sorcery.epicfightsorcery.special.GoesOn;
import com.sorcery.epicfightsorcery.special.MissAnimation;
import com.sorcery.epicfightsorcery.special.SideAfterDodge;
import com.sorcery.epicfightsorcery.special.SpecialAims;
import com.sorcery.epicfightsorcery.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.special.SpecialHit;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialPaths;
import com.sorcery.epicfightsorcery.special.SpecialPhases;
import com.sorcery.epicfightsorcery.special.SpecialTiming;
import com.sorcery.epicfightsorcery.special.StanceAnimation;
import com.sorcery.epicfightsorcery.special.StompPath;
import com.sorcery.epicfightsorcery.special.TurnRound;
import com.sorcery.epicfightsorcery.special.Untouchable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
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
import yesman.epicfight.api.animation.types.AttackAnimation.JointColliderPair;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.KnockdownAnimation;
import yesman.epicfight.api.animation.types.LongHitAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.api.collider.MultiOBBCollider;
import yesman.epicfight.api.utils.TimePairList;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.gameasset.ColliderPreset;
import yesman.epicfight.model.armature.HumanoidArmature;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The clips of the special moves (build plan, block 3; package {@code special/} runs them): the
 * author's picks of Dec 23 for the four fighting styles. The numbers are seconds on
 * each clip's own timeline and belong to the drawing. Where they come from is in
 * {@code docs/animations.md}. How long wind-up, attack and endlag really last is a config value
 * ({@link SpecialPhases}); each clip's {@link SpecialTiming} says where in the drawing they lie.
 * <p>
 * To swap a clip for a new drawing, replace its file and the numbers in its row here; nothing
 * else in the code knows them.
 */
public final class SorcerySpecials {
    private SorcerySpecials() {}

    public static AnimationAccessor<SpecialAnimation> RETURN_BLOW;
    /** Base, standing: one long bound, and both palms send everybody in front of him away. */
    public static AnimationAccessor<SpecialAnimation> TWO_HAND_PUSH;
    /** The same with somebody right there: he gathers and steps in once. From the stamp on it is the same drawing. */
    public static AnimationAccessor<SpecialAnimation> TWO_HAND_PUSH_NEAR;
    /** Nobody was there: his arms pull him on over the front foot, and one big step catches him. */
    public static AnimationAccessor<MissAnimation> TWO_HAND_PUSH_MISS;
    /** Base, running: a jump, a turn to the right, and the left leg straight through the enemy. */
    public static AnimationAccessor<SpecialAnimation> FLYING_KICK;
    /** Nobody was there: he comes down on the other foot, jumps on off it, somersaults with a turn and kneels, facing ahead. */
    public static AnimationAccessor<MissAnimation> FLYING_KICK_MISS;
    /** Base, in the air: the heel comes down from above. */
    public static AnimationAccessor<SpecialAnimation> AXE_KICK;
    /** Only the floor was there: it hurts, he hops on the left foot, holds the knee, and sets the foot down with care. */
    public static AnimationAccessor<MissAnimation> AXE_KICK_MISS;
    public static AnimationAccessor<SpecialAnimation> GUARD_CRASH;
    /** The end of Guard Crash when the ram met nobody: he stumbles on and stands open. */
    public static AnimationAccessor<MissAnimation> GUARD_CRASH_MISS;
    public static AnimationAccessor<SpecialAnimation> FINAL_BLOW;
    /** Its wind-up broken off with the block key. */
    public static AnimationAccessor<FeintAnimation> FINAL_BLOW_FEINT;
    public static AnimationAccessor<SpecialAnimation> SLIDE;
    /** The slide has met nobody: he is thrown forward over his foot, rolls and catches himself. */
    public static AnimationAccessor<MissAnimation> SLIDE_MISS;
    /** The end of the slide when the sole has touched somebody. */
    public static AnimationAccessor<SpecialAnimation> SLIDE_KICK;
    /** Itadori waits for a blow: the usual stance first, then the rare ones. They differ in the picture only. */
    public static List<AnimationAccessor<StanceAnimation>> COUNTER_STANCES;
    /** Somebody has struck at him there: slip, hook, seventeen punches, and the last blow throws. */
    public static AnimationAccessor<SpecialAnimation> COUNTER_ANSWER;
    /** After the last hit of his series: up behind the right fist. */
    public static AnimationAccessor<SpecialAnimation> RISING_UPPERCUT;
    /** Nobody was there: he comes down deep, with a hand near the floor, and stands open. */
    public static AnimationAccessor<MissAnimation> RISING_UPPERCUT_MISS;
    /** In the air: the right leg comes round. */
    public static AnimationAccessor<SpecialAnimation> AIR_KICK;
    /** Nobody was there: the leg takes him round once more, and he lands low. */
    public static AnimationAccessor<MissAnimation> AIR_KICK_MISS;
    public static AnimationAccessor<SpecialAnimation> GROUND_BLOW;
    public static AnimationAccessor<MissAnimation> GROUND_BLOW_MISS;
    /** The second movement after a charged blow on the ground: he tears the wave out. */
    public static AnimationAccessor<SpecialAnimation> GROUND_WAVE;
    public static AnimationAccessor<SpecialAnimation> DROPKICK;
    public static AnimationAccessor<MissAnimation> DROPKICK_MISS;
    /** Out of the roll of a dropkick that has broken a block: one long bound, one step, and both hands from above. */
    public static AnimationAccessor<SpecialAnimation> DROPKICK_CHASE;
    /** The same drawing as {@link #HAMMER_MISS}, with the endlag of this move. */
    public static AnimationAccessor<MissAnimation> DROPKICK_CHASE_MISS;
    /** The end of Todo's series: both arms go round, and the fists drive the enemy into the floor. */
    public static AnimationAccessor<SpecialAnimation> HAMMER;
    /** That blow met nobody: the floor throws his fists back over his head. */
    public static AnimationAccessor<MissAnimation> HAMMER_MISS;
    /** Todo in the air after a long fall: he hangs, raises the elbow and drops ({@link AirDrop}). */
    public static AnimationAccessor<SpecialAnimation> ELBOW_DROP;
    public static AnimationAccessor<MissAnimation> ELBOW_DROP_MISS;
    /** Todo's shoulder after a combo hit. */
    public static AnimationAccessor<SpecialAnimation> SHOULDER_SHOVE;
    /** Nobody was there: the shoulder pulls him on over the front foot, two heavy steps catch him. */
    public static AnimationAccessor<MissAnimation> SHOULDER_SHOVE_MISS;
    /** Todo's arm to one side after a combo hit, with its two endings when nobody was there: it drags him once round himself. */
    public static AnimationAccessor<SpecialAnimation> SIDE_SWEEP_RIGHT;
    public static AnimationAccessor<SpecialAnimation> SIDE_SWEEP_LEFT;
    public static AnimationAccessor<MissAnimation> SIDE_SWEEP_RIGHT_MISS;
    public static AnimationAccessor<MissAnimation> SIDE_SWEEP_LEFT_MISS;
    /** Todo sets himself against a blow; what follows when one comes, and the end of that when nobody is there any more. */
    public static AnimationAccessor<BraceAnimation> BRACE;
    public static AnimationAccessor<SpecialAnimation> BRACE_ANSWER_STRIKE;
    public static AnimationAccessor<MissAnimation> BRACE_ANSWER_MISS;
    /** The same drawing out of a hop, begun later; and out of the somersault above the enemy, later still. */
    public static AnimationAccessor<SpecialAnimation> ELBOW_DROP_SHORT;
    public static AnimationAccessor<SpecialAnimation> ELBOW_DROP_TURNED;
    /** Before it: onto the enemy's head, down into the knees, up again and over. */
    public static AnimationAccessor<SpecialAnimation> ELBOW_STOMP;
    /** Whoever he stands on: down on his knees, limp, until the elbow comes. */
    public static AnimationAccessor<LongHitAnimation> PRESSED_DOWN;
    /**
     * Mahito's chase: the slow leap from standing, which no key gives since the spinning top took its place, and the three that
     * follow a hit that landed.
     */
    public static AnimationAccessor<SpecialAnimation> CHASE_START;
    /** {@link #CHASE_START} out of a run: the same drawing, but it carries him as far as a dash. */
    public static AnimationAccessor<SpecialAnimation> CHASE_RUN;
    public static AnimationAccessor<SpecialAnimation> CHASE_FORWARD;
    public static AnimationAccessor<SpecialAnimation> CHASE_UP;
    public static AnimationAccessor<SpecialAnimation> CHASE_DOWN;
    /** After the hit in the air and the one out of a run: seven kicks, a somersault, and the heel drives the enemy into the floor. */
    public static AnimationAccessor<SpecialAnimation> CHASE_STORM;
    /** The same with a foot on the floor: a hop out of the knee's pose, then the kicks, {@link #STORM_HOP_TAKES} later than there. */
    public static AnimationAccessor<SpecialAnimation> CHASE_STORM_HOP;
    /** Nobody was there at the first two kicks: he drops on all fours like a cat. */
    public static AnimationAccessor<MissAnimation> CHASE_STORM_MISS;
    /** The three a movement key chooses after a combo hit. Round the enemy there is a clip for each side. */
    public static AnimationAccessor<SpecialAnimation> CHASE_ROUND_RIGHT;
    public static AnimationAccessor<SpecialAnimation> CHASE_ROUND_LEFT;
    public static AnimationAccessor<SpecialAnimation> CHASE_OFF;
    /** The same with energy and enough Focus for two leaps: one block further back, and {@link #CHASE_RUSH} follows. */
    public static AnimationAccessor<SpecialAnimation> CHASE_OFF_FAR;
    /** Out of that flip: he gathers on all fours, the floor breaks, ten blocks forward past the enemy, and he freezes behind him. */
    public static AnimationAccessor<SpecialAnimation> CHASE_RUSH;
    /** Nobody was there: he flies on, two rolls, and brakes with heels and hand. */
    public static AnimationAccessor<MissAnimation> CHASE_RUSH_MISS;
    public static AnimationAccessor<SpecialAnimation> CHASE_LOW;
    /** What the last hit of the series opens: the forehead. */
    public static AnimationAccessor<SpecialAnimation> CHASE_HEADBUTT;
    /** Nobody was there: his own momentum pulls him on, three stumbling steps and a hand on the floor. */
    public static AnimationAccessor<MissAnimation> CHASE_HEADBUTT_MISS;
    /** And when it has killed: he goes over the head of the dead one with his whole trunk and down onto his hands beside him ({@link DrivenDown}). */
    public static AnimationAccessor<MissAnimation> CHASE_HEADBUTT_KILL;
    /** Whoever that is: hangs at the brow as long as the impact lasts, then back and head hit the floor on the spot. */
    public static AnimationAccessor<LongHitAnimation> DRIVEN_INTO_THE_FLOOR;
    /** Todo out of a jump: behind his right arm through everybody in front of him ({@link Lariat}). */
    public static AnimationAccessor<SpecialAnimation> AIR_LARIAT;
    /** Nobody was there: the arm pulls the shoulders on, the hips come last, and he goes down on one knee and a hand. */
    public static AnimationAccessor<MissAnimation> AIR_LARIAT_MISS;
    /** Whoever it takes by the neck: his feet go up, he lands on his back and gets up again; and the same for whoever it has killed. */
    public static AnimationAccessor<KnockdownAnimation> FLIPPED;
    public static AnimationAccessor<LongHitAnimation> DIES_FLIPPED;
    /** Mahito out of the crouch: three blocks up with a roll forward, and down with feet and fists. */
    public static AnimationAccessor<SpecialAnimation> CHASE_STOMP;
    /** Nobody was near: the blow goes up his own arms, he hangs over his fists and gets up slowly. */
    public static AnimationAccessor<MissAnimation> CHASE_STOMP_MISS;
    /** Mahito out of standing: down on one hand, upside down round and round, and the last turn is the fastest. */
    public static AnimationAccessor<SpecialAnimation> CHASE_TOP;
    /** Nobody was near: the hand gives way, he slides round on his back and has to get up. */
    public static AnimationAccessor<MissAnimation> CHASE_TOP_MISS;
    /** The end of the slow first leap when the kick met nobody: he hops on after his own weight. */
    public static AnimationAccessor<MissAnimation> CHASE_MISS;
    /** The same after {@link #CHASE_RUN}: he comes down, falls forward over his foot and catches himself. */
    public static AnimationAccessor<MissAnimation> CHASE_RUN_MISS;
    /** The same drawing after a leap forward out of a hit, whose endlag is a setting of its own. */
    public static AnimationAccessor<MissAnimation> CHASE_FORWARD_MISS;
    /** Mahito misses clumsily (the author, Dec 25). Up: he runs backwards after his somersault. */
    public static AnimationAccessor<MissAnimation> CHASE_UP_MISS;
    /** Down: the heel slides away and he sits in the splits. */
    public static AnimationAccessor<MissAnimation> CHASE_DOWN_MISS;
    /** Round the enemy: he spins on like a top and stands there giddy. */
    public static AnimationAccessor<MissAnimation> CHASE_ROUND_RIGHT_MISS;
    public static AnimationAccessor<MissAnimation> CHASE_ROUND_LEFT_MISS;
    /** Low: the leg pulls his hands away from under him and he lies flat on his belly. */
    public static AnimationAccessor<MissAnimation> CHASE_LOW_MISS;
    /** Itadori to his right and to his left: slips the blow, wheels over one hand, and the leg comes over the enemy's shoulder. */
    private static ToOneSide cartwheelRight;
    private static ToOneSide cartwheelLeft;
    /** Itadori to his right and to his left: the head goes under the blow, and the hook of that side comes back out of the crouch. */
    private static ToOneSide liverRight;
    private static ToOneSide liverLeft;
    /** Whoever that hook has met: hangs over the fist as long as the impact lasts, then he holds his belly and gives half a block. */
    public static AnimationAccessor<WhipAnimation> FOLDED_OVER_THE_HOOK;
    /** Itadori's knee from below, and whoever it has met: the head flies back, then he reels on the spot. */
    public static AnimationAccessor<SpecialAnimation> KNEE_UP;
    private static AnimationAccessor<MissAnimation> kneeMiss;
    public static AnimationAccessor<WhipAnimation> REELS_FROM_THE_KNEE;
    /** {@link #DIES_THROWN} for a blow that is held as long as a special. */
    public static AnimationAccessor<LongHitAnimation> DIES_FOLDED;
    /** Base to his right and to his left: rolls out of the line, falls on both hands with his back to the enemy, and the heel goes back and up. */
    private static ToOneSide backKickRight;
    private static ToOneSide backKickLeft;
    /** Whoever that leg has met, by HIS side: tips over, lies and gets up. */
    public static AnimationAccessor<KnockdownAnimation> KICKED_OVER_RIGHT;
    public static AnimationAccessor<KnockdownAnimation> KICKED_OVER_LEFT;
    /** Epic Fight's knockdown, but a push still moves whoever falls: see {@link #thrown}. */
    public static AnimationAccessor<KnockdownAnimation> THROWN;
    /** {@link #THROWN} after a heavy blow: he folds over and falls when the impact is over ({@link HeavyImpact}). */
    public static AnimationAccessor<KnockdownAnimation> THROWN_AFTER;
    /** Epic Fight's death, the same for whoever a heavy blow has killed. */
    public static AnimationAccessor<LongHitAnimation> DIES_THROWN;
    /** The same without the wait, for whoever another closing blow has killed ({@code combat/KillingBlow}). */
    public static AnimationAccessor<LongHitAnimation> DIES_THROWN_AT_ONCE;
    /** {@link #THROWN} for whom somebody else has run into: he falls at once and goes no further than the push says. */
    public static AnimationAccessor<KnockdownAnimation> KNOCKED_OVER;
    /** {@link #THROWN_AFTER} and {@link #DIES_THROWN} for a blow from below: his head is thrown back in place of folding over. */
    public static AnimationAccessor<KnockdownAnimation> THROWN_UP;
    public static AnimationAccessor<LongHitAnimation> DIES_THROWN_UP;
    /** {@link #THROWN_AFTER} and {@link #DIES_THROWN} for the heaviest blow: the same clips, and they wait as long as it is held. */
    public static AnimationAccessor<KnockdownAnimation> THROWN_LAST;
    public static AnimationAccessor<LongHitAnimation> DIES_THROWN_LAST;
    /** Epic Fight's long stagger, but only a push moves whoever staggers: see {@link #staggered}. */
    public static AnimationAccessor<LongHitAnimation> STAGGERED;

    /**
     * The same, and the floor brakes his push as it brakes any other: he stops where the config says. In the other one he
     * glides three to four times as far, which would take him out of reach of {@link #CHASE_RUSH}.
     */
    public static AnimationAccessor<LongHitAnimation> STAGGERED_NEAR;

    /** Whoever that heel has met: he hits the floor, comes up half a block, lands and gets up. A stagger to Epic Fight, and no knockdown. */
    public static AnimationAccessor<LongHitAnimation> BOUNCED;

    /** Whoever Itadori's last hit or Return Blow's has met in the body: folds over the fist, holds his belly and gives half a block. */
    public static AnimationAccessor<LongHitAnimation> BENT_OVER;

    /** Hit from behind: his belly goes first, the back arches, two steps catch him. The long one holds his back until a stagger of 1.3 s is over. */
    public static AnimationAccessor<LongHitAnimation> KICKED_IN_THE_BACK;
    public static AnimationAccessor<LongHitAnimation> KICKED_IN_THE_BACK_LONG;

    /** In {@link #CHASE_OFF_FAR}: {@link #CHASE_RUSH} begins with this picture. */
    public static final float RUSH_BEGINS = 0.830F;
    /** In {@link #CHASE_RUSH}: off the floor; the fist is at the enemy; and past him, where {@link #CHASE_RUSH_MISS} goes on. */
    public static final float RUSH_TAKES_OFF = 0.620F;
    /** The air is heard while his weight is still going forward, or half of it would be over when he arrives. */
    private static final float RUSH_IS_HEARD = 0.420F;
    private static final float RUSH_ARRIVES = 0.880F;
    private static final float RUSH_PAST_HIM = 0.960F;
    /** In {@link #CHASE_RUSH}: he is in the pose he hits with, and the fist can meet somebody. */
    private static final float RUSH_STRIKES = 0.800F;

    /**
     * In the clip of the cartwheel: his head is out of the way of every blow from the first of these times to the second; and the
     * leg has swung through.
     */
    private static final float WHEEL_SLIPS_FROM = 0.030F;
    private static final float WHEEL_SLIPS_UNTIL = 0.240F;
    private static final float WHEEL_KICKED = 0.450F;
    /**
     * In {@link #liverBlow}: from the press on he slips, the blend into the clip included, and that is a fifth of a second; the fist is in, deepest; and
     * its attack is over. No longer than that: the hook itself can be stopped.
     */
    private static final float SLIPS_FROM = 0.0F;
    private static final float SLIPS_UNTIL = 0.250F;
    private static final float HOOK_DEEPEST = 0.485F;
    private static final float HOOKED = 0.490F;
    /** So far he turns: he ends straight beside the enemy, and the hook comes along the new line. */
    public static final float HOOK_TURNS = 90.0F;
    /** Both his feet are off the floor from here to there: only then may he go further than drawn. */
    private static final SpecialPaths.OffTheFloor HOOK_LEAP = new SpecialPaths.OffTheFloor(0.085F, 0.220F);
    /** In {@link #KNEE_UP}: blocks between him and the enemy when the knee is highest. */
    private static final float KNEES_FROM = 0.85F;
    /** Blocks up to which he goes after somebody whom the hit before has pushed away. Only while the feet are on their way. */
    private static final float HOOK_FURTHER = 0.70F;
    /** In the clip of whoever it meets: the pictures over the fist, and he steps back until then. */
    private static final float OVER_THE_FIST = 0.050F;
    private static final float GIVES_WAY_UNTIL = 0.340F;
    /** In {@link #KNEE_UP}: the knee is highest, and its attack is over. */
    private static final float KNEE_HIGHEST = 0.325F;
    private static final float KNEED = 0.350F;
    /** In {@link #backKick}: from here to there he rolls and no blow finds him; and the kick is over, where the miss goes on. */
    private static final float ROLLS_FROM = 0.050F;
    private static final float ROLLS_UNTIL = 0.396F;
    private static final float KICKED_BACK = 0.667F;
    /** The sole is in his chest, and so many blocks he is away from him then. */
    private static final float BACK_KICK_ARRIVES = 0.600F;
    private static final float BACK_KICKS_FROM = 0.76F;
    /** He comes back at him from there along this line, and ends turned to him. */
    public static final float BACK_KICK_TURNS = 45.0F;
    /** So many blocks further than drawn the roll takes him, towards an enemy whom the hit before has pushed away. */
    private static final float ROLLS_FURTHER = 1.10F;
    /** In the clips of whoever that kick meets: up to here he is folded over the leg. */
    private static final float FOLDED_OVER_THE_LEG = 0.240F;

    /** In {@link #CHASE_STORM}: seconds at which the seven kicks arrive, right leg first. */
    private static final float[] STORM_KICKS = {0.270F, 0.400F, 0.520F, 0.630F, 0.730F, 0.820F, 0.955F};
    /** Seconds before and after that in which a kick can meet somebody. */
    private static final float STORM_KICK_WINDOW = 0.03F;
    /** In {@link #CHASE_STORM}: the somersault has begun, the heel arrives, and he is down on the floor. */
    private static final float STORM_TURNS_OVER = 1.055F;
    private static final float STORM_HEEL = 1.508F;
    private static final float STORM_FLOOR = 1.597F;
    /** In {@link #CHASE_STORM}: two kicks have met nobody, {@link #CHASE_STORM_MISS} goes on from this picture. */
    private static final float STORM_MISSED = 0.450F;
    /** In {@link #CHASE_STORM_HOP}: by so much every picture from the first kick on comes later, and until then his foot is down. */
    private static final float STORM_HOP_TAKES = 0.150F;
    private static final float STORM_HOP_LEAVES = 0.175F;
    /** Where he is drawn round the enemy, from the first kick to the floor. */
    private static final List<SpecialPaths.Beside> STORM_PLACES = List.of(new SpecialPaths.Beside(0.270F, 0.99F, 0.74F),
        new SpecialPaths.Beside(0.520F, 1.01F, 0.86F), new SpecialPaths.Beside(0.820F, 1.03F, 1.02F), new SpecialPaths.Beside(0.955F, 1.07F, 1.02F),
        new SpecialPaths.Beside(1.106F, 1.20F, 1.38F), new SpecialPaths.Beside(1.218F, 1.10F, 1.70F), new SpecialPaths.Beside(1.329F, 0.82F, 1.76F),
        new SpecialPaths.Beside(1.429F, 0.75F, 1.58F), new SpecialPaths.Beside(1.531F, 0.52F, 1.04F), new SpecialPaths.Beside(STORM_FLOOR, 0.39F, 0.0F));

    /** Seconds from any picture of any stance into the slip. Shorter, and an arm that is stretched out would jump. */
    private static final float ANSWER_BLEND = 0.08F;
    /** In {@link #COUNTER_ANSWER}: the hook, the seventeen punches, right fist first, and the last blow arrive; and the hit window closes. */
    private static final float ANSWER_HOOK = 0.255F;
    private static final float[] ANSWER_PUNCHES = {0.700F, 0.800F, 0.890F, 0.970F, 1.038F, 1.105F, 1.172F, 1.238F, 1.305F, 1.372F, 1.439F,
        1.505F, 1.572F, 1.639F, 1.705F, 1.772F, 1.839F};
    private static final float ANSWER_LAST = 2.095F;
    private static final float ANSWER_CLOSES = 2.120F;
    /** Seconds before and after its moment in which one of these can meet him, and what parts two that follow at once. */
    private static final float ANSWER_WINDOW = 0.035F;
    private static final float A_HAIR = 0.001F;
    /** Blocks he goes further than drawn at most, to get to whoever struck from further away. */
    private static final float ANSWER_CATCHES_UP = 1.5F;
    /** How far from the enemy's middle he is drawn, from the hook to the last blow. */
    private static final List<SpecialPaths.Beside> ANSWER_PLACES = List.of(new SpecialPaths.Beside(ANSWER_HOOK, 0.95F, 0.0F),
        new SpecialPaths.Beside(2.000F, 1.00F, 0.0F), new SpecialPaths.Beside(ANSWER_LAST, 0.80F, 0.0F));

    /** In {@link #RISING_UPPERCUT}: the attack is over, and with nobody hit {@link #RISING_UPPERCUT_MISS} goes on from this picture. */
    private static final float UPPERCUT_MISSED = 0.325F;
    /** In the same clip: the fist arrives; he is down again; and how high the drawing lifts him. */
    private static final float UPPERCUT_ARRIVES = 0.325F;
    private static final float UPPERCUT_LANDS = 1.085F;
    private static final float UPPERCUT_DRAWN_HEIGHT = 2.2F;
    /** In {@link #AIR_KICK}: the foot arrives; with nobody hit {@link #AIR_KICK_MISS} goes on from the second picture. */
    private static final float AIR_KICK_ARRIVES = 0.335F;
    private static final float AIR_KICKED = 0.433F;
    /** In the same clip: the leg is stretched a little earlier, but here it points straight at the enemy. */
    private static final float AIR_KICK_STRAIGHT = 0.350F;
    /** In the same clip: he hangs until here, then falls; from the second picture on he waits for the floor, and meets it in the third. */
    private static final float AIR_KICK_HANGS = 0.500F;
    private static final float AIR_KICK_WAITS = 0.660F;
    private static final float AIR_KICK_LANDS = 0.785F;
    /** Blocks these two go further than drawn at most to get to the enemy. */
    private static final float LEAPS_FURTHER = 1.0F;

    /**
     * Another drawing of a run-up for an enemy who is near: he gathers over one long braking step in place of running on the spot. Its moments are those of the
     * first drawing, and from the picture in which he leaves the floor on the two are the same.
     *
     * @param upTo blocks to the enemy when the blow arrives, at most
     */
    private record Near(SpecialPhases phases, float upTo, AnimationAccessor<SpecialAnimation> clip) {}

    /** Blocks to the enemy up to which there is no room for a bound before the braking step. */
    private static final float ONE_FOOT_STANDS = 3.2F;

    /** The nearest first. */
    private static final List<Near> NEAR = new ArrayList<>();

    /** The drawing for that much room, if this move out of a run has one. */
    public static Optional<AnimationAccessor<SpecialAnimation>> nearOf(SpecialPhases phases, double room) {
        return NEAR.stream().filter(near -> near.phases == phases && room <= near.upTo).findFirst().map(Near::clip);
    }

    /** All of them, for the GameTests. */
    public static List<AnimationAccessor<SpecialAnimation>> nearOf(SpecialPhases phases) {
        return NEAR.stream().filter(near -> near.phases == phases).map(Near::clip).toList();
    }

    /** With somebody up to so many blocks away {@link #TWO_HAND_PUSH_NEAR} plays: for less he only steps. */
    public static final float PUSH_WITH_ONE_STEP = 2.6F;
    /** Blocks its one step goes further than drawn at most, up to somebody that far away. */
    private static final float ONE_STEP_FURTHER = 1.0F;
    /** In {@link #TWO_HAND_PUSH} and {@link #TWO_HAND_PUSH_NEAR}: the arms are out; with nobody hit {@link #TWO_HAND_PUSH_MISS} goes on from here. */
    private static final float PUSHED = 0.917F;
    private static final float PUSHED_NEAR = 0.583F;

    /** In {@link #FLYING_KICK}: the kick is over, and with nobody hit {@link #FLYING_KICK_MISS} goes on from this picture. */
    private static final float FLYING_KICKED = 1.133F;
    /** In {@link #AXE_KICK}: the leg is up beside the head; the heel is on the floor; and with nobody hit {@link #AXE_KICK_MISS} goes on. */
    private static final float AXE_WAITS = 0.465F;
    private static final float AXE_LANDS = 0.600F;
    private static final float AXE_KICKED = 0.700F;
    /** In {@link #GUARD_CRASH}: with nobody hit by now, {@link #GUARD_CRASH_MISS} goes on from this picture. */
    public static final float CRASH_MISSED = 1.800F;
    /** In {@link #DROPKICK}: the kick is over, and with nobody hit {@link #DROPKICK_MISS} goes on from this picture. */
    private static final float DROPKICK_MISSED = 1.560F;
    /** In {@link #DROPKICK}: he has rolled onto his feet and is not up yet, and {@link #DROPKICK_CHASE} begins with this picture. */
    public static final float CHASE_FOLLOWS = 2.240F;
    /** In {@link #HAMMER}: both hands are on the floor, and the blow is over. */
    private static final float HAMMER_STRUCK = 0.630F;
    /** In {@link #DROPKICK_CHASE}: every picture of that blow comes so much later than in {@link #HAMMER}. */
    private static final float CHASE_TAKES_LONGER = 0.400F;
    /** In the same clip: he is in the air already, in the middle of the long bound. */
    public static final float CHASE_IN_THE_BOUND = 0.460F;
    /** In the same clip: from here on his direction stays. */
    public static final float CHASE_RAISES_HIS_FISTS = 0.700F;
    /** So far in front of the enemy's middle he stands when both hands come down, as drawn. */
    private static final float HAMMER_STAND_OFF = 1.0F;
    /** In {@link #SLIDE}: he has slid as far as he goes, and with nobody touched {@link #SLIDE_MISS} goes on from this picture. */
    private static final float SLIDE_MISSED = 1.400F;
    /** In {@link #GUARD_CRASH}: the forearms open and whoever they carried flies ahead. */
    public static final float CRASH_THROWS = 1.887F;
    /** In {@link #CHASE_FORWARD} and {@link #CHASE_START}: the kick is over; with nobody hit, {@link #CHASE_MISS} goes on from here. */
    private static final float FORWARD_KICKED = 0.467F;
    private static final float START_KICKED = 0.827F;
    /** The same in {@link #CHASE_UP}, {@link #CHASE_DOWN}, {@link #CHASE_ROUND_RIGHT}, {@link #CHASE_ROUND_LEFT} and {@link #CHASE_LOW}. */
    private static final float UP_KICKED = 0.342F;
    private static final float DOWN_KICKED = 0.640F;
    private static final float ROUND_KICKED = 1.020F;
    private static final float LOW_SWEPT = 0.540F;
    /** In {@link #CHASE_HEADBUTT}: the head has swung through; with nobody hit, {@link #CHASE_HEADBUTT_MISS} goes on from here. */
    private static final float HEADBUTT_SWUNG = 0.620F;
    /** In {@link #CHASE_HEADBUTT_KILL}: the dead one hits the floor. */
    private static final float HEADBUTT_HITS_THE_FLOOR = 0.150F;
    /** In {@link #DRIVEN_INTO_THE_FLOOR}: up to here he hangs at the brow. */
    private static final float HANGS_AT_THE_BROW = 0.030F;
    /** In {@link #AIR_LARIAT}: the arm is at the neck of whoever stands where the clip expects him. */
    private static final float NECK_ON_THE_ARM = 0.368F;
    /** In {@link #FLIPPED}: up to here he hangs over the arm. */
    private static final float HANGS_OVER_THE_ARM = 0.035F;
    /** Ticks after which the stone under a blow is heard: in the same tick the blow covers it. The foot of the headbutt stamps a moment before. */
    private static final int STONE_FOLLOWS = 2;
    private static final int STONE_FOLLOWS_THE_HEAD = 3;
    /** In {@link #CHASE_STOMP}: feet and fists meet the floor; and what he does next begins in the second picture. */
    private static final float STOMP_LANDS = StompPath.LANDS;
    private static final float STOMP_LANDED = 0.790F;
    /** The picture of the fall that waits for the floor. */
    private static final float STOMP_WAITS = 0.597F;
    /** Blocks the fall into the spinning top goes further than drawn at most: more would look like flying. */
    private static final float HEAVY_CATCHES_UP = 1.5F;
    /** In {@link #CHASE_TOP}: seconds at which a leg goes past whoever stands in front, when the last kick arrives, and when it is over. */
    private static final float[] TOP_KICKS = {0.960F, 1.140F, 1.280F, 1.400F, 1.520F};
    private static final float TOP_KICK_WINDOW = 0.05F;
    /** In {@link #CHASE_TOP}: he has drawn his legs in for the last turn. */
    private static final float TOP_GATHERS = 1.700F;
    private static final float TOP_LAST_KICK = 1.900F;
    private static final float TOP_IS_OVER = 1.950F;
    /** In {@link #CHASE_ROUND_RIGHT} and {@link #CHASE_ROUND_LEFT}: the sole is at the enemy's back. */
    public static final float ROUND_KICK_ARRIVES = 0.92F;
    /** The same two: no blow finds him in the very short step aside. After it he can be hit. */
    private static final float ROUND_SLIPS_FROM = 0.020F;
    private static final float ROUND_SLIPS_UNTIL = 0.130F;
    /** And his one bound round the enemy: only there may he go further than drawn, or the foot he stands on would slide. */
    private static final SpecialPaths.OffTheFloor ROUND_STEP = new SpecialPaths.OffTheFloor(0.290F, 0.500F);
    /** Out of a dodge he begins with that step. */
    private static final SideAfterDodge.Later ROUND_AFTER_A_DODGE =
        new SideAfterDodge.Later(0.120F, 0.640F, ROUND_KICK_ARRIVES, 0.325F, -SpecialPaths.BEHIND_THE_ENEMY);
    /** How far he has turned at their end, in degrees: then he looks back at the enemy. */
    public static final float ROUND_TURNS = 180.0F;
    /** In {@link #GROUND_BLOW}: he is still down on his fists, and all its endings begin in this picture. */
    public static final float GROUND_BLOW_ENDS = 1.200F;
    /** In {@link #ELBOW_DROP}: the whole body lies flat; both its endings begin in this picture. */
    public static final float ELBOW_DROP_ENDS = 0.685F;
    /** In {@link #ELBOW_STOMP}: he comes down on the head; he may go over into the drop without a somersault; and he has turned over. */
    public static final float ELBOW_STOMP_COMES_DOWN = 0.290F;
    public static final float ELBOW_STOMP_WITHOUT_A_TURN = 1.100F;
    public static final float ELBOW_STOMP_TURNED_OVER = 1.720F;
    /** In {@link #SHOULDER_SHOVE}: the shoulder has gone through; with nobody hit, {@link #SHOULDER_SHOVE_MISS} goes on from here. */
    private static final float SHOVE_THROUGH = 0.460F;
    /** In {@link #SIDE_SWEEP_RIGHT} and {@link #SIDE_SWEEP_LEFT}: the arm is behind him; with nobody hit, the ending goes on from here. */
    private static final float SWEPT = 0.740F;
    /** One big step takes him round the enemy by about so much, and he turns to him by as much. */
    public static final float SWEEP_TURNS = 45.0F;
    /** In {@link #BRACE_ANSWER_STRIKE}: the fist is through; with nobody hit, the ending goes on from here. */
    private static final float ANSWERED = 0.740F;

    /** Seconds the body takes to blend into a special, as into a combo hit and into a sprint attack. */
    private static final float BLEND = 0.08F;
    private static final float RUNNING_BLEND = 0.06F;
    /** Out of the stand into the blow that meets it: it must be seen at once. */
    private static final float STRUCK_BLEND = 0.05F;

    /** The leaps begin in many poses, so the body gets a little longer. */
    private static final float LEAP_BLEND = 0.10F;

    // The clips that are Epic Fight's own files, played a second time with other rules. Not
    // written inside nextAccessor(...): tools/ci/check_repo.py takes a name there for a file of ours.
    private static final String THROWN_ID = "biped/skill/thrown_down";
    private static final String STAGGERED_ID = "biped/skill/staggered";
    private static final String STAGGERED_NEAR_ID = "biped/skill/staggered_near";
    private static final String THROWN_AFTER_ID = "biped/skill/thrown_after_an_impact";
    private static final String FOLDED_ID = "biped/skill/folded_over_the_hook";
    private static final String BENT_OVER_FILE = "biped/skill/bent_over";
    private static final String REELS_ID = "biped/skill/reels_from_the_knee";
    private static final String DIES_FOLDED_ID = "biped/skill/dies_folded";
    private static final String DIES_THROWN_ID = "biped/skill/dies_thrown";
    private static final String DIES_THROWN_AT_ONCE_ID = "biped/skill/dies_thrown_at_once";
    private static final String KNOCKED_OVER_ID = "biped/skill/knocked_over";
    private static final String THROWN_UP_ID = "biped/skill/thrown_up_after_an_impact";
    private static final String DIES_THROWN_UP_ID = "biped/skill/dies_thrown_up";
    private static final String THROWN_LAST_ID = "biped/skill/thrown_after_the_heaviest_impact";
    private static final String DIES_THROWN_LAST_ID = "biped/skill/dies_thrown_after_the_heaviest_impact";
    // And files of ours that two clips play.
    private static final String FLIPPED_FILE = "biped/skill/flipped_over_an_arm";
    private static final String DIES_FLIPPED_ID = "biped/skill/dies_flipped_over_an_arm";
    private static final String CHASE_MISS_FILE = "biped/skill/chase_b_forward_miss";
    private static final String CHASE_FORWARD_MISS_ID = "biped/skill/chase_b_forward_leap_miss";
    private static final String HAMMER_MISS_FILE = "biped/skill/planted_b_sledge_miss";
    private static final String ELBOW_DROP_FILE = "biped/skill/planted_b_air_drop";
    private static final String ELBOW_DROP_SHORT_ID = "biped/skill/planted_b_air_drop_short";
    private static final String ELBOW_DROP_TURNED_ID = "biped/skill/planted_b_air_drop_turned";
    private static final String DROPKICK_CHASE_MISS_ID = "biped/skill/planted_b_dropkick_chase_miss";

    /** The same foot as in {@code SorceryStyleHits}: a leg's joint is the knee, the foot is 0.39 blocks further down. */
    private static final Collider FOOT = new MultiOBBCollider(3, 0.4D, 0.4D, 0.4D, 0.0D, 0.3D, 0.0D);
    /**
     * The leap out of a run carries all of him against the enemy: whoever is in front of his body is met too, down to the floor under him,
     * where the foot alone passed over the lowest and beside the narrow ones. As {@code SorceryStyleHits.BEHIND_THE_KNEE}. At the root the
     * box stands upright and faces where the player does, however the clip turns his body: 1.05 to each side, and its middle 0.55 ahead.
     */
    private static final Collider BEHIND_THE_FOOT = new MultiOBBCollider(3, 1.05D, 1.0D, 0.75D, 0.0D, 0.30D, -0.55D);
    private static final double LEAP_MEETS_BESIDE = 1.2;
    /** The foot of the flying kick is at the height of a chest, and it meets a wolf too. */
    private static final Collider WIDE_FOOT = new MultiOBBCollider(3, 0.65D, 0.4D, 0.65D, 0.0D, 0.3D, 0.0D);

    /** The shoulder and the upper arm: the joint is the shoulder, and the arm hangs down along the body when he shoves. */
    private static final Collider SHOULDER = new MultiOBBCollider(3, 0.45D, 0.45D, 0.45D, 0.0D, 0.1D, 0.0D);

    /** The head: its joint is the neck, and the box reaches a little over the forehead. As big as a fist's. */
    private static final Collider HEAD = new MultiOBBCollider(3, 0.4D, 0.4D, 0.4D, 0.0D, 0.25D, 0.0D);

    /**
     * The whole leg of the low sweep, from the knee joint on. It reaches 1.5 blocks from the player in front of him
     * and 2.0 behind, 0.8 further than the drawn shoe: a hit pushes the enemies apart, and the sweep is for all of
     * them (0.3 of it is the author's wish of Dec 25). It is longer and not thicker, so that it stays low.
     */
    private static final Collider SWEEPING_LEG = new MultiOBBCollider(5, 0.35D, 0.75D, 0.35D, 0.0D, 0.5D, 0.0D);

    /** The clip a move begins with. Of two for two sides it is the one for the right side. */
    public static AnimationAccessor<? extends StaticAnimation> of(SpecialMove move) {
        return switch (move) {
            case TWO_HAND_PUSH -> TWO_HAND_PUSH;
            case FLYING_KICK -> FLYING_KICK;
            case AXE_KICK -> AXE_KICK;
            case RETURN_BLOW -> RETURN_BLOW;
            case GUARD_CRASH -> GUARD_CRASH;
            case FINAL_BLOW -> FINAL_BLOW;
            case SLIDE -> SLIDE;
            case LIVER_BLOW -> liverRight.kick();
            case KNEE_UP -> KNEE_UP;
            case CARTWHEEL_KICK -> cartwheelRight.kick();
            case BACK_KICK -> backKickRight.kick();
            case COUNTER_BARRAGE -> COUNTER_STANCES.getFirst();
            case RISING_UPPERCUT -> RISING_UPPERCUT;
            case AIR_KICK -> AIR_KICK;
            case GROUND_BLOW -> GROUND_BLOW;
            case DROPKICK -> DROPKICK;
            case AIR_LARIAT -> AIR_LARIAT;
            case ELBOW_DROP -> ELBOW_DROP;
            case HAMMER -> HAMMER;
            case SHOULDER_SHOVE -> SHOULDER_SHOVE;
            case SIDE_SWEEP -> SIDE_SWEEP_RIGHT;
            case BRACE_ANSWER -> BRACE;
            case CHASE_START -> CHASE_START;
            case CHASE_FORWARD -> CHASE_FORWARD;
            case CHASE_UP -> CHASE_UP;
            case CHASE_STORM -> CHASE_STORM;
            case CHASE_DOWN -> CHASE_DOWN;
            case CHASE_ROUND -> CHASE_ROUND_RIGHT;
            case CHASE_OFF -> CHASE_OFF;
            case CHASE_LOW -> CHASE_LOW;
            case CHASE_HEADBUTT -> CHASE_HEADBUTT;
            case CHASE_STOMP -> CHASE_STOMP;
            case CHASE_TOP -> CHASE_TOP;
        };
    }

    /** The clip for the left side; empty for a move that has only one. */
    public static Optional<AnimationAccessor<SpecialAnimation>> leftOf(SpecialMove move) {
        return Optional.ofNullable(switch (move) {
            case CHASE_ROUND -> CHASE_ROUND_LEFT;
            case SIDE_SWEEP -> SIDE_SWEEP_LEFT;
            case LIVER_BLOW -> liverLeft.kick();
            case CARTWHEEL_KICK -> cartwheelLeft.kick();
            case BACK_KICK -> backKickLeft.kick();
            default -> null;
        });
    }

    /**
     * The ending of a move that met nobody.
     *
     * @param from seconds in the move's clip: its attack is over, and with nobody hit this clip goes on from there
     */
    public record Miss(AnimationAccessor<MissAnimation> clip, float from) {}

    /**
     * The clips of a blow to one side. The two sides are drawn apart, because he begins and ends in his own stance.
     */
    public record ToOneSide(AnimationAccessor<SpecialAnimation> kick, Miss miss) {}

    public static ToOneSide cartwheel(boolean toTheLeft) {
        return toTheLeft ? cartwheelLeft : cartwheelRight;
    }

    public static ToOneSide liverBlow(boolean toTheLeft) {
        return toTheLeft ? liverLeft : liverRight;
    }

    /** The knee met nobody: up on his toes, the weight goes on over the foot, and he lunges down onto the leg that comes down. */
    public static Miss kneeMiss() {
        return new Miss(kneeMiss, KNEED);
    }

    public static ToOneSide backKick(boolean toTheLeft) {
        return toTheLeft ? backKickLeft : backKickRight;
    }

    /** The end of {@link #CHASE_RUSH} when it met nobody. */
    public static Miss missOfTheRush() {
        return new Miss(CHASE_RUSH_MISS, RUSH_PAST_HIM);
    }

    /** The end of {@link #DROPKICK_CHASE} when its blow met nobody. */
    public static Miss missOfTheChase() {
        return new Miss(DROPKICK_CHASE_MISS, HAMMER_STRUCK + CHASE_TAKES_LONGER);
    }

    /** The end of {@link #CHASE_STORM_HOP} when its first two kicks met nobody. */
    public static Miss missOfTheHop() {
        return new Miss(CHASE_STORM_MISS, STORM_MISSED + STORM_HOP_TAKES);
    }

    /** The end of {@link #TWO_HAND_PUSH_NEAR} when it met nobody. */
    public static Miss missOfThePushWithOneStep() {
        return new Miss(TWO_HAND_PUSH_MISS, PUSHED_NEAR);
    }

    /** The end of {@link #SIDE_SWEEP_LEFT} when it met nobody. */
    public static Miss missOfTheLeftSweep() {
        return new Miss(SIDE_SWEEP_LEFT_MISS, SWEPT);
    }

    /** The end of {@link #CHASE_ROUND_LEFT} when the kick met nobody. */
    public static Miss missOfTheWayLeft() {
        return new Miss(CHASE_ROUND_LEFT_MISS, ROUND_KICKED);
    }

    /**
     * Empty for a move without a clip of its own for a miss: he stands in the pose of the blow then.
     *
     * @param outOfARun Mahito's first leap was {@link #CHASE_RUN}
     */
    public static Optional<Miss> missOf(SpecialMove move, boolean outOfARun) {
        return Optional.ofNullable(switch (move) {
            case TWO_HAND_PUSH -> new Miss(TWO_HAND_PUSH_MISS, PUSHED);
            case FLYING_KICK -> new Miss(FLYING_KICK_MISS, FLYING_KICKED);
            case AXE_KICK -> new Miss(AXE_KICK_MISS, AXE_KICKED);
            case GUARD_CRASH -> new Miss(GUARD_CRASH_MISS, CRASH_MISSED);
            case DROPKICK -> new Miss(DROPKICK_MISS, DROPKICK_MISSED);
            case SLIDE -> new Miss(SLIDE_MISS, SLIDE_MISSED);
            case RISING_UPPERCUT -> new Miss(RISING_UPPERCUT_MISS, UPPERCUT_MISSED);
            case AIR_KICK -> new Miss(AIR_KICK_MISS, AIR_KICKED);
            case GROUND_BLOW -> new Miss(GROUND_BLOW_MISS, GROUND_BLOW_ENDS);
            case AIR_LARIAT -> new Miss(AIR_LARIAT_MISS, LariatRules.LANDS);
            case ELBOW_DROP -> new Miss(ELBOW_DROP_MISS, ELBOW_DROP_ENDS);
            case HAMMER -> new Miss(HAMMER_MISS, HAMMER_STRUCK);
            case SHOULDER_SHOVE -> new Miss(SHOULDER_SHOVE_MISS, SHOVE_THROUGH);
            case SIDE_SWEEP -> new Miss(SIDE_SWEEP_RIGHT_MISS, SWEPT);
            case BRACE_ANSWER -> new Miss(BRACE_ANSWER_MISS, ANSWERED);
            case CHASE_FORWARD -> new Miss(CHASE_FORWARD_MISS, FORWARD_KICKED);
            case CHASE_UP -> new Miss(CHASE_UP_MISS, UP_KICKED);
            case CHASE_DOWN -> new Miss(CHASE_DOWN_MISS, DOWN_KICKED);
            case CHASE_ROUND -> new Miss(CHASE_ROUND_RIGHT_MISS, ROUND_KICKED);
            case CHASE_LOW -> new Miss(CHASE_LOW_MISS, LOW_SWEPT);
            case CHASE_HEADBUTT -> new Miss(CHASE_HEADBUTT_MISS, HEADBUTT_SWUNG);
            case CHASE_STOMP -> new Miss(CHASE_STOMP_MISS, STOMP_LANDED);
            case CHASE_TOP -> new Miss(CHASE_TOP_MISS, TOP_IS_OVER);
            case CHASE_STORM -> new Miss(CHASE_STORM_MISS, STORM_MISSED);
            case CHASE_START -> new Miss(outOfARun ? CHASE_RUN_MISS : CHASE_MISS, START_KICKED);
            default -> null;
        });
    }

    /** Called once, after every other clip of the mod, so that none of their ids moves. */
    static void build(AnimationBuilder builder) {
        // --- Plain style ---
        // Forearms up from 0.15 to 0.50 (SpecialMove), then right jab, left jab, and a straight from the hip. He steps with every blow,
        // and his way ends in front of the enemy, or he would stand inside one who was a step away. It follows a hit that has pushed
        // the enemy away, so the first step goes after him.
        RETURN_BLOW = builder.nextAccessor("biped/skill/divergent_fist_b_three_blows", clip -> {
            SpecialTiming timing = SpecialTiming.of(SpecialPhases.RETURN_BLOW, 0.500F, 0.600F, 1.600F, 1.700F, 1.950F);
            MoveCoordFunctions.MoveCoordSetter way = SpecialPaths.catchesUpAndEndsInFront(new SpecialPaths.OffTheFloor(0.440F, 0.650F),
                0.700F, 1.20F, timing.stands(), 0.95F, SorceryConfig::returnCatchUp);
            return new SpecialAnimation(BLEND, clip, timing,
                List.of(SpecialHit.RETURN_RIGHT_JAB, SpecialHit.RETURN_LEFT_JAB, SpecialHit.RETURN_STRAIGHT), null,
                new Phase(0.0F, 0.60F, 0.667F, 0.780F, 0.800F, 0.800F, InteractionHand.MAIN_HAND, fist(body().toolR)),
                new Phase(0.800F, 0.800F, 0.967F, 1.080F, 1.100F, 1.100F, InteractionHand.MAIN_HAND, fist(body().toolL)),
                strike(timing, 1.100F, 1.100F, 1.500F, fist(body().toolR))).untouchable(Untouchable.withSomebodyThereFrom(0.500F))
                .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way)
                .addProperty(ActionAnimationProperty.COORD_SET_TICK, way)
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        });
        // One charge: runs, gathers behind both forearms (shut from 0.40 on), pushes off, and the forearms go out as the
        // window opens. It meets everybody in the way once, and whoever is hit goes along.
        GUARD_CRASH = builder.nextAccessor("biped/skill/divergent_fist_b_guard_ram_charge", clip -> {
            SpecialTiming timing = SpecialTiming.of(SpecialPhases.GUARD_CRASH, 0.900F, 1.000F, CRASH_MISSED, 1.917F, 2.067F);
            return new SpecialAnimation(RUNNING_BLEND, clip, timing, List.of(SpecialHit.CRASH_RAM), null,
                strike(timing, 0.0F, timing.loads(), timing.strikes(), fist(body().handR), fist(body().handL))
                    .addProperty(AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.setter(3.0F)))
                .outOfASprint(charge(SpecialPhases.GUARD_CRASH, 1.1F, timing.strikes(), timing.strikes()))
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        });
        // The arms fly open and he falls forward over his feet until he catches himself.
        GUARD_CRASH_MISS = builder.nextAccessor("biped/skill/divergent_fist_b_guard_ram_charge_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.GUARD_CRASH, 0.880F, 0.900F).movingOn())
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5)));

        // --- Step-in (Itadori) ---
        // Two seconds with the right fist at the waist and the left hand on it. He looks down, winds up with half a step back
        // and bursts forward; he turns with the player until then. The front foot stamps as the fist arrives, and he brakes
        // over it for 0.4 seconds, so the way is measured up to the struck pose: it ends in front of whoever stands there,
        // aimed at or not. The foot is down 0.45 blocks ahead of where the server knows him then.
        FINAL_BLOW = builder.nextAccessor("biped/skill/compact_b_final_blow_impact", clip -> {
            SpecialTiming timing = SpecialTiming.of(SpecialPhases.FINAL_BLOW, 1.860F, 1.920F, 2.120F, 2.520F, 2.860F);
            SpecialAnimation blow = new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.FINAL_BLOW), null,
                strike(timing, 0.0F, timing.loads(), 2.050F, fist(body().toolR)))
                .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, SpecialPaths.stepsBackAndEndsInFront(timing.stands(), 1.20F))
                .addProperty(ActionAnimationProperty.COORD_SET_TICK, SpecialPaths.stepsBackAndEndsInFront(timing.stands(), 1.20F))
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
            return HitSplash.cracksTheFloor(blow.withHyperArmor().givesWayToTheGuard(), 2.100F, 0.45, () -> 1.0, STONE_FOLLOWS);
        });
        // The fist leaves the hip empty, the rear foot catches him in half a step, and he straightens into his stance.
        FINAL_BLOW_FEINT = builder.nextAccessor("biped/skill/compact_b_final_blow_feint", clip -> new FeintAnimation(LEAP_BLEND, 0.300F, clip));
        SLIDE = builder.nextAccessor("biped/skill/compact_b_slide_rush", clip -> slide(clip, null));
        // Back onto the shoulders, and out of them he jumps feet first into the enemy, flies on behind him and lands on his
        // feet: he sinks, pushes himself up and stands. The soles arrive 0.38 seconds after the touch, blend included.
        SLIDE_KICK = builder.nextAccessor("biped/skill/compact_b_slide_kick_kip", clip -> {
            SpecialTiming timing = SpecialTiming.goesOn(SpecialPhases.SLIDE, 0.390F, 1.000F, 1.120F);
            MoveCoordFunctions.MoveCoordSetter way = SpecialPaths.kicksWhomHeTouched(0.330F, 0.74F, 1.5F);
            // The touch and the kick are one blow, so nothing gets in between (the author, Dec 25).
            return new SpecialAnimation(0.05F, clip, timing, List.of(SpecialHit.SLIDE_KICK), SpecialAims::strikeTouched,
                strike(timing, 0.0F, 0.0F, 0.310F, foot(body().legR), foot(body().legL))).untouchable(Untouchable.ALL_OF_IT).goesOnWith(GoesOn.SERIES)
                .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD)
                .addProperty(ActionAnimationProperty.COORD_SET_TICK, way)
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 3.2));
        });

        // --- Braced (Todo) ---
        GROUND_BLOW = builder.nextAccessor("biped/skill/planted_b_ground_blow", clip -> groundBlow(clip));
        GROUND_BLOW_MISS = builder.nextAccessor("biped/skill/planted_b_ground_blow_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.GROUND_BLOW, 0.250F, 0.900F).down()));
        // Goes on from the picture in which he is down on his fists: he sinks, steps and tears upward.
        GROUND_WAVE = builder.nextAccessor("biped/skill/planted_b_ground_blow_wave", clip -> {
            SpecialTiming timing = SpecialTiming.of(SpecialPhases.GROUND_WAVE, 0.200F, 0.375F, 0.475F, 0.500F, 0.875F);
            return struck(StruckPicture.UP, new SpecialAnimation(0.0F, clip, timing, List.of(SpecialHit.GROUND_BLOW), SpecialAims::tearOutTheWave,
                strike(timing, 0.0F, 0.0F, 0.375F, fist(body().toolR), fist(body().toolL))).untouchable(Untouchable.ALL_OF_IT))
                .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD)
                .addProperty(ActionAnimationProperty.COORD_SET_TICK, null);
        });
        DROPKICK = builder.nextAccessor("biped/skill/planted_b_dropkick_drive", clip -> dropkick(clip, null));
        ELBOW_DROP = builder.nextAccessor(ELBOW_DROP_FILE, clip -> elbowDrop(clip, BLEND, 0.0F));
        ELBOW_DROP_MISS = builder.nextAccessor("biped/skill/planted_b_air_drop_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.ELBOW_DROP, 0.100F, 0.750F).down()));

        // --- Folding (Mahito) ---
        // In these the leg that hits stands beside or above the body, so that the player sees it from behind.
        // One kick in three clips: after a hit that landed, and with a wind-up for a press from standing or out of a
        // run (CHASE_RUN, further down). The numbers in the last line: when the heel arrives, and how far he is from
        // the enemy's middle then.
        CHASE_START = builder.nextAccessor("biped/skill/chase_b_forward_start", clip ->
            leap(clip, SpecialHit.CHASE_START, startsTheChase(SpecialPhases.CHASE_START, 0.650F, 0.983F, 1.043F), 0.40F, 0.727F,
                SpecialPaths.leapsUpTo(0.760F, 1.05F), foot(body().legR)));
        CHASE_FORWARD = builder.nextAccessor("biped/skill/chase_b_forward", clip ->
            leap(clip, SpecialHit.CHASE_FORWARD, SpecialTiming.of(SpecialPhases.CHASE_LEAP, 0.100F, 0.317F, FORWARD_KICKED, 0.600F, 0.650F), 0.10F, 0.367F,
                SpecialPaths.fittedTo(0.400F, 1.05F, SorceryConfig::chaseCatchUp), foot(body().legR)));
        // These two are drawn for an enemy who stands right there. After another leap he has been pushed
        // away, so they travel up to him. The one forward does it too: it follows the leap off the enemy.
        CHASE_UP = builder.nextAccessor("biped/skill/chase_b_up", clip ->
            struck(StruckPicture.UP, leap(clip, SpecialHit.CHASE_UP, SpecialTiming.of(SpecialPhases.CHASE_LEAP, 0.100F, 0.190F, UP_KICKED, 0.675F, 0.755F), 0.10F, 0.240F,
                SpecialPaths.fittedTo(0.280F, 0.80F, SorceryConfig::chaseCatchUp), foot(body().legR))));
        CHASE_DOWN = builder.nextAccessor("biped/skill/chase_b_down", clip ->
            struck(StruckPicture.DOWN, leap(clip, SpecialHit.CHASE_DOWN, SpecialTiming.of(SpecialPhases.CHASE_DOWN, 0.111F, 0.520F, DOWN_KICKED, 0.684F, 0.784F), 0.10F, 0.520F,
                SpecialPaths.fittedTo(0.520F, 0.82F, SorceryConfig::chaseCatchUp), foot(body().legR))));
        // The three with a movement key begin in the first picture of the leap forward.
        CHASE_ROUND_RIGHT = builder.nextAccessor("biped/skill/chase_b_side_kick_right", clip -> round(clip, body().legR, true));
        CHASE_ROUND_LEFT = builder.nextAccessor("biped/skill/chase_b_side_kick_left", clip -> round(clip, body().legL, false));
        // One foot on the enemy, then the other, he crouches on him, and both legs push. Then one backflip carries him
        // away: an attack with a retreat. He lands late, so he is free again while he still rises: with the whole way
        // back a miss would cost more than one of the sweep.
        CHASE_OFF = builder.nextAccessor("biped/skill/chase_b_off", clip ->
            leap(clip, SpecialHit.CHASE_OFF, SpecialTiming.of(SpecialPhases.CHASE_OFF, 0.100F, 0.200F, 0.280F, 0.810F, 0.890F), 0.10F, 0.200F,
                SpecialPaths.fittedTo(0.200F, 0.69F, SorceryConfig::chaseCatchUp), foot(body().legR), foot(body().legL)));
        CHASE_LOW = builder.nextAccessor("biped/skill/chase_b_low_circle", SorcerySpecials::sweep);
        // Begins in the picture the kick ends with, a third of a block up; the game's gravity brings him down.
        CHASE_MISS = builder.nextAccessor("biped/skill/chase_b_forward_miss", clip -> fliesPast(clip, SpecialPhases.CHASE_START));

        // --- Whoever is hit ---
        STAGGERED = builder.nextAccessor(STAGGERED_ID, clip -> staggered(clip));
        THROWN = builder.nextAccessor(THROWN_ID, clip -> thrown(clip));

        // --- Folding, once more ---
        // At the end, so that no id of the clips above has moved.
        // He runs, takes off at 0.480 and keeps that speed in the air. One whole turn over the line of the way, the leg straight ahead at its end. He
        // comes down on the foot that kicked: at 1.127 he still hangs over it as in the first picture of every other leap, and only who stays takes
        // the wide step that catches him.
        CHASE_RUN = builder.nextAccessor("biped/skill/chase_b_forward_far", clip -> leapOutOfARun(clip, null));
        CHASE_FORWARD_MISS = builder.nextAccessor(CHASE_FORWARD_MISS_ID, clip ->
            fliesPast(clip, SpecialPhases.CHASE_LEAP).setResourceLocation(EpicFightSorcery.MOD_ID, CHASE_MISS_FILE));

        // --- Whoever a heavy blow has met ---
        THROWN_AFTER = builder.nextAccessor(THROWN_AFTER_ID, clip -> HeavyImpact.foldsAndWaits(staysAtTheFist(thrown(clip)), HitKind.HEAVY));
        DIES_THROWN = builder.nextAccessor(DIES_THROWN_ID, clip -> HeavyImpact.foldsAndWaits(staysAtTheFist(diesThrown(clip)), HitKind.HEAVY));
        DIES_THROWN_AT_ONCE = builder.nextAccessor(DIES_THROWN_AT_ONCE_ID, clip -> staysAtTheFist(diesThrown(clip)));

        // --- Braced, once more ---
        // Crashes on his hip, is thrown over his heels into a roll over the left shoulder and brakes on a knee and both hands. He is
        // free before he has got up.
        DROPKICK_MISS = builder.nextAccessor("biped/skill/planted_b_dropkick_drive_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.DROPKICK, 1.340F, 1.360F).movingOn())
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5)));

        // --- Folding, a third time ---
        // Down on the foot that kicked, over it with loose arms, and two steps catch him. The game's gravity brings him down.
        CHASE_RUN_MISS = builder.nextAccessor("biped/skill/chase_b_forward_far_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.CHASE_RUN, 0.880F, 0.900F).movingOn())
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5)));

        // --- Step-in, once more ---
        // The sole digs in, he loses more than half of his speed in three ticks, and it throws him over the foot: one roll over the
        // right shoulder, a hand on the floor, a step.
        SLIDE_MISS = builder.nextAccessor("biped/skill/compact_b_slide_rush_roll", clip -> givesTheSprintBack(
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.SLIDE, 1.343F, 1.383F).movingOn())
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 3.2))));

        // --- Folding, the end of the series ---
        // Down on his hands, off the floor from 0.285 to 0.455, and as the front foot stamps the back that was bent like a bow
        // drives the forehead up. It goes on from the picture in which hit 4 is held.
        CHASE_HEADBUTT = builder.nextAccessor("biped/skill/chase_b_headbutt", clip -> HitSplash.cracksTheFloor(
            leap(clip, SpecialHit.CHASE_HEADBUTT, SpecialTiming.of(SpecialPhases.CHASE_HEADBUTT, 0.240F, 0.530F, HEADBUTT_SWUNG, 0.950F, 1.030F), 0.24F, 0.530F,
                SpecialPaths.jumpsAfter(new SpecialPaths.OffTheFloor(0.285F, 0.455F), 0.560F, 0.87F, SorceryConfig::chaseCatchUp),
                JointColliderPair.of(body().head, HEAD)),
            0.460F, 0.2, SorceryConfig.SPECIAL_HEADBUTT_CRACK::get, STONE_FOLLOWS_THE_HEAD));
        CHASE_HEADBUTT_MISS = builder.nextAccessor("biped/skill/chase_b_headbutt_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.CHASE_HEADBUTT, 0.980F, 1.000F).movingOn())
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5)));
        // --- Folding, in the air ---
        // A hop up out of any height with one tight roll, head first; then he hangs there like a frog, knees wide and arms up, and
        // drops ({@link StompPath}). The floor breaks and the enemy is hit in one moment. He can aim until the roll is over.
        CHASE_STOMP = builder.nextAccessor("biped/skill/chase_b_air_stomp", clip -> {
            AnimationEvent.E0 asFastAsHeWas = (patch, self, params) -> StompPath.begins(patch, self);
            SpecialTiming timing = SpecialTiming.of(SpecialPhases.CHASE_STOMP, 0.499F, STOMP_LANDS, STOMP_LANDED, 1.040F, 1.120F).down();
            return struck(StruckPicture.DOWN, new SpecialAnimation(LEAP_BLEND, clip, timing, List.of(SpecialHit.CHASE_STOMP), SpecialAims::stomp,
                SpecialPaths.waitsForTheFloor(STOMP_WAITS, STOMP_LANDS), strike(timing, 0.0F, 0.454F, STOMP_LANDS, fist(body().toolR), fist(body().toolL))))
                .movedBy(StompPath::goes, STOMP_LANDED)
                .addEvents(StaticAnimationProperty.ON_BEGIN_EVENTS, AnimationEvent.SimpleEvent.create(asFastAsHeWas, AnimationEvent.Side.LOCAL_CLIENT));
        });
        CHASE_STOMP_MISS = builder.nextAccessor("biped/skill/chase_b_ground_stomp_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.CHASE_STOMP, 1.130F, 1.150F).down().movingOn()));
        // --- Folding, out of the air ---
        CHASE_STORM = builder.nextAccessor("biped/skill/chase_b_storm", clip ->
            storm(clip, SpecialTiming.of(SpecialPhases.CHASE_STORM, 0.150F, 0.240F, 1.612F, 1.672F, 1.922F), 0.0F, 0.0F));
        CHASE_STORM_MISS = builder.nextAccessor("biped/skill/chase_b_storm_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.CHASE_STORM, 0.860F, 0.900F).down().movingOn())
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 4.0)));
        BOUNCED = builder.nextAccessor("biped/skill/bounced_off_the_floor", clip -> staysAtTheFist(bounced(clip)));
        // --- Folding, off the enemy and back at him ---
        STAGGERED_NEAR = builder.nextAccessor(STAGGERED_NEAR_ID, clip -> staysAtTheFist(staggered(clip)));
        CHASE_OFF_FAR = builder.nextAccessor("biped/skill/chase_b_off_far", clip ->
            leap(clip, SpecialHit.CHASE_OFF, SpecialTiming.of(SpecialPhases.CHASE_OFF, 0.100F, 0.200F, 0.280F, 0.860F, 0.940F), 0.10F, 0.200F,
                SpecialPaths.fittedTo(0.200F, 0.69F, SorceryConfig::chaseCatchUp), foot(body().legR), foot(body().legL)));
        CHASE_RUSH = builder.nextAccessor("biped/skill/chase_b_rush", SorcerySpecials::rush);
        CHASE_RUSH_MISS = builder.nextAccessor("biped/skill/chase_b_rush_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.CHASE_RUSH, 1.800F, 1.850F).movingOn())
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5)));
        CHASE_STORM_HOP = builder.nextAccessor("biped/skill/chase_b_storm_hop", clip ->
            storm(clip, SpecialTiming.of(SpecialPhases.CHASE_STORM_HOP, STORM_HOP_LEAVES, 0.390F, 1.762F, 1.822F, 2.072F), STORM_HOP_TAKES, STORM_HOP_LEAVES));
        // --- Braced, a third time ---
        DROPKICK_CHASE = builder.nextAccessor("biped/skill/planted_b_dropkick_chase", SorcerySpecials::runsAfter);
        DROPKICK_CHASE_MISS = builder.nextAccessor(DROPKICK_CHASE_MISS_ID, clip ->
            hammerMissed(clip, SpecialPhases.DROPKICK_CHASE).setResourceLocation(EpicFightSorcery.MOD_ID, HAMMER_MISS_FILE));
        // Out of the pose of the last hit. That hit has thrown the enemy back, and a short heavy leap takes Todo after him.
        HAMMER = builder.nextAccessor("biped/skill/planted_b_sledge", clip -> {
            float topOfTheSwing = 0.455F;
            return hammer(clip, BLEND, SpecialPhases.HAMMER, SpecialHit.HAMMER, topOfTheSwing, topOfTheSwing, 0.0F,
                SpecialPaths.jumpsAfter(new SpecialPaths.OffTheFloor(0.200F, 0.500F), 0.600F, HAMMER_STAND_OFF, SorceryConfig::hammerCatchUp));
        });
        HAMMER_MISS = builder.nextAccessor(HAMMER_MISS_FILE, clip -> hammerMissed(clip, SpecialPhases.HAMMER));
        // --- Braced, after a hit ---
        // Winds up the other way, and from 0.15 to 0.355 the right foot is in the air: the step goes in between the enemy's feet,
        // further when the hit has pushed him away. The shoulder arrives with the foot.
        SHOULDER_SHOVE = builder.nextAccessor("biped/skill/planted_b_shove", clip -> {
            SpecialTiming timing = SpecialTiming.of(SpecialPhases.SHOULDER_SHOVE, 0.150F, 0.335F, SHOVE_THROUGH, 0.620F, 1.050F);
            MoveCoordFunctions.MoveCoordSetter way = SpecialPaths.jumpsAfter(new SpecialPaths.OffTheFloor(0.150F, 0.355F), 0.370F, 0.95F,
                SorceryConfig::followUpCatchUp);
            return new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.SHOULDER_SHOVE), null,
                strike(timing, 0.0F, timing.loads(), 0.355F, JointColliderPair.of(body().armR, SHOULDER)))
                .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way)
                .addProperty(ActionAnimationProperty.COORD_SET_TICK, way)
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        });
        SHOULDER_SHOVE_MISS = builder.nextAccessor("biped/skill/planted_b_shove_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.SHOULDER_SHOVE, 0.880F, 0.900F).movingOn())
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5)));
        SIDE_SWEEP_RIGHT = builder.nextAccessor("biped/skill/planted_b_clear_r", clip -> sweepsOneSide(clip, false));
        SIDE_SWEEP_LEFT = builder.nextAccessor("biped/skill/planted_b_clear_l", clip -> sweepsOneSide(clip, true));
        SIDE_SWEEP_RIGHT_MISS = builder.nextAccessor("biped/skill/planted_b_clear_r_miss", clip -> dragsHimRound(clip, false));
        SIDE_SWEEP_LEFT_MISS = builder.nextAccessor("biped/skill/planted_b_clear_l_miss", clip -> dragsHimRound(clip, true));
        BRACE = builder.nextAccessor("biped/skill/planted_b_brace", clip -> new BraceAnimation(BLEND, clip, 0.260F, 1.200F, 1.450F));
        // The first picture is the blow that meets him: half a block back on both feet, then the front foot steps in.
        BRACE_ANSWER_STRIKE = builder.nextAccessor("biped/skill/planted_b_brace_answer", clip -> {
            SpecialTiming timing = SpecialTiming.of(SpecialPhases.BRACE_ANSWER, 0.430F, 0.690F, ANSWERED, 0.850F, 1.150F);
            MoveCoordFunctions.MoveCoordSetter way = SpecialPaths.slidesBackAndStepsIn(new SpecialPaths.OffTheFloor(0.430F, 0.690F), 0.700F, 1.10F,
                SorceryConfig::followUpCatchUp);
            return new SpecialAnimation(STRUCK_BLEND, clip, timing, List.of(SpecialHit.BRACE_ANSWER), null,
                strike(timing, 0.0F, 0.0F, timing.strikes(), fist(body().toolR))).untouchable(Untouchable.ALL_OF_IT)
                .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way)
                .addProperty(ActionAnimationProperty.COORD_SET_TICK, way)
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        });
        BRACE_ANSWER_MISS = builder.nextAccessor("biped/skill/planted_b_brace_answer_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.BRACE_ANSWER, 1.000F, 1.090F).movingOn())
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5)));
        // --- Folding, clumsy after a miss ---
        // Each goes on from the picture in which the attack is over. Out of the leaps up and down the game's gravity brings him down.
        CHASE_UP_MISS = builder.nextAccessor("biped/skill/chase_b_up_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.CHASE_LEAP, 0.945F, 0.965F)));
        CHASE_DOWN_MISS = builder.nextAccessor("biped/skill/chase_b_down_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.CHASE_DOWN, 0.780F, 0.826F).down()));
        CHASE_ROUND_RIGHT_MISS = builder.nextAccessor("biped/skill/chase_b_side_kick_right_miss", clip -> isPulledRound(clip, true));
        CHASE_ROUND_LEFT_MISS = builder.nextAccessor("biped/skill/chase_b_side_kick_left_miss", clip -> isPulledRound(clip, false));
        CHASE_LOW_MISS = builder.nextAccessor("biped/skill/chase_b_low_circle_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.CHASE_LOW, 0.960F, 0.980F).down()));
        // --- Folding, standing ---
        CHASE_TOP = builder.nextAccessor("biped/skill/chase_b_spinning_top", SorcerySpecials::top);
        CHASE_TOP_MISS = builder.nextAccessor("biped/skill/chase_b_spinning_top_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.CHASE_TOP, 1.320F, 1.360F).down().movingOn())
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5)));
        // --- Step-in, to the side ---
        cartwheelRight = cartwheel(builder, "biped/skill/compact_b_side_right", false);
        cartwheelLeft = cartwheel(builder, "biped/skill/compact_b_side_left", true);
        KICKED_OVER_RIGHT = builder.nextAccessor("biped/skill/kicked_over_right", clip -> kickedOver(clip));
        KICKED_OVER_LEFT = builder.nextAccessor("biped/skill/kicked_over_left", clip -> kickedOver(clip));
        // --- Braced in the air ---
        ELBOW_DROP_SHORT = builder.nextAccessor(ELBOW_DROP_SHORT_ID, clip ->
            elbowDrop(clip, LEAP_BLEND, 0.130F).setResourceLocation(EpicFightSorcery.MOD_ID, ELBOW_DROP_FILE));
        // The somersault ends in the very picture this one begins with.
        ELBOW_DROP_TURNED = builder.nextAccessor(ELBOW_DROP_TURNED_ID, clip ->
            elbowDrop(clip, 0.05F, 0.230F).setResourceLocation(EpicFightSorcery.MOD_ID, ELBOW_DROP_FILE));
        // Its last picture waits for the drop, which comes from the server.
        ELBOW_STOMP = builder.nextAccessor("biped/skill/planted_b_air_stomp", clip -> {
            SpecialTiming timing = SpecialTiming.goesOn(SpecialPhases.ELBOW_DROP, AirDrop.SINKS_WITH_HIM, 1.735F, 1.760F).down();
            return struck(StruckPicture.at(AirDrop.SINKS_WITH_HIM), new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.ELBOW_STOMP), AirDrop::stomps,
                strike(timing, 0.0F, 0.0F, AirDrop.STANDS_ON_HIM, foot(body().legR), foot(body().legL))).untouchable(Untouchable.UNTIL_THE_NEXT_CLIP))
                .movedBy((self, patch, sheet, before, now) -> AirDrop.jumpsOnHim(self, patch, before, now), timing.next() + 1.0F);
        });
        PRESSED_DOWN = builder.nextAccessor("biped/skill/planted_b_air_stomp_target", clip -> {
            LongHitAnimation pressed = new LongHitAnimation(BLEND, clip, Armatures.BIPED);
            pressed.addProperty(ActionAnimationProperty.COORD_GET, (self, patch, sheet, before, now) -> new Vec3f());
            return pressed;
        });
        // --- Step-in, with "sneak" held ---
        COUNTER_STANCES = List.of(builder.nextAccessor("biped/skill/compact_b_counter_stance", SorcerySpecials::stance),
            builder.nextAccessor("biped/skill/compact_b_counter_stance_brim", SorcerySpecials::stance),
            builder.nextAccessor("biped/skill/compact_b_counter_stance_point", SorcerySpecials::stance),
            builder.nextAccessor("biped/skill/compact_b_counter_stance_frame", SorcerySpecials::stance),
            builder.nextAccessor("biped/skill/compact_b_counter_stance_side", SorcerySpecials::stance),
            builder.nextAccessor("biped/skill/compact_b_counter_stance_lean", SorcerySpecials::stance));
        COUNTER_ANSWER = builder.nextAccessor("biped/skill/compact_b_counter_barrage", SorcerySpecials::answer);
        // --- Step-in, after the last hit and in the air ---
        RISING_UPPERCUT = builder.nextAccessor("biped/skill/compact_b_rising_uppercut", SorcerySpecials::uppercut);
        RISING_UPPERCUT_MISS = builder.nextAccessor("biped/skill/compact_b_rising_uppercut_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.RISING_UPPERCUT, 1.200F, 1.360F).down().movingOn())
                .addProperty(ActionAnimationProperty.MOVE_VERTICAL, true)
                .addProperty(ActionAnimationProperty.NO_GRAVITY_TIME, TimePairList.create(0.0F, UPPERCUT_LANDS - UPPERCUT_MISSED))
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 4.0)));
        AIR_KICK = builder.nextAccessor("biped/skill/compact_b_airborne_kick", SorcerySpecials::airKick);
        AIR_KICK_MISS = builder.nextAccessor("biped/skill/compact_b_airborne_kick_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.AIR_KICK, 0.740F, 0.990F).down().movingOn(),
                SpecialPaths.waitsForTheFloor(AIR_KICK_WAITS - AIR_KICKED, 0.790F - AIR_KICKED))
                .addProperty(ActionAnimationProperty.MOVE_VERTICAL, false)
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 4.0)));
        BENT_OVER = builder.nextAccessor(BENT_OVER_FILE, clip -> bounced(clip));
        // --- Plain style, once more ---
        // One long bound: off the rear foot at 0.47, a stamp with the front one at 0.80. With one step he is down at 0.47.
        TWO_HAND_PUSH = builder.nextAccessor("biped/skill/divergent_fist_b_push", clip ->
            push(clip, SpecialTiming.of(SpecialPhases.TWO_HAND_PUSH, 0.260F, 0.833F, PUSHED, 0.950F, 1.350F), 0.600F, SpecialPaths.endsInFront(0.900F, 1.10F)));
        TWO_HAND_PUSH_NEAR = builder.nextAccessor("biped/skill/divergent_fist_b_push_near", clip ->
            push(clip, SpecialTiming.of(SpecialPhases.TWO_HAND_PUSH, 0.260F, 0.500F, PUSHED_NEAR, 0.617F, 1.017F), 0.290F,
                SpecialPaths.jumpsAfter(new SpecialPaths.OffTheFloor(0.290F, 0.450F), 0.567F, 1.10F, () -> ONE_STEP_FURTHER)));
        TWO_HAND_PUSH_MISS = builder.nextAccessor("biped/skill/divergent_fist_b_push_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.TWO_HAND_PUSH, 0.900F, 0.950F)));
        FLYING_KICK = builder.nextAccessor("biped/skill/divergent_fist_b_turn_kick", clip -> flyingKick(clip, null));
        FLYING_KICK_MISS = builder.nextAccessor("biped/skill/divergent_fist_b_turn_kick_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.FLYING_KICK, 1.181F, 1.433F)));
        AXE_KICK = builder.nextAccessor("biped/skill/divergent_fist_b_axe_kick", SorcerySpecials::axeKick);
        AXE_KICK_MISS = builder.nextAccessor("biped/skill/divergent_fist_b_axe_kick_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.AXE_KICK, 0.830F, 0.900F)));
        backKickRight = backKick(builder, "biped/skill/divergent_fist_b_back_kick_r", false);
        backKickLeft = backKick(builder, "biped/skill/divergent_fist_b_back_kick_l", true);
        // --- Whoever a blow from below has met ---
        THROWN_UP = builder.nextAccessor(THROWN_UP_ID, clip ->
            HeavyImpact.throwsTheHeadBack(HeavyImpact.foldsAndWaits(staysAtTheFist(thrown(clip)), HitKind.SPECIAL)));
        DIES_THROWN_UP = builder.nextAccessor(DIES_THROWN_UP_ID, clip ->
            HeavyImpact.throwsTheHeadBack(HeavyImpact.foldsAndWaits(staysAtTheFist(diesThrown(clip)), HitKind.SPECIAL)));
        THROWN_LAST = builder.nextAccessor(THROWN_LAST_ID, clip -> HeavyImpact.foldsAndWaits(staysAtTheFist(thrown(clip)), HitKind.HEAVIEST));
        DIES_THROWN_LAST = builder.nextAccessor(DIES_THROWN_LAST_ID, clip -> HeavyImpact.foldsAndWaits(staysAtTheFist(diesThrown(clip)), HitKind.HEAVIEST));
        // --- Step-in, to the side ---
        liverRight = liverBlow(builder, "biped/skill/compact_b_liver_right", false);
        liverLeft = liverBlow(builder, "biped/skill/compact_b_liver_left", true);
        FOLDED_OVER_THE_HOOK = builder.nextAccessor(FOLDED_ID, clip -> new WhipAnimation(clip, GIVES_WAY_UNTIL).slowerInALongStun()
            .waitsFolded(OVER_THE_FIST, HitKind.SPECIAL).setResourceLocation(EpicFightSorcery.MOD_ID, BENT_OVER_FILE));
        DIES_FOLDED = builder.nextAccessor(DIES_FOLDED_ID, clip -> HeavyImpact.foldsAndWaits(staysAtTheFist(diesThrown(clip)), HitKind.SPECIAL));
        // --- Step-in, between two hits ---
        KNEE_UP = builder.nextAccessor("biped/skill/compact_b_knee_up", clip -> {
            SpecialTiming timing = SpecialTiming.of(SpecialPhases.KNEE_UP, 0.115F, 0.275F, KNEED, 0.570F, 0.860F);
            return stopsAtEdges(struck(StruckPicture.at(KNEE_HIGHEST), new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.KNEE_UP), SpecialAims::strikeTheOneInFront,
                strike(timing, 0.0F, 0.0F, timing.strikes(), foot(body().legR)))),
                SpecialPaths.jumpsAfter(new SpecialPaths.OffTheFloor(0.020F, 0.170F), KNEE_HIGHEST, KNEES_FROM, () -> HOOK_FURTHER));
        });
        kneeMiss = builder.nextAccessor("biped/skill/compact_b_knee_up_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.KNEE_UP, 0.780F, 0.860F).movingOn())
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5)));
        REELS_FROM_THE_KNEE = builder.nextAccessor(REELS_ID, clip -> HeavyImpact.throwsTheHeadBack(new WhipAnimation(clip, 0.0F).slowerInALongStun()
            .waitsFolded(OVER_THE_FIST, HitKind.SPECIAL)
            .setResourceLocation(Animations.BIPED_HIT_LONG.registryName().getNamespace(), Animations.BIPED_HIT_LONG.registryName().getPath())));
        // --- Whoever is kicked in the back ---
        KICKED_IN_THE_BACK = builder.nextAccessor("biped/skill/kicked_in_the_back", clip -> bounced(clip));
        KICKED_IN_THE_BACK_LONG = builder.nextAccessor("biped/skill/kicked_in_the_back_long", clip -> bounced(clip));

        // --- Out of a run with somebody near ---
        // Up to 3.2 blocks a foot stands from the first picture on; from there on he comes down on it out of one bound.
        NEAR.clear();
        near(SpecialPhases.FLYING_KICK, 6.5F, builder.nextAccessor("biped/skill/divergent_fist_b_turn_kick_nearer", clip -> flyingKick(clip, new RunUp.Brakes(0.0F, 0.733F))),
            builder.nextAccessor("biped/skill/divergent_fist_b_turn_kick_near", clip -> flyingKick(clip, new RunUp.Brakes(0.270F, 0.733F))));
        near(SpecialPhases.SLIDE, 5.5F, builder.nextAccessor("biped/skill/compact_b_slide_rush_nearer", clip -> slide(clip, new RunUp.Brakes(0.0F, 0.530F))),
            builder.nextAccessor("biped/skill/compact_b_slide_rush_near", clip -> slide(clip, new RunUp.Brakes(0.190F, 0.530F))));
        near(SpecialPhases.DROPKICK, 6.5F, builder.nextAccessor("biped/skill/planted_b_dropkick_drive_nearer", clip -> dropkick(clip, new RunUp.Brakes(0.0F, 0.955F))),
            builder.nextAccessor("biped/skill/planted_b_dropkick_drive_near", clip -> dropkick(clip, new RunUp.Brakes(0.340F, 0.955F))));
        near(SpecialPhases.CHASE_RUN, 5.4F, builder.nextAccessor("biped/skill/chase_b_forward_far_nearer", clip -> leapOutOfARun(clip, new RunUp.Brakes(0.0F, 0.480F))),
            builder.nextAccessor("biped/skill/chase_b_forward_far_near", clip -> leapOutOfARun(clip, new RunUp.Brakes(0.170F, 0.480F))));

        // --- Folding, the headbutt that kills ---
        CHASE_HEADBUTT_KILL = builder.nextAccessor("biped/skill/chase_b_headbutt_kill", clip -> {
            // He stands open on his hands, and the next move may come. From there he shoves himself off and stands up.
            float open = 0.460F;
            PhaseClock.Moments drawn = new PhaseClock.Moments(PhaseClock.Start.AT_ONCE, 0.0F, 0.0F, 0.0F, open, 1.000F);
            MissAnimation down = new MissAnimation(clip, open, false, patch -> {
                float endlag = SorceryConfig.specialLengths(SpecialPhases.CHASE_HEADBUTT).endlagHit();
                return new PhaseClock(drawn, new PhaseClock.Lengths(0.0F, 0.0F, endlag, endlag, endlag), BlowOutcome.HIT, SorceryConfig.STYLE_HIT_PAUSE_SECONDS.get().floatValue());
            });
            down.addEvents(AnimationEvent.InTimeEvent.create(HEADBUTT_HITS_THE_FLOOR, (AnimationEvent.E0) (patch, self, params) -> {
                if (patch instanceof ServerPlayerPatch player) {
                    DrivenDown.meetsTheFloor(player);
                }
            }, AnimationEvent.Side.SERVER));
            return down.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        });
        DRIVEN_INTO_THE_FLOOR = builder.nextAccessor("biped/skill/driven_into_the_floor", clip ->
            HeavyImpact.foldsFirst(staysAtTheFist(dies(new LongHitAnimation(BLEND, clip, Armatures.BIPED))), HANGS_AT_THE_BROW, SpecialHit.CHASE_HEADBUTT));

        // --- Whoever a flying body has met ---
        KNOCKED_OVER = builder.nextAccessor(KNOCKED_OVER_ID, clip -> staysAtTheFist(thrown(clip)));

        // --- Braced, out of a jump ---
        AIR_LARIAT = builder.nextAccessor("biped/skill/planted_b_air_lariat", SorcerySpecials::lariat);
        AIR_LARIAT_MISS = builder.nextAccessor("biped/skill/planted_b_air_lariat_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.AIR_LARIAT, 0.940F, 0.980F).down()));
        FLIPPED = builder.nextAccessor(FLIPPED_FILE, clip -> turnsOverTheArm(new KnockdownAnimation(BLEND, clip, Armatures.BIPED)));
        // The game takes the dead one away before the clip has him sit up again.
        DIES_FLIPPED = builder.nextAccessor(DIES_FLIPPED_ID, clip ->
            turnsOverTheArm(dies(new LongHitAnimation(BLEND, clip, Armatures.BIPED).setResourceLocation(EpicFightSorcery.MOD_ID, FLIPPED_FILE))));
    }

    /**
     * He flies stretched behind his right arm, lands heavily on one foot, and one big step catches him. Where he is in the air is worked out by
     * code ({@link Lariat#flies}); until he throws himself forward he can still aim.
     */
    private static SpecialAnimation lariat(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.AIR_LARIAT, LariatRules.THROWS, LariatRules.STRIKES, LariatRules.LANDS, 0.700F, 0.850F);
        SpecialAnimation lariat = struck(StruckPicture.at(NECK_ON_THE_ARM), new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.AIR_LARIAT),
            Lariat::takesThemByTheNeck, Lariat.WAITS, strike(timing, 0.0F, timing.loads(), timing.strikes(), fist(body().toolR))
                .addProperty(AttackPhaseProperty.SWING_SOUND, SorcerySounds.SWING_MASSIVE_SWEEP.get())))
            .movedBy(Lariat::flies, LariatRules.LANDS + 0.01F);
        // What is left of the jump would come on top of his way. Once he is down the game's gravity holds him on the floor.
        lariat.addProperty(ActionAnimationProperty.STOP_MOVEMENT, true);
        lariat.addProperty(ActionAnimationProperty.REMOVE_DELTA_MOVEMENT, false);
        return lariat;
    }

    /** Over the arm and onto the back; only the push moves him, the way Todo flies. */
    private static <A extends LongHitAnimation> A turnsOverTheArm(A fall) {
        fall.addProperty(ActionAnimationProperty.REMOVE_DELTA_MOVEMENT, false);
        fall.addProperty(ActionAnimationProperty.STOP_MOVEMENT, false);
        return HeavyImpact.foldsFirst(staysAtTheFist(fall), HANGS_OVER_THE_ARM, SpecialHit.AIR_LARIAT);
    }

    /** The two drawings of a run-up for somebody near. */
    private static void near(SpecialPhases phases, float upTo, AnimationAccessor<SpecialAnimation> onOneFoot, AnimationAccessor<SpecialAnimation> outOfABound) {
        NEAR.add(new Near(phases, ONE_FOOT_STANDS, onOneFoot));
        NEAR.add(new Near(phases, upTo, outOfABound));
    }

    private static SpecialAnimation leapOutOfARun(AnimationAccessor<SpecialAnimation> clip, @Nullable RunUp.Brakes brakes) {
        RunUp run = charge(SpecialPhases.CHASE_RUN, 1.05F, 0.480F, 0.760F).lookingAside(LEAP_MEETS_BESIDE).braking(brakes);
        return leap(clip, SpecialHit.CHASE_START, startsTheChase(SpecialPhases.CHASE_RUN, 0.400F, 1.327F, 1.600F), 0.40F, 0.727F, run.way(), foot(body().legR),
            JointColliderPair.of(body().rootJoint, BEHIND_THE_FOOT)).outOfASprint(run).goesOnWith(GoesOn.LEAP);
    }

    /**
     * He runs, jumps off the right foot at 0.733 and lies in the air with his back up when the left foot goes out at 1.05. It is
     * 0.75 blocks ahead of him then, on one line with his body and the enemy.
     */
    private static SpecialAnimation flyingKick(AnimationAccessor<SpecialAnimation> clip, @Nullable RunUp.Brakes brakes) {
        float jumps = 0.733F;
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.FLYING_KICK, jumps, jumps, FLYING_KICKED, 1.720F, 2.150F);
        return new SpecialAnimation(RUNNING_BLEND, clip, timing, List.of(SpecialHit.FLYING_KICK), null,
            strike(timing, 0.0F, jumps, 1.050F, JointColliderPair.of(body().legL, WIDE_FOOT)))
            .outOfASprint(charge(SpecialPhases.FLYING_KICK, 1.10F, jumps, 1.080F).braking(brakes))
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
    }

    /**
     * He falls as the game lets him fall, and in the fall he goes up to one block further than drawn, so that an enemy stands under
     * his heel. The leg waits beside his head until the floor is near: the heel meets it at the clip's own moment.
     */
    private static SpecialAnimation axeKick(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.AXE_KICK, AXE_WAITS, AXE_LANDS - 0.017F, AXE_KICKED, 0.750F, 1.250F).down();
        MoveCoordFunctions.MoveCoordSetter way = SpecialPaths.jumpsAfter(new SpecialPaths.OffTheFloor(0.050F, AXE_WAITS), AXE_LANDS, 0.90F, () -> LEAPS_FURTHER);
        return struck(StruckPicture.DOWN, new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.AXE_KICK), SpecialAims::axeKick,
            SpecialPaths.waitsForTheFall(AXE_WAITS, AXE_LANDS), strike(timing, 0.0F, AXE_WAITS, AXE_LANDS, foot(body().legR))))
            .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, way)
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 4.0));
    }

    /**
     * Sinks onto the rear foot with both palms at his ribs, and as the front foot stamps the whole body goes through them.
     *
     * @param commits from here on the player cannot turn any more
     */
    private static SpecialAnimation push(AnimationAccessor<SpecialAnimation> clip, SpecialTiming timing, float commits, MoveCoordFunctions.MoveCoordSetter way) {
        return stopsAtEdges(new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.TWO_HAND_PUSH), SpecialAims::pushEverybodyAhead,
            strike(timing, 0.0F, commits, timing.strikes(), fist(body().toolR), fist(body().toolL))), way);
    }

    /**
     * He sinks under the enemy, the legs stretch, the hips turn, and the fist comes last, in the plane between the two all the way. Both
     * stand still while it is at the chin ({@link HeavyImpact}), and his feet are on the floor: he takes off when that is over. Two blocks
     * high and no higher than the ceiling he hangs for the pause after a hit, with the fist up. A dodge or a block may follow there,
     * another blow only when he is down (the author, Dec 25).
     */
    private static SpecialAnimation uppercut(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.RISING_UPPERCUT, 0.205F, 0.275F, UPPERCUT_MISSED, 0.715F, 1.220F).down();
        SpecialAnimation leap = struck(StruckPicture.at(UPPERCUT_ARRIVES), new SpecialAnimation(LEAP_BLEND, clip, timing, List.of(SpecialHit.RISING_UPPERCUT),
            SpecialAims::strikeTheSameAgain, strike(timing, 0.0F, 0.180F, timing.strikes(), fist(body().toolR))));
        leap.addProperty(ActionAnimationProperty.NO_GRAVITY_TIME, TimePairList.create(0.0F, UPPERCUT_LANDS));
        leap.givesNoPunchUntil(UPPERCUT_LANDS);
        return offTheFloor(leap, SpecialPaths.asHighAs(SpecialPaths.fittedTo(UPPERCUT_ARRIVES, 0.78F, () -> LEAPS_FURTHER),
            UPPERCUT_DRAWN_HEIGHT, SorceryConfig.SPECIAL_UPPERCUT_HEIGHT::get), 4.0);
    }

    /**
     * The right leg swings from far behind to the left, trunk and arms turn against it, and he hangs in the air until it is over. Then the
     * game's gravity brings him down, and the clip waits for the floor. In the wind-up he goes to the place beside the enemy from which
     * it is drawn, whether that one stands on the floor or flies ({@link SpecialPaths#goesAlongWith}).
     */
    private static SpecialAnimation airKick(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.AIR_KICK, 0.200F, 0.300F, 0.420F, 0.930F, 1.300F).down();
        SpecialAnimation kick = struck(StruckPicture.at(AIR_KICK_STRAIGHT), new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.AIR_KICK),
            SpecialAims::strikeTheSameAgain, SpecialPaths.waitsForTheFloor(AIR_KICK_WAITS, AIR_KICK_LANDS),
            strike(timing, 0.0F, 0.100F, timing.strikes(), foot(body().legR))));
        kick.addProperty(ActionAnimationProperty.NO_GRAVITY_TIME, TimePairList.create(0.0F, AIR_KICK_HANGS));
        return offTheFloor(kick, SpecialPaths.goesAlongWith(List.of(new SpecialPaths.Beside(AIR_KICK_ARRIVES, 1.20F, 0.30F)), 0.0F,
            () -> LEAPS_FURTHER, AIR_KICK_ARRIVES), 4.0);
    }

    /**
     * Todo's two hands from above, into the floor: the end of his series, and of the run after a dropkick.
     *
     * @param loads   up to here the wind-up may be shown slowly
     * @param commits from here on the player cannot turn any more
     * @param later   by so much every picture of the blow comes later than in {@link #HAMMER}
     * @param way     how he gets to the enemy
     */
    private static SpecialAnimation hammer(AnimationAccessor<SpecialAnimation> clip, float blend, SpecialPhases phases, SpecialHit hit, float loads,
                                           float commits, float later, MoveCoordFunctions.MoveCoordSetter way) {
        SpecialTiming timing = SpecialTiming.of(phases, loads, 0.530F + later, HAMMER_STRUCK + later, 0.660F + later, 1.100F + later);
        SpecialAnimation blow = struck(StruckPicture.DOWN, new SpecialAnimation(blend, clip, timing, List.of(hit), SpecialAims::hammer,
            strike(timing, 0.0F, commits, 0.550F + later, fist(body().toolR), fist(body().toolL))));
        blow.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, way)
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.0));
        return blow;
    }

    /** Todo's two hands have met nobody: the floor throws them over his head, and he stumbles a step on. */
    private static MissAnimation hammerMissed(AnimationAccessor<MissAnimation> clip, SpecialPhases phases) {
        MissAnimation missed = new MissAnimation(clip, SpecialTiming.missed(phases, 0.880F, 0.900F).movingOn());
        missed.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return missed;
    }

    /**
     * Todo runs after whoever staggers from his broken block. The steps are made longer or shorter so that he is in front of him
     * when both hands come down. He turns with the enemy and not with the player ({@code special/RunsAfter}).
     */
    private static SpecialAnimation runsAfter(AnimationAccessor<SpecialAnimation> clip) {
        // The blend only counts when he leaves out the push for the long bound.
        SpecialAnimation run = hammer(clip, RUNNING_BLEND, SpecialPhases.DROPKICK_CHASE, SpecialHit.DROPKICK_CHASE, 0.530F + CHASE_TAKES_LONGER, 0.0F,
            CHASE_TAKES_LONGER, SpecialPaths.runsUpTo(0.960F, HAMMER_STAND_OFF)).untouchable(Untouchable.ALL_OF_IT);
        run.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD);
        return run;
    }

    /** He stands ready from 0.12 to 1.25 and lets the arms sink after that. All stances share these times. */
    private static StanceAnimation stance(AnimationAccessor<StanceAnimation> clip) {
        StanceAnimation stance = new StanceAnimation(BLEND, clip,
            SpecialTiming.of(SpecialPhases.COUNTER_STANCE, 0.120F, 0.120F, 1.250F, 1.300F, 1.700F).movingOn());
        stance.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return stance;
    }

    /**
     * His head leaves the line of the blow, and the left fist is there. Then he steps in and punches with both hands in turn, and after
     * one breath the whole body goes through the right fist. All blows meet whoever struck, and he stays in front of him; whoever stands beside that one
     * gets the punches and the last blow too.
     */
    private static SpecialAnimation answer(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.COUNTER_ANSWER, 0.200F, 0.220F, ANSWER_CLOSES, 2.160F, 2.900F);
        List<SpecialHit> hits = new ArrayList<>(List.of(SpecialHit.COUNTER_HOOK));
        List<Phase> strikes = new ArrayList<>();
        float begins = (ANSWER_HOOK + ANSWER_PUNCHES[0]) / 2.0F;
        strikes.add(new Phase(0.0F, 0.0F, ANSWER_HOOK - ANSWER_WINDOW, ANSWER_HOOK + ANSWER_WINDOW, begins, begins, InteractionHand.MAIN_HAND, fist(body().toolL)));
        for (int punch = 0; punch < ANSWER_PUNCHES.length; punch++) {
            float at = ANSWER_PUNCHES[punch];
            float ends = punch + 1 < ANSWER_PUNCHES.length ? (at + ANSWER_PUNCHES[punch + 1]) / 2.0F : at + ANSWER_WINDOW;
            // The fast ones follow each other within little more than a tick, so their windows touch and none is ever skipped.
            strikes.add(new Phase(begins, begins, Math.max(begins, at - ANSWER_WINDOW), Math.min(ends - A_HAIR, at + ANSWER_WINDOW), ends, ends,
                InteractionHand.MAIN_HAND, fist(punch % 2 == 0 ? body().toolR : body().toolL)));
            hits.add(SpecialHit.COUNTER_PUNCH);
            begins = ends;
        }
        strikes.add(strike(timing, begins, begins, ANSWER_LAST - ANSWER_WINDOW, fist(body().toolR)));
        hits.add(SpecialHit.COUNTER_LAST);
        MoveCoordFunctions.MoveCoordSetter way = SpecialPaths.goesAlongWith(ANSWER_PLACES, 0.100F, () -> ANSWER_CATCHES_UP, ANSWER_LAST);
        return new SpecialAnimation(ANSWER_BLEND, clip, timing, List.copyOf(hits), SpecialAims::answerEverybodyInFront, strikes.toArray(Phase[]::new)).untouchable(Untouchable.ALL_OF_IT)
            .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, way)
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
    }

    private static MissAnimation fliesPast(AnimationAccessor<MissAnimation> clip, SpecialPhases phases) {
        return staggers(clip, SpecialTiming.missed(phases, 0.860F, 0.880F));
    }

    /** An ending in which he loses his balance and catches himself. */
    private static MissAnimation staggers(AnimationAccessor<MissAnimation> clip, SpecialTiming timing) {
        MissAnimation ending = new MissAnimation(clip, timing.movingOn());
        ending.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return ending;
    }

    /** The leap that opens the chase, from standing and out of a run. */
    private static SpecialTiming startsTheChase(SpecialPhases phases, float strikes, float stands, float next) {
        return SpecialTiming.of(phases, 0.400F, strikes, START_KICKED, stands, next);
    }

    /**
     * One charge: a long stride onto the left foot, a second one out of which he throws himself onto the hip, each longer than a step
     * of his run (the author, Dec 26), and he slides on at twice the speed of a sprint. The sole stays at the shin of the first enemy it comes to, wherever on the way he stands, and the kick
     * follows. When he blocks, the slide ends there and he sits for the endlag. With nobody there he brakes and rolls
     * ({@link #SLIDE_MISS}).
     */
    private static SpecialAnimation slide(AnimationAccessor<SpecialAnimation> clip, @Nullable RunUp.Brakes brakes) {
        float opens = 0.800F;
        // The left foot, the last one on the floor, lets go here. In the air he can't turn.
        float letsGo = 0.530F;
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.SLIDE, letsGo, opens, SLIDE_MISSED, 1.550F, 1.700F).down();
        SpecialAnimation slide = new SpecialAnimation(RUNNING_BLEND, clip, timing, List.of(SpecialHit.SLIDE_TOUCH), SpecialAims::touchWhoeverStopsHim,
            // He can still aim while he runs on.
            strike(timing, 0.0F, letsGo, opens, foot(body().legR))) {
            {
                this.stateSpectrumBlueprint.newTimePair(timing.next(), 1.750F).addState(EntityState.MOVEMENT_LOCKED, true);
            }
        };
        slide.outOfASprint(charge(SpecialPhases.SLIDE, SpecialAims.SOLE_REACHES, opens, opens).stayingAtHim().quickening().braking(brakes));
        slide.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtABlock(SpecialPaths.stopsAtEdges(0.0F, 2.5)));
        return givesTheSprintBack(slide);
    }

    /**
     * The player's own client decides whether he sprints, and Epic Fight stops a sprint in every tick in which he may not
     * walk, so it comes back only when the clip is over. If he no longer holds "forward", the game stops it again by itself.
     */
    private static <A extends StaticAnimation> A givesTheSprintBack(A clip) {
        clip.addEvents(StaticAnimationProperty.ON_END_EVENTS, AnimationEvent.SimpleEvent.create(
            (AnimationEvent.E1<Boolean>) (patch, self, params) -> {
                // False when another clip has cut this one off.
                if (params.first()) {
                    patch.getOriginal().setSprinting(true);
                }
            }, AnimationEvent.Side.LOCAL_CLIENT));
        return clip;
    }

    /**
     * Todo's hands, joined into one fist, go up behind his head and down on the floor. The first pictures show
     * whom it is meant for: he turns with the player until he falls into the blow. He goes 0.65 blocks into it, less
     * when somebody stands nearer, because the fists have to come down at the enemy's feet and not behind him.
     */
    private static SpecialAnimation groundBlow(AnimationAccessor<SpecialAnimation> clip) {
        float falls = 0.890F;
        float lands = 1.000F;
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.GROUND_BLOW, falls, lands, GROUND_BLOW_ENDS, 1.210F, 1.700F).down();
        return struck(StruckPicture.DOWN, new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.GROUND_BLOW), SpecialAims::strikeFloor,
            strike(timing, 0.0F, falls, lands, fist(body().toolR), fist(body().toolL))))
            .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, SpecialPaths.endsInFront(lands, 0.90F))
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, SpecialPaths.endsInFront(lands, 0.90F));
    }

    /**
     * The way of a clip drawn as one charge, with the settings of its special. It is played from its first picture on however near the enemy is (the
     * author, Dec 26: "the frames of the run-up must not be skipped"): with less room he only goes less far in the same time.
     *
     * @param takesOff he leaves the floor; the same as {@code arrives} for a move that stays on it
     */
    private static RunUp charge(SpecialPhases phases, float standOff, float takesOff, float arrives) {
        return new RunUp(SorceryConfig::specialRunUpSpeed, () -> SorceryConfig.specialAttackBlocks(phases), phases.defaultAttackBlocks(),
            standOff, takesOff, arrives, List.of());
    }

    /**
     * The one clip of the three that lifts the player: its file has a track of its own for the way ("Coord"),
     * with a hop of one block. He runs, throws all of himself through the enemy and goes on into half a roll over the shoulder, as
     * far as there is a floor, never over an edge. Out of that roll he runs on after an enemy whose block has broken.
     */
    private static SpecialAnimation dropkick(AnimationAccessor<SpecialAnimation> clip, @Nullable RunUp.Brakes brakes) {
        float opens = 1.240F;
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.DROPKICK, 0.940F, 0.940F, DROPKICK_MISSED, 2.360F, 2.680F).down();
        SpecialAnimation kick = new SpecialAnimation(RUNNING_BLEND, clip, timing, List.of(SpecialHit.DROPKICK), null,
            strike(timing, 0.0F, timing.strikes(), opens, foot(body().legR), foot(body().legL))
                .addProperty(AttackPhaseProperty.SWING_SOUND, SorcerySounds.SWING_RUSH.get()));
        kick.addProperty(ActionAnimationProperty.MOVE_VERTICAL, true);
        kick.outOfASprint(charge(SpecialPhases.DROPKICK, 1.05F, 0.955F, opens).keeping(0.85F).braking(brakes));
        kick.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        // The right foot stamps, and he throws himself off it.
        return HitSplash.cracksTheFloor(kick, 0.800F, 0.4, () -> 1.0);
    }

    /**
     * A leap of Mahito's chase. Like the dropkick it lifts the player: the file has a track for the
     * way ("Coord"). When its kick has landed and he is down, he is soon free, so that the next leap can
     * follow.
     *
     * @param commits from here on the player cannot turn any more
     * @param opens   the hit window
     * @param way     fits the way up to the kick to where the enemy is
     */
    private static SpecialAnimation leap(AnimationAccessor<SpecialAnimation> clip, SpecialHit hit, SpecialTiming timing, float commits, float opens,
                                         MoveCoordFunctions.MoveCoordSetter way, JointColliderPair... limbs) {
        return leap(clip, hit, null, timing, commits, opens, way, limbs);
    }

    /** @param aim who is hit; null = whoever the limb touches */
    private static SpecialAnimation leap(AnimationAccessor<SpecialAnimation> clip, SpecialHit hit, @Nullable SpecialAnimation.Aim aim, SpecialTiming timing,
                                         float commits, float opens, MoveCoordFunctions.MoveCoordSetter way, JointColliderPair... limbs) {
        SpecialAnimation leap = new SpecialAnimation(LEAP_BLEND, clip, timing, List.of(hit), aim,
            strike(timing, 0.0F, commits, opens, limbs));
        // The leap down begins in the air, about a jump above the floor, so for it an edge is that much deeper.
        return offTheFloor(leap, way, hit == SpecialHit.CHASE_DOWN ? 4.0 : 2.5);
    }

    /** What all leaps have in common: the clip lifts him, and he goes this way. */
    private static SpecialAnimation offTheFloor(SpecialAnimation leap, MoveCoordFunctions.MoveCoordSetter way, double depthOfAnEdge) {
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

    /**
     * He hangs in front of the enemy and kicks him seven times, left and right, high and low, pushes off his face into a
     * somersault and comes down on him with the heel. Nothing pulls him to the floor before that. All eight blows meet the same
     * enemy ({@link SpecialAims#strikeTheSameAgain}), and on his way he stays with him, however he gives way.
     *
     * @param later  seconds by which everything comes later than in {@link #CHASE_STORM}
     * @param leaves seconds until he is off the floor
     */
    private static SpecialAnimation storm(AnimationAccessor<SpecialAnimation> clip, SpecialTiming timing, float later, float leaves) {
        List<SpecialHit> hits = new ArrayList<>();
        List<Phase> strikes = new ArrayList<>();
        float begins = 0.0F;
        for (int kick = 0; kick < STORM_KICKS.length; kick++) {
            float at = later + STORM_KICKS[kick];
            float ends = kick + 1 < STORM_KICKS.length ? (at + later + STORM_KICKS[kick + 1]) / 2.0F : later + STORM_TURNS_OVER;
            strikes.add(new Phase(begins, kick == 0 ? timing.loads() : begins, at - STORM_KICK_WINDOW, at + STORM_KICK_WINDOW, ends, ends,
                InteractionHand.MAIN_HAND, foot(kick % 2 == 0 ? body().legR : body().legL)));
            hits.add(SpecialHit.CHASE_STORM_KICK);
            begins = ends;
        }
        strikes.add(strike(timing, begins, begins, later + STORM_HEEL, foot(body().legR)));
        hits.add(SpecialHit.CHASE_STORM_HEEL);
        SpecialAnimation storm = struck(StruckPicture.DOWN,
            new SpecialAnimation(LEAP_BLEND, clip, timing, List.copyOf(hits), SpecialAims::strikeTheSameAgain, strikes.toArray(Phase[]::new))
                .untouchable(Untouchable.AFTER_ITS_FIRST_BLOW));
        storm.addProperty(ActionAnimationProperty.NO_GRAVITY_TIME, TimePairList.create(0.0F, later + STORM_FLOOR));
        List<SpecialPaths.Beside> places = STORM_PLACES.stream()
            .map(place -> new SpecialPaths.Beside(later + place.time(), place.gap(), place.above())).toList();
        return offTheFloor(storm, SpecialPaths.goesAlongWith(places, leaves, SorceryConfig::chaseCatchUp, Float.MAX_VALUE), 4.0);
    }

    /**
     * The rush back at whom he has just pushed off. He draws the fist back and stands until the floor breaks under him; from
     * there he flies in the pose he hits with. Only the way from there to
     * the enemy is made longer or shorter. He flies past him on the left and stops behind him. Nothing is blended into it.
     */
    private static SpecialAnimation rush(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.CHASE_RUSH, RUSH_TAKES_OFF, RUSH_STRIKES, RUSH_PAST_HIM, 1.280F, 1.710F);
        SpecialAnimation rush = new SpecialAnimation(0.0F, clip, timing, List.of(SpecialHit.CHASE_RUSH), SpecialAims::strikeInTheRush,
            strike(timing, 0.0F, RUSH_TAKES_OFF, RUSH_STRIKES, fist(body().toolR))).untouchable(Untouchable.ALL_OF_IT);
        rush.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, SpecialPaths.jumpsAfter(
                new SpecialPaths.OffTheFloor(RUSH_TAKES_OFF, RUSH_ARRIVES), RUSH_ARRIVES, 0.93F, SorceryConfig::chaseCatchUp))
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        rush.addEvents(AnimationEvent.InTimeEvent.create(RUSH_IS_HEARD, Animations.ReusableSources.PLAY_SOUND, AnimationEvent.Side.SERVER)
            .params(SorcerySounds.SWING_RUSH.get()));
        return HitSplash.cracksTheFloor(rush, RUSH_TAKES_OFF, -0.3, () -> 1.6);
    }

    /**
     * The answer to a raised shield (the author, Dec 25 and 26): a very short step out of the line, one low bound in a bow all
     * the way round the enemy, and behind him, on the foot that lands, he unwinds; the outer leg goes round on the outside, in one
     * big circle, and the sole ends in the middle of his back. It goes through a shield as well. In the short step no blow finds him; in the turn every hit
     * breaks it off. The way is fitted so that he ends one block straight behind the enemy, however near that one stood; how
     * far he swings out to the side is part of the drawing ({@link SpecialPaths#mayGoRound} asks for room).
     *
     * @param leg        the knee of the leg that kicks
     * @param toTheRight of the enemy
     */
    private static SpecialAnimation round(AnimationAccessor<SpecialAnimation> clip, Joint leg, boolean toTheRight) {
        // He stands only after TurnRound has turned the body.
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.CHASE_ROUND, 0.130F, 0.900F, ROUND_KICKED, 1.120F, 1.570F);
        SpecialAnimation round = struck(StruckPicture.BEHIND, new SpecialAnimation(LEAP_BLEND, clip, timing, List.of(SpecialHit.CHASE_ROUND), null,
            strike(timing, 0.0F, 0.10F, timing.strikes(), foot(leg)))).slipsBlows(ROUND_SLIPS_FROM, ROUND_SLIPS_UNTIL);
        MoveCoordFunctions.MoveCoordSetter way =
            SpecialPaths.jumpsAfter(ROUND_STEP, ROUND_KICK_ARRIVES, -SpecialPaths.BEHIND_THE_ENEMY, SorceryConfig::chaseCatchUp);
        round.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way);
        round.addProperty(ActionAnimationProperty.COORD_SET_TICK, way);
        round.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        TurnRound.addTo(round, turnsRound(toTheRight));
        // Gone before one sees it: the sound comes as he leaves, not when the kick lands.
        round.addEvents(AnimationEvent.InTimeEvent.create(timing.loads(), Animations.ReusableSources.PLAY_SOUND, AnimationEvent.Side.SERVER)
            .params(SorcerySounds.DASH_SWIFT.get()));
        // Out of a dodge the short step aside is done, and he goes round at once.
        TurnRound.maySetOutAt(round, ROUND_AFTER_A_DODGE.skips() + 0.02F);
        return round.mayFollowADodge(ROUND_AFTER_A_DODGE);
    }

    /**
     * Winds up to the other side, and one big step from 0.16 s on takes him round the enemy and turns him to that one; then the arm goes from in front
     * of him to behind him in a sixth of a second. Whoever stands there is hit as it passes ({@link SpecialAims#sweepTheSide}). The way is as drawn, for an
     * enemy a block and a half ahead.
     */
    private static SpecialAnimation sweepsOneSide(AnimationAccessor<SpecialAnimation> clip, boolean toTheLeft) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.SIDE_SWEEP, 0.150F, 0.560F, SWEPT, 0.780F, 1.230F);
        SpecialAnimation sweep = new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.SIDE_SWEEP), SpecialAims::sweepTheSide,
            strike(timing, 0.0F, timing.loads(), 0.580F, fist(toTheLeft ? body().toolL : body().toolR))
                .addProperty(AttackPhaseProperty.SWING_SOUND, SorcerySounds.SWING_MASSIVE_SWEEP.get()))
            .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, null)
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        TurnRound.addTo(sweep, turnsWithTheSweep(toTheLeft));
        return sweep.mayFollowADodge(new SideAfterDodge.Later(0.340F, 0.440F, 0.660F, 0.389F, 1.00F));
    }

    /** On the right of the enemy he turns to his left. The blow sends them off to the side, so neither body nor view goes after one of them. */
    private static TurnRound.Turn turnsWithTheSweep(boolean toTheLeft) {
        return new TurnRound.Turn(0.760F, toTheLeft ? SWEEP_TURNS : -SWEEP_TURNS, 0.160F, 0.740F).asDrawn();
    }

    /** The arm has met nobody and pulls him once round himself, over the other foot. */
    private static MissAnimation dragsHimRound(AnimationAccessor<MissAnimation> clip, boolean toTheLeft) {
        MissAnimation round = new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.SIDE_SWEEP, 0.930F, 0.950F).movingOn());
        round.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        TurnRound.addTo(round, turnsWithTheSweep(toTheLeft).seenFrom(SWEPT));
        return round;
    }

    /**
     * When body and view turn in the clip of the way round. On the right of the enemy he turns to his left. Both turn to where the
     * enemy really is, and the view stays on him all the way (the author, Dec 26: the move held him so fast that he could not turn).
     * Only with nobody there does the view wait until he has whirled and then go as far as the drawing.
     */
    private static TurnRound.Turn turnsRound(boolean toTheRight) {
        return new TurnRound.Turn(1.060F, toTheRight ? -ROUND_TURNS : ROUND_TURNS, 0.740F, 1.110F, 45.0F);
    }

    /** The leg does not stop: it pulls him round once more, comes down far outside, and he sits down into it. Body and view turn at the moment they would have. */
    private static MissAnimation isPulledRound(AnimationAccessor<MissAnimation> clip, boolean toTheRight) {
        MissAnimation pulled = staggers(clip, SpecialTiming.missed(SpecialPhases.CHASE_ROUND, 1.080F, 1.130F));
        TurnRound.addTo(pulled, turnsRound(toTheRight).seenFrom(ROUND_KICKED));
        return pulled;
    }

    /** Down on his hands, and the straight leg goes once round him. Each enemy is hit when it passes him, and only once. */
    private static SpecialAnimation sweep(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.CHASE_LOW, 0.100F, 0.150F, LOW_SWEPT, 0.670F, 1.033F);
        SpecialAnimation sweep = new SpecialAnimation(LEAP_BLEND, clip, timing, List.of(SpecialHit.CHASE_LOW), null,
            strike(timing, 0.0F, 0.10F, timing.strikes(), JointColliderPair.of(body().legR, SWEEPING_LEG))
                .addProperty(AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.setter(8.0F)));
        // He turns on the spot, so his way is as drawn.
        sweep.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD);
        sweep.addProperty(ActionAnimationProperty.COORD_SET_TICK, null);
        sweep.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return sweep;
    }

    /**
     * Winds up standing, falls over his shoulder onto one hand and goes round upside down: five quick kicks, and one last turn with
     * all of him behind it. He never leaves the floor. Only the fall onto the hand, from 0.60 to 0.79, is made longer or shorter, up
     * to where he has the enemy at his feet; until it begins he can still aim.
     */
    private static SpecialAnimation top(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.CHASE_TOP, 0.600F, TOP_KICKS[0], TOP_IS_OVER, 2.280F, 2.340F);
        List<SpecialHit> hits = new ArrayList<>();
        List<Phase> strikes = new ArrayList<>();
        JointColliderPair[] feet = {foot(body().legR), foot(body().legL)};
        float begins = 0.0F;
        for (int kick = 0; kick < TOP_KICKS.length; kick++) {
            float at = TOP_KICKS[kick];
            float ends = kick + 1 < TOP_KICKS.length ? (at + TOP_KICK_WINDOW + TOP_KICKS[kick + 1]) / 2.0F : TOP_GATHERS;
            strikes.add(new Phase(begins, kick == 0 ? timing.loads() : begins, at, at + TOP_KICK_WINDOW, ends, ends, InteractionHand.MAIN_HAND, feet));
            hits.add(SpecialHit.CHASE_TOP_KICK);
            begins = ends;
        }
        strikes.add(strike(timing, begins, begins, TOP_LAST_KICK, feet));
        hits.add(SpecialHit.CHASE_TOP);
        SpecialAnimation top = new SpecialAnimation(LEAP_BLEND, clip, timing, List.copyOf(hits), SpecialAims::kickEverybodyRound, strikes.toArray(Phase[]::new))
            .untouchable(Untouchable.AFTER_ITS_FIRST_BLOW);
        MoveCoordFunctions.MoveCoordSetter way = SpecialPaths.jumpsAfter(new SpecialPaths.OffTheFloor(timing.loads(), 0.790F), 0.800F, 1.10F,
            () -> Math.min(HEAVY_CATCHES_UP, SorceryConfig.chaseCatchUp()));
        top.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way);
        top.addProperty(ActionAnimationProperty.COORD_SET_TICK, way);
        top.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return top;
    }

    /**
     * The two clips of the cartwheel to one side. He looks at the enemy when it begins and cannot turn after that; 1.8 blocks to
     * the side are part of the drawing. After a miss he slides on, low, with a hand on the floor.
     *
     * @param file of the kick; the name of the other one begins with it
     * @param toTheLeft then the right leg kicks, the one away from the side he goes to
     */
    private static ToOneSide cartwheel(AnimationBuilder builder, String file, boolean toTheLeft) {
        AnimationAccessor<SpecialAnimation> kick = builder.nextAccessor(file, clip -> {
            SpecialTiming timing = SpecialTiming.of(SpecialPhases.CARTWHEEL_KICK, 0.170F, 0.367F, WHEEL_KICKED, 0.900F, 0.940F);
            return stopsAtEdges(new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.CARTWHEEL_KICK), SpecialAims::strikeTheOneInFront,
                strike(timing, 0.0F, 0.0F, timing.strikes(), foot(toTheLeft ? body().legR : body().legL))).slipsBlows(WHEEL_SLIPS_FROM, WHEEL_SLIPS_UNTIL),
                MoveCoordFunctions.RAW_COORD);
        });
        AnimationAccessor<MissAnimation> miss = builder.nextAccessor(file + "_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.CARTWHEEL_KICK, 0.990F, 1.050F).movingOn())
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5)));
        return new ToOneSide(kick, new Miss(miss, WHEEL_KICKED));
    }

    /**
     * The two clips of the liver blow to one side. The two sides are drawn apart: to the left the front foot goes out and the lead hand
     * strikes, to the right the rear ones do. The head goes under the blow, one leap takes him a quarter round the enemy, and from there the hook goes
     * under the ribs. After a miss the fist pulls him round, and the other foot has to step across to catch him.
     *
     * @param file of the hook; the name of the other one begins with it
     */
    private static ToOneSide liverBlow(AnimationBuilder builder, String file, boolean toTheLeft) {
        TurnRound.Turn turn = new TurnRound.Turn(0.700F, toTheLeft ? HOOK_TURNS : -HOOK_TURNS, 0.100F, 0.360F, 30.0F);
        AnimationAccessor<SpecialAnimation> hook = builder.nextAccessor(file, clip -> {
            SpecialTiming timing = SpecialTiming.of(SpecialPhases.LIVER_BLOW, 0.115F, 0.440F, HOOKED, 0.740F, 1.010F);
            SpecialAnimation blow = stopsAtEdges(struck(StruckPicture.at(HOOK_DEEPEST), new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.LIVER_BLOW), SpecialAims::strikeTheOneInFront,
                strike(timing, 0.0F, 0.0F, timing.strikes(), fist(toTheLeft ? body().toolL : body().toolR))).slipsBlows(SLIPS_FROM, SLIPS_UNTIL)),
                // At the blow he is straight beside him: no gap is left ahead.
                SpecialPaths.jumpsAfter(HOOK_LEAP, HOOK_DEEPEST, 0.0F, () -> HOOK_FURTHER));
            TurnRound.addTo(blow, turn);
            TurnRound.maySetOutAt(blow, HOOK_LEAP.from() + 0.02F);
            return blow.mayFollowADodge(new SideAfterDodge.Later(HOOK_LEAP.from(), 0.335F, HOOK_DEEPEST, 0.215F, 0.0F));
        });
        AnimationAccessor<MissAnimation> miss = builder.nextAccessor(file + "_miss", clip ->
            endsTurned(new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.LIVER_BLOW, 0.920F, 0.980F).movingOn()), turn.seenFrom(HOOKED)));
        return new ToOneSide(hook, new Miss(miss, HOOKED));
    }

    /**
     * The two clips of the back kick to one side. The roll ends a block beside the enemy's line, with the back to him, and from there hands and leg push
     * him at that one, half across the line. His player's own client moves him, and the server sees it a little late: so the box at the
     * foot is wide. After a miss the leg pulls him off his hands and he falls on his belly.
     *
     * @param file of the kick; the name of the other one begins with it
     */
    private static ToOneSide backKick(AnimationBuilder builder, String file, boolean toTheLeft) {
        float turns = toTheLeft ? BACK_KICK_TURNS : -BACK_KICK_TURNS;
        AnimationAccessor<SpecialAnimation> kick = builder.nextAccessor(file, clip -> {
            SpecialTiming timing = SpecialTiming.of(SpecialPhases.BACK_KICK, ROLLS_FROM, 0.583F, KICKED_BACK, 1.267F, 1.317F);
            SpecialAnimation blow = stopsAtEdges(struck(StruckPicture.UP, new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.BACK_KICK), null,
                strike(timing, 0.0F, 0.0F, timing.strikes(), JointColliderPair.of(toTheLeft ? body().legL : body().legR, WIDE_FOOT))).slipsBlows(ROLLS_FROM, ROLLS_UNTIL)),
                SpecialPaths.jumpsAfter(new SpecialPaths.OffTheFloor(0.100F, ROLLS_UNTIL), BACK_KICK_ARRIVES, BACK_KICKS_FROM, () -> ROLLS_FURTHER));
            TurnRound.addTo(blow, new TurnRound.Turn(1.110F, turns, 0.100F, 0.700F));
            TurnRound.maySetOutAt(blow, 0.375F);
            // He turns his back and drops onto his hands, and the leg comes.
            return blow.mayFollowADodge(new SideAfterDodge.Later(0.355F, 0.455F, BACK_KICK_ARRIVES, 1.066F, BACK_KICKS_FROM));
        });
        AnimationAccessor<MissAnimation> miss = builder.nextAccessor(file + "_miss", clip ->
            // He falls first and turns on the floor.
            endsTurned(new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.BACK_KICK, 1.000F, 1.050F).down().movingOn()),
                new TurnRound.Turn(0.930F, turns, 0.100F - KICKED_BACK, 0.700F - KICKED_BACK)));
        return new ToOneSide(kick, new Miss(miss, KICKED_BACK));
    }

    /** The ending of a miss goes on with the turn of the clip before, and not over an edge. */
    private static MissAnimation endsTurned(MissAnimation miss, TurnRound.Turn turn) {
        miss.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        TurnRound.addTo(miss, turn);
        return miss;
    }

    /** He goes this way, and not over an edge. */
    private static SpecialAnimation stopsAtEdges(SpecialAnimation clip, MoveCoordFunctions.MoveCoordSetter way) {
        clip.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, way)
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return clip;
    }

    /** Whoever the leg has met: folded over sideways as long as the impact lasts, then he tips over, lies, and gets up. */
    private static KnockdownAnimation kickedOver(AnimationAccessor<KnockdownAnimation> clip) {
        KnockdownAnimation fall = new KnockdownAnimation(BLEND, clip, Armatures.BIPED);
        fall.addProperty(ActionAnimationProperty.REMOVE_DELTA_MOVEMENT, false);
        fall.addProperty(ActionAnimationProperty.STOP_MOVEMENT, false);
        return HeavyImpact.foldsFirst(staysAtTheFist(fall), FOLDED_OVER_THE_LEG, SpecialHit.CARTWHEEL_KICK);
    }

    /**
     * He stops in the air, raises the elbow and drops like a stone ({@link AirDrop#drops}). The clip waits in the dive until the
     * floor is two ticks away, so the elbow meets it at the clip's own moment, from however high.
     *
     * @param skips seconds left out at the beginning
     */
    private static SpecialAnimation elbowDrop(AnimationAccessor<SpecialAnimation> clip, float blend, float skips) {
        float waitsAt = 0.420F;
        float floor = 0.520F;
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.ELBOW_DROP, waitsAt, floor, 0.620F, ELBOW_DROP_ENDS, 1.100F).down().skipping(skips);
        return struck(StruckPicture.DOWN, new SpecialAnimation(blend, clip, timing, List.of(SpecialHit.ELBOW_DROP), SpecialAims::strikeWithElbow,
            SpecialPaths.waitsForTheFloor(waitsAt, floor), strike(timing, 0.0F, 0.0F, floor, fist(body().elbowL))).untouchable(Untouchable.WHEN_THE_PART_BEFORE_HIT))
            .movedBy((self, patch, sheet, before, now) -> AirDrop.drops(self, patch, before, now), floor + 0.01F);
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

    /** A clip of our own for the enemy, with the rules of {@link #staggered}. */
    private static LongHitAnimation bounced(AnimationAccessor<LongHitAnimation> clip) {
        LongHitAnimation bounced = new LongHitAnimation(BLEND, clip, Armatures.BIPED);
        bounced.addProperty(ActionAnimationProperty.REMOVE_DELTA_MOVEMENT, false);
        bounced.addProperty(ActionAnimationProperty.STOP_MOVEMENT, false);
        return bounced;
    }

    /** Epic Fight's death, which begins like its knockdown, but a push still moves him. */
    private static LongHitAnimation diesThrown(AnimationAccessor<LongHitAnimation> clip) {
        return dies(new LongHitAnimation(BLEND, clip, Armatures.BIPED)
            .setResourceLocation(Animations.BIPED_DEATH.registryName().getNamespace(), Animations.BIPED_DEATH.registryName().getPath()));
    }

    /** What makes a clip a death in which only a push moves him. */
    private static LongHitAnimation dies(LongHitAnimation dies) {
        dies.addProperty(ActionAnimationProperty.REMOVE_DELTA_MOVEMENT, false);
        dies.addProperty(ActionAnimationProperty.STOP_MOVEMENT, false);
        // Or Epic Fight begins its own once more when the news of the death arrives after this.
        dies.addProperty(ActionAnimationProperty.IS_DEATH_ANIMATION, true);
        return dies;
    }

    /**
     * Epic Fight's falls move whoever plays them a block back by themselves, half of it at once. Here only the push moves
     * him. The clip does not even move him by nothing: after such a move the game takes him for somebody in the air, in
     * every tick, and he would glide over the floor on his back as over ice.
     */
    private static <A extends LongHitAnimation> A staysAtTheFist(A fall) {
        fall.addProperty(ActionAnimationProperty.MOVE_ON_LINK, false);
        fall.addProperty(ActionAnimationProperty.MOVE_TIME, TimePairList.create());
        return fall;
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
     * The (last) strike of a clip.
     *
     * @param timing  where its attack ends and where he stands
     * @param start   where this strike's part of the clip begins; the end of the one before
     * @param commits from here on the player cannot turn any more
     * @param opens   the hit window; it closes when the attack ends
     */
    /**
     * Where the (last) blow of a clip goes when that is not ahead, or the very picture in which it has arrived: the hit-stop holds it.
     */
    private static SpecialAnimation struck(StruckPicture picture, SpecialAnimation blow) {
        blow.phases[blow.phases.length - 1].addProperty(StruckPicture.OF_STRIKE, picture);
        return blow;
    }

    private static Phase strike(SpecialTiming timing, float start, float commits, float opens, JointColliderPair... limbs) {
        return new Phase(start, commits, opens, timing.closes(), timing.opens(), Float.MAX_VALUE, InteractionHand.MAIN_HAND, limbs);
    }
}
