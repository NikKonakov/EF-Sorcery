package com.sorcery.epicfightsorcery.registry;

import static com.sorcery.epicfightsorcery.registry.SpecialParts.BLEND;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.LEAP_BLEND;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.body;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.catchesHimself;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.foot;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.staggers;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.struck;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.fist.RunUp;
import com.sorcery.epicfightsorcery.combat.fist.StruckPicture;
import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.rules.WhipAnimation;
import com.sorcery.epicfightsorcery.combat.special.AirDrop;
import com.sorcery.epicfightsorcery.combat.special.BraceAnimation;
import com.sorcery.epicfightsorcery.combat.special.ChargeAheadAnimation;
import com.sorcery.epicfightsorcery.combat.special.DrivenDown;
import com.sorcery.epicfightsorcery.combat.special.FeintAnimation;
import com.sorcery.epicfightsorcery.combat.special.GlideAnimation;
import com.sorcery.epicfightsorcery.combat.special.HeavyImpact;
import com.sorcery.epicfightsorcery.combat.special.Lariat;
import com.sorcery.epicfightsorcery.combat.special.MissAnimation;
import com.sorcery.epicfightsorcery.combat.special.ShadowStanceAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.combat.special.SpecialTiming;
import com.sorcery.epicfightsorcery.combat.special.StanceAnimation;
import com.sorcery.epicfightsorcery.combat.special.StompPath;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.List;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.KnockdownAnimation;
import yesman.epicfight.api.animation.types.LongHitAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.gameasset.Armatures;

/**
 * The clips of the special moves (build plan, block 3; package {@code combat/special/} runs them): the
 * author's picks for the four fighting styles. The numbers are seconds on
 * each clip's own timeline and belong to the drawing. Where they come from is in
 * {@code docs/content/animations.md}. How long wind-up, attack and endlag really last is a config value
 * ({@link SpecialPhases}); each clip's {@link SpecialTiming} says where in the drawing they lie.
 * <p>
 * Here is the list of all clips in the order in which they are registered. How a clip is put together, with its times, is
 * in the class of its style ({@link PlainSpecials}, {@link StepInSpecials}, {@link BracedSpecials}, {@link FoldingSpecials})
 * or, for whoever is hit, in {@link SpecialFalls}. Which clips a move has is in {@link SpecialClips}.
 * <p>
 * To swap a clip for a new drawing, replace its file and its numbers there; nothing else in the code knows them. A new clip
 * goes to the end of the list, so that no other clip's number moves.
 */
public final class SorcerySpecials {
    private SorcerySpecials() {}

    public static AnimationAccessor<SpecialAnimation> RETURN_BLOW;
    /** Base waits behind his forearms for a blow; when none comes he lowers them and stands open. */
    public static AnimationAccessor<StanceAnimation> ANSWER_STANCE;
    /** The first pictures of {@link #ANSWER_STANCE} and of {@link #BRACE} as they were before the way into them was drawn: for the test menu only. */
    static AnimationAccessor<ActionAnimation> ANSWER_STANCE_SHORT_ENTRY;
    static AnimationAccessor<ActionAnimation> BRACE_SHORT_ENTRY;

    // The endings of the specials out of a run as they were before Dec 27, kept for later ({@code combat/special/RunEndings}): four of a miss, and the pictures after a hit.
    public static AnimationAccessor<MissAnimation> FLYING_KICK_MISS_BEFORE;
    public static AnimationAccessor<MissAnimation> SLIDE_MISS_BEFORE;
    public static AnimationAccessor<MissAnimation> DROPKICK_MISS_BEFORE;
    public static AnimationAccessor<MissAnimation> CHASE_RUN_MISS_BEFORE;
    static AnimationAccessor<ActionAnimation> FLYING_KICK_BEFORE;
    static AnimationAccessor<ActionAnimation> SLIDE_KICK_BEFORE;
    static AnimationAccessor<ActionAnimation> DROPKICK_BEFORE;
    static AnimationAccessor<ActionAnimation> DROPKICK_CHASE_BEFORE;
    static AnimationAccessor<ActionAnimation> CHASE_RUN_BEFORE;
    /** He has caught one: it presses his forearms down and him onto the rear foot. Its end is the picture out of which he strikes. */
    public static AnimationAccessor<ActionAnimation> ANSWER_CATCH;
    /** Then the drawing of {@link #RETURN_BLOW} from that picture on: the three blows without the short block before them. */
    public static AnimationAccessor<SpecialAnimation> RETURN_BLOW_AFTER_THE_CATCH;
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
    /** The Brawler waits for a blow: the usual stance first, then the rare ones. They differ in the picture only. */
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
    /** The second movement after the blow on the ground, with Focus: he tears the wave out. */
    public static AnimationAccessor<SpecialAnimation> GROUND_WAVE;
    public static AnimationAccessor<SpecialAnimation> DROPKICK;
    public static AnimationAccessor<MissAnimation> DROPKICK_MISS;
    /** Out of the roll of a dropkick that has broken a block: one long bound, one step, and both hands from above. */
    public static AnimationAccessor<SpecialAnimation> DROPKICK_CHASE;
    /** The same drawing as {@link #HAMMER_MISS}, with the endlag of this move. */
    public static AnimationAccessor<MissAnimation> DROPKICK_CHASE_MISS;
    /** The end of the Powerhouse's series: both arms go round, and the fists drive the enemy into the floor. */
    public static AnimationAccessor<SpecialAnimation> HAMMER;
    /** That blow met nobody: the floor throws his fists back over his head. */
    public static AnimationAccessor<MissAnimation> HAMMER_MISS;
    /** The Powerhouse in the air after a long fall: he hangs, raises the elbow and drops ({@link AirDrop}). */
    public static AnimationAccessor<SpecialAnimation> ELBOW_DROP;
    public static AnimationAccessor<MissAnimation> ELBOW_DROP_MISS;
    /** The Powerhouse's shoulder after a combo hit. */
    public static AnimationAccessor<SpecialAnimation> SHOULDER_SHOVE;
    /** Nobody was there: the shoulder pulls him on over the front foot, two heavy steps catch him. */
    public static AnimationAccessor<MissAnimation> SHOULDER_SHOVE_MISS;
    /** The Powerhouse's arm to one side after a combo hit, with its two endings when nobody was there: it drags him once round himself. */
    public static AnimationAccessor<SpecialAnimation> SIDE_SWEEP_RIGHT;
    public static AnimationAccessor<SpecialAnimation> SIDE_SWEEP_LEFT;
    public static AnimationAccessor<MissAnimation> SIDE_SWEEP_RIGHT_MISS;
    public static AnimationAccessor<MissAnimation> SIDE_SWEEP_LEFT_MISS;
    /** The Powerhouse sets himself against a blow; what follows when one comes, and the end of that when nobody is there any more. */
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
     * The Trickster's chase: the slow leap from standing, which no key gives since the spinning top took its place, and the three that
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
    /** The same with a foot on the floor: a hop out of the knee's pose, then the kicks, {@link FoldingSpecials#STORM_HOP_TAKES} later than there. */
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
    /** The Powerhouse out of a jump: behind his right arm through everybody in front of him ({@link Lariat}). */
    public static AnimationAccessor<SpecialAnimation> AIR_LARIAT;
    /** Nobody was there: the arm pulls the shoulders on, the hips come last, and he goes down on one knee and a hand. */
    public static AnimationAccessor<MissAnimation> AIR_LARIAT_MISS;
    /** Whoever it takes by the neck: his feet go up, he lands on his back and gets up again; and the same for whoever it has killed. */
    public static AnimationAccessor<KnockdownAnimation> FLIPPED;
    public static AnimationAccessor<LongHitAnimation> DIES_FLIPPED;
    /** The Trickster out of the crouch: three blocks up with a roll forward, and down with feet and fists. */
    public static AnimationAccessor<SpecialAnimation> CHASE_STOMP;
    /** Nobody was near: the blow goes up his own arms, he hangs over his fists and gets up slowly. */
    public static AnimationAccessor<MissAnimation> CHASE_STOMP_MISS;
    /** The Trickster out of standing: down on one hand, upside down round and round, and the last turn is the fastest. */
    public static AnimationAccessor<SpecialAnimation> CHASE_TOP;
    /** Nobody was near: the hand gives way, he slides round on his back and has to get up. */
    public static AnimationAccessor<MissAnimation> CHASE_TOP_MISS;
    /** With Focus the top travels: from hand to hand through the crowd, and the same last turn at its end. */
    public static AnimationAccessor<SpecialAnimation> CHASE_TOP_TRAVELS;
    /** With Focus the leap out of a run goes over whoever stands in front: the drawing of {@link #CHASE_RUN}, but higher and longer in the air ({@link LongLeap}). */
    public static AnimationAccessor<SpecialAnimation> CHASE_RUN_OVER;
    /** With Focus the stomp comes down where he looks: the drawing of {@link #CHASE_STOMP} on another way ({@link StompPath#placeHeLooksAt}). */
    public static AnimationAccessor<SpecialAnimation> CHASE_STOMP_FAR;
    /** After a kill the leap forward goes on to the next enemy: the drawing of {@link #CHASE_FORWARD}, but from its first picture on he cannot turn away. */
    public static AnimationAccessor<SpecialAnimation> CHASE_NEXT;
    /** Whoever the headbutt with Focus drives into the floor alive: the drawing of {@link #DRIVEN_INTO_THE_FLOOR}. */
    public static AnimationAccessor<LongHitAnimation> DRIVEN_DOWN_ALIVE;
    /** The end of the slow first leap when the kick met nobody: he hops on after his own weight. */
    public static AnimationAccessor<MissAnimation> CHASE_MISS;
    /** The same after {@link #CHASE_RUN}: he comes down, falls forward over his foot and catches himself. */
    public static AnimationAccessor<MissAnimation> CHASE_RUN_MISS;
    /** The same drawing after a leap forward out of a hit, whose endlag is a setting of its own. */
    public static AnimationAccessor<MissAnimation> CHASE_FORWARD_MISS;
    /** The Trickster misses clumsily. Up: he runs backwards after his somersault. */
    public static AnimationAccessor<MissAnimation> CHASE_UP_MISS;
    /** Down: the heel slides away and he sits in the splits. */
    public static AnimationAccessor<MissAnimation> CHASE_DOWN_MISS;
    /** Round the enemy: he spins on like a top and stands there giddy. */
    public static AnimationAccessor<MissAnimation> CHASE_ROUND_RIGHT_MISS;
    public static AnimationAccessor<MissAnimation> CHASE_ROUND_LEFT_MISS;
    /** Low: the leg pulls his hands away from under him and he lies flat on his belly. */
    public static AnimationAccessor<MissAnimation> CHASE_LOW_MISS;
    /** The Brawler to his right and to his left: slips the blow, wheels over one hand, and the leg comes over the enemy's shoulder. */
    static SpecialClips.Side cartwheelRight;
    static SpecialClips.Side cartwheelLeft;
    /** The Brawler to his right and to his left: the head goes under the blow, and the hook of that side comes back out of the crouch. */
    static SpecialClips.Side liverRight;
    static SpecialClips.Side liverLeft;
    /** Whoever that hook has met: hangs over the fist as long as the impact lasts, then he holds his belly and gives half a block. */
    public static AnimationAccessor<WhipAnimation> FOLDED_OVER_THE_HOOK;
    /** The Brawler's knee from below, and whoever it has met: the head flies back, then he reels on the spot. */
    public static AnimationAccessor<SpecialAnimation> KNEE_UP;
    static AnimationAccessor<MissAnimation> kneeMiss;
    /** With Focus after that knee: three blows, across, down and up. */
    public static AnimationAccessor<SpecialAnimation> KNEE_BLOWS;
    public static AnimationAccessor<WhipAnimation> REELS_FROM_THE_KNEE;
    /** {@link #DIES_THROWN} for a blow that is held as long as a special. */
    public static AnimationAccessor<LongHitAnimation> DIES_FOLDED;
    /** Base to his right and to his left: rolls out of the line, falls on both hands with his back to the enemy, and the heel goes back and up. */
    static SpecialClips.Side backKickRight;
    static SpecialClips.Side backKickLeft;
    /** The same with Focus, from the sole in his chest on: he pushes himself off, turns in the air and lands three blocks away, facing him. */
    static AnimationAccessor<MissAnimation> backKickAwayRight;
    static AnimationAccessor<MissAnimation> backKickAwayLeft;
    /** With Focus the Powerhouse rakes whom his sweep has passed into one heap in front of him. */
    static AnimationAccessor<MissAnimation> sideSweepRakeRight;
    static AnimationAccessor<MissAnimation> sideSweepRakeLeft;
    /** With Focus the Brawler is after whom his Air Kick has sent off: out of the landing a leap with both fists. */
    public static AnimationAccessor<SpecialAnimation> AIR_KICK_LUNGE;
    /** Whom that kick has met: he folds over, flies, hits the floor, turns up in the air and comes down on his feet. */
    public static AnimationAccessor<LongHitAnimation> KICKED_OFF;
    /** The Brawler's slide with Focus ({@code combat/special/Vanishing}): the sprinter's start and the run, the moment nobody sees him, how he appears, and the stop. */
    public static AnimationAccessor<MissAnimation> SPRINT_START;
    public static AnimationAccessor<ActionAnimation> SPRINT_GONE;
    public static AnimationAccessor<ActionAnimation> SPRINT_BEHIND;
    public static AnimationAccessor<MissAnimation> SPRINT_STOP;
    /** The Brawler's in the Zone ({@code combat/special/ZoneGlide}): the stance and the glide, and its blow. */
    public static AnimationAccessor<GlideAnimation> ZONE_GLIDE;
    public static AnimationAccessor<SpecialAnimation> ZONE_BLOW;
    /** The Base style's in the Zone ({@code combat/special/ZoneBreach}): the stance and the run behind the forearms, and the fist. */
    public static AnimationAccessor<ChargeAheadAnimation> ZONE_BREACH;
    public static AnimationAccessor<SpecialAnimation> ZONE_BREACH_BLOW;
    /** The Powerhouse's in the Zone ({@code combat/special/ZoneRoller}): the stance and the run behind the shoulder, and both fists. */
    public static AnimationAccessor<ChargeAheadAnimation> ZONE_ROLLER;
    public static AnimationAccessor<SpecialAnimation> ZONE_ROLLER_BLOW;
    /** The Trickster's in the Zone ({@code combat/special/ZoneShadow}): the stance, the way on which he is gone, and his blow. */
    public static AnimationAccessor<ShadowStanceAnimation> ZONE_SHADOW;
    public static AnimationAccessor<ActionAnimation> ZONE_SHADOW_GONE;
    public static AnimationAccessor<SpecialAnimation> ZONE_SHADOW_BLOW;
    /** Somebody has shot at him in the stance of Counter Barrage, and he has Focus: he drops under the shot, is gone, and lunges out of nowhere from behind. */
    public static AnimationAccessor<ActionAnimation> COUNTER_SLIPS_A_SHOT;
    public static AnimationAccessor<SpecialAnimation> COUNTER_LUNGE;
    /** The same as a Black Flash. */
    public static AnimationAccessor<SpecialAnimation> COUNTER_BEHIND_HOOK;
    /** Whoever that leg has met, by HIS side: tips over, lies and gets up. */
    public static AnimationAccessor<KnockdownAnimation> KICKED_OVER_RIGHT;
    public static AnimationAccessor<KnockdownAnimation> KICKED_OVER_LEFT;
    /** Epic Fight's knockdown, but a push still moves whoever falls: see {@link SpecialFalls#thrown}. */
    public static AnimationAccessor<KnockdownAnimation> THROWN;
    /** {@link #THROWN} after a heavy blow: he folds over and falls when the impact is over ({@link HeavyImpact}). */
    public static AnimationAccessor<KnockdownAnimation> THROWN_AFTER;
    /** Epic Fight's death, the same for whoever a heavy blow has killed. */
    public static AnimationAccessor<LongHitAnimation> DIES_THROWN;
    /** The same without the wait, for whoever another closing blow has killed ({@code combat/rules/KillingBlow}). */
    public static AnimationAccessor<LongHitAnimation> DIES_THROWN_AT_ONCE;
    /** {@link #THROWN} for whom somebody else has run into: he falls at once and goes no further than the push says. */
    public static AnimationAccessor<KnockdownAnimation> KNOCKED_OVER;
    /** {@link #THROWN_AFTER} and {@link #DIES_THROWN} for a blow from below: his head is thrown back in place of folding over. */
    public static AnimationAccessor<KnockdownAnimation> THROWN_UP;
    public static AnimationAccessor<LongHitAnimation> DIES_THROWN_UP;
    /** {@link #THROWN_AFTER} and {@link #DIES_THROWN} for the heaviest blow: the same clips, and they wait as long as it is held. */
    public static AnimationAccessor<KnockdownAnimation> THROWN_LAST;
    public static AnimationAccessor<LongHitAnimation> DIES_THROWN_LAST;
    /** Epic Fight's long stagger, but only a push moves whoever staggers: see {@link SpecialFalls#staggered}. */
    public static AnimationAccessor<LongHitAnimation> STAGGERED;

    /**
     * The same, and the floor brakes his push as it brakes any other: he stops where the config says. In the other one he
     * glides three to four times as far, which would take him out of reach of {@link #CHASE_RUSH}.
     */
    public static AnimationAccessor<LongHitAnimation> STAGGERED_NEAR;

    /** Whoever that heel has met: he hits the floor, comes up half a block, lands and gets up. A stagger to Epic Fight, and no knockdown. */
    public static AnimationAccessor<LongHitAnimation> BOUNCED;

    /** Whoever the Brawler's last hit or Return Blow's has met in the body: folds over the fist, holds his belly and gives half a block. */
    public static AnimationAccessor<LongHitAnimation> BENT_OVER;

    /** Hit from behind: his belly goes first, the back arches, two steps catch him. The long one holds his back until a stagger of 1.3 s is over. */
    public static AnimationAccessor<LongHitAnimation> KICKED_IN_THE_BACK;
    public static AnimationAccessor<LongHitAnimation> KICKED_IN_THE_BACK_LONG;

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
    private static final String RETURN_BLOW_FILE = "biped/skill/divergent_fist_b_three_blows";
    private static final String RETURN_BLOW_AFTER_ID = "biped/skill/divergent_fist_b_three_blows_after_the_catch";
    private static final String CHASE_MISS_FILE = "biped/skill/chase_b_forward_miss";
    private static final String CHASE_FORWARD_MISS_ID = "biped/skill/chase_b_forward_leap_miss";
    private static final String CHASE_FORWARD_FILE = "biped/skill/chase_b_forward";
    private static final String CHASE_NEXT_ID = "biped/skill/chase_b_forward_to_the_next";
    private static final String CHASE_STOMP_FILE = "biped/skill/chase_b_air_stomp";
    private static final String CHASE_STOMP_FAR_ID = "biped/skill/chase_b_air_stomp_far";
    private static final String DRIVEN_FILE = "biped/skill/driven_into_the_floor";
    private static final String DRIVEN_DOWN_ALIVE_ID = "biped/skill/driven_down_alive";
    private static final String HAMMER_MISS_FILE = "biped/skill/planted_b_sledge_miss";
    private static final String ELBOW_DROP_FILE = "biped/skill/planted_b_air_drop";
    private static final String ELBOW_DROP_SHORT_ID = "biped/skill/planted_b_air_drop_short";
    private static final String ELBOW_DROP_TURNED_ID = "biped/skill/planted_b_air_drop_turned";
    private static final String DROPKICK_CHASE_MISS_ID = "biped/skill/planted_b_dropkick_chase_miss";

    /** Called once, after every other clip of the mod, so that none of their ids moves. */
    static void build(AnimationBuilder builder) {
        // --- Plain style ---
        RETURN_BLOW = builder.nextAccessor(RETURN_BLOW_FILE, PlainSpecials::returnBlow);
        GUARD_CRASH = builder.nextAccessor("biped/skill/divergent_fist_b_guard_ram_charge", PlainSpecials::guardCrash);
        // The arms fly open and he falls forward over his feet until he catches himself.
        GUARD_CRASH_MISS = builder.nextAccessor("biped/skill/divergent_fist_b_guard_ram_charge_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.GUARD_CRASH, 0.880F, 0.900F)));

        // --- Step-in (Brawler) ---
        FINAL_BLOW = builder.nextAccessor("biped/skill/compact_b_final_blow_impact", StepInSpecials::finalBlow);
        // The fist leaves the hip empty, the rear foot catches him in half a step, and he straightens into his stance.
        FINAL_BLOW_FEINT = builder.nextAccessor("biped/skill/compact_b_final_blow_feint", clip -> new FeintAnimation(LEAP_BLEND, 0.300F, clip));
        SLIDE = builder.nextAccessor("biped/skill/compact_b_slide_rush", clip -> StepInSpecials.slide(clip, null));
        SLIDE_KICK = builder.nextAccessor("biped/skill/compact_b_slide_kick_kip", StepInSpecials::slideKick);

        // --- Braced (Powerhouse) ---
        GROUND_BLOW = builder.nextAccessor("biped/skill/planted_b_ground_blow", clip -> BracedSpecials.groundBlow(clip));
        GROUND_BLOW_MISS = builder.nextAccessor("biped/skill/planted_b_ground_blow_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.GROUND_BLOW, 0.250F, 0.900F).down()));
        GROUND_WAVE = builder.nextAccessor("biped/skill/planted_b_ground_blow_wave", BracedSpecials::groundWave);
        DROPKICK = builder.nextAccessor("biped/skill/planted_b_dropkick_drive", clip -> BracedSpecials.dropkick(clip, null));
        ELBOW_DROP = builder.nextAccessor(ELBOW_DROP_FILE, clip -> BracedSpecials.elbowDrop(clip, BLEND, 0.0F));
        ELBOW_DROP_MISS = builder.nextAccessor("biped/skill/planted_b_air_drop_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.ELBOW_DROP, 0.100F, 0.750F).down()));

        // --- Folding (Trickster) ---
        // In these the leg that hits stands beside or above the body, so that the player sees it from behind.
        // One kick in three clips: after a hit that landed, and with a wind-up for a press from standing or out of a
        // run (CHASE_RUN, further down). The numbers in the last line: when the heel arrives, and how far he is from
        // the enemy's middle then.
        CHASE_START = builder.nextAccessor("biped/skill/chase_b_forward_start", clip ->
            FoldingSpecials.leap(clip, SpecialHit.CHASE_START, FoldingSpecials.startsTheChase(SpecialPhases.CHASE_START, 0.650F, 0.983F, 1.043F), 0.40F, 0.727F,
                SpecialPaths.leapsUpTo(0.760F, 1.05F), foot(body().legR)));
        CHASE_FORWARD = builder.nextAccessor("biped/skill/chase_b_forward", clip ->
            FoldingSpecials.leap(clip, SpecialHit.CHASE_FORWARD, SpecialTiming.of(SpecialPhases.CHASE_LEAP, 0.100F, 0.317F, FoldingSpecials.FORWARD_KICKED, 0.600F, 0.650F), 0.10F, 0.367F,
                SpecialPaths.fittedTo(0.400F, 1.05F, SorceryConfig.SPECIAL::chaseCatchUp), foot(body().legR)));
        // These two are drawn for an enemy who stands right there. After another leap he has been pushed
        // away, so they travel up to him. The one forward does it too: it follows the leap off the enemy.
        CHASE_UP = builder.nextAccessor("biped/skill/chase_b_up", clip ->
            struck(StruckPicture.UP, FoldingSpecials.leap(clip, SpecialHit.CHASE_UP, SpecialTiming.of(SpecialPhases.CHASE_LEAP, 0.100F, 0.190F, FoldingSpecials.UP_KICKED, 0.675F, 0.755F), 0.10F, 0.240F,
                SpecialPaths.fittedTo(0.280F, 0.80F, SorceryConfig.SPECIAL::chaseCatchUp), foot(body().legR))));
        CHASE_DOWN = builder.nextAccessor("biped/skill/chase_b_down", clip ->
            struck(StruckPicture.DOWN, FoldingSpecials.leap(clip, SpecialHit.CHASE_DOWN, SpecialTiming.of(SpecialPhases.CHASE_DOWN, 0.111F, 0.520F, FoldingSpecials.DOWN_KICKED, 0.684F, 0.784F), 0.10F, 0.520F,
                SpecialPaths.fittedTo(0.520F, 0.82F, SorceryConfig.SPECIAL::chaseCatchUp), foot(body().legR))));
        // The three with a movement key begin in the first picture of the leap forward.
        CHASE_ROUND_RIGHT = builder.nextAccessor("biped/skill/chase_b_side_kick_right", clip -> FoldingSpecials.round(clip, body().legR, true));
        CHASE_ROUND_LEFT = builder.nextAccessor("biped/skill/chase_b_side_kick_left", clip -> FoldingSpecials.round(clip, body().legL, false));
        // One foot on the enemy, then the other, he crouches on him, and both legs push. Then one backflip carries him
        // away: an attack with a retreat. He lands late, so he is free again while he still rises: with the whole way
        // back a miss would cost more than one of the sweep.
        CHASE_OFF = builder.nextAccessor("biped/skill/chase_b_off", clip ->
            FoldingSpecials.leap(clip, SpecialHit.CHASE_OFF, SpecialTiming.of(SpecialPhases.CHASE_OFF, 0.100F, 0.200F, 0.280F, FoldingSpecials.LANDS_FROM_THE_FLIP, 0.890F), 0.10F, 0.200F,
                SpecialPaths.fittedTo(0.200F, 0.69F, SorceryConfig.SPECIAL::chaseCatchUp), foot(body().legR), foot(body().legL)));
        CHASE_LOW = builder.nextAccessor("biped/skill/chase_b_low_circle", FoldingSpecials::sweep);
        // Begins in the picture the kick ends with, a third of a block up; the game's gravity brings him down.
        CHASE_MISS = builder.nextAccessor("biped/skill/chase_b_forward_miss", clip -> FoldingSpecials.fliesPast(clip, SpecialPhases.CHASE_START));

        // --- Whoever is hit ---
        STAGGERED = builder.nextAccessor(STAGGERED_ID, clip -> SpecialFalls.staggered(clip));
        THROWN = builder.nextAccessor(THROWN_ID, clip -> SpecialFalls.thrown(clip));

        // --- Folding, once more ---
        // At the end, so that no id of the clips above has moved.
        // He runs, takes off at 0.480 and keeps that speed in the air. One whole turn over the line of the way, the leg straight ahead at its end. He
        // comes down on the foot that kicked: at 1.127 he still hangs over it as in the first picture of every other leap, and only who stays takes
        // the wide step that catches him.
        CHASE_RUN = builder.nextAccessor("biped/skill/chase_b_forward_far", clip -> FoldingSpecials.leapOutOfARun(clip, null));
        CHASE_FORWARD_MISS = builder.nextAccessor(CHASE_FORWARD_MISS_ID, clip ->
            FoldingSpecials.fliesPast(clip, SpecialPhases.CHASE_LEAP).setResourceLocation(EpicFightSorcery.MOD_ID, CHASE_MISS_FILE));

        // --- Whoever a heavy blow has met ---
        THROWN_AFTER = builder.nextAccessor(THROWN_AFTER_ID, clip -> HeavyImpact.foldsAndWaits(SpecialFalls.staysAtTheFist(SpecialFalls.thrown(clip)), HitKind.HEAVY));
        DIES_THROWN = builder.nextAccessor(DIES_THROWN_ID, clip -> HeavyImpact.foldsAndWaits(SpecialFalls.staysAtTheFist(SpecialFalls.diesThrown(clip)), HitKind.HEAVY));
        DIES_THROWN_AT_ONCE = builder.nextAccessor(DIES_THROWN_AT_ONCE_ID, clip -> SpecialFalls.staysAtTheFist(SpecialFalls.diesThrown(clip)));

        // --- Braced, once more ---
        // Crashes on his hip, is thrown over his heels into a roll over the left shoulder and brakes on a knee and both hands. He is
        // free before he has got up.
        DROPKICK_MISS = builder.nextAccessor("biped/skill/planted_b_dropkick_drive_miss", clip ->
            catchesHimself(clip, SpecialPhases.DROPKICK, 0.920F, 2.250F));

        // --- Folding, a third time ---
        // Down on the foot that kicked, over it with loose arms, and two steps catch him. The game's gravity brings him down.
        CHASE_RUN_MISS = builder.nextAccessor("biped/skill/chase_b_forward_far_miss", clip ->
            catchesHimself(clip, SpecialPhases.CHASE_RUN, 0.860F, 1.750F));

        // --- Step-in, once more ---
        // The sole digs in, he loses more than half of his speed in three ticks, and it throws him over the foot: one roll over the
        // right shoulder, a hand on the floor, a step.
        SLIDE_MISS = builder.nextAccessor("biped/skill/compact_b_slide_rush_roll", clip ->
            StepInSpecials.slideMiss(clip, SpecialTiming.missed(SpecialPhases.SLIDE, 0.700F, 1.950F).longAsDrawn()));

        // --- Folding, the end of the series ---
        CHASE_HEADBUTT = builder.nextAccessor("biped/skill/chase_b_headbutt", FoldingSpecials::chaseHeadbutt);
        CHASE_HEADBUTT_MISS = builder.nextAccessor("biped/skill/chase_b_headbutt_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.CHASE_HEADBUTT, 0.980F, 1.000F)));
        // --- Folding, in the air ---
        CHASE_STOMP = builder.nextAccessor("biped/skill/chase_b_air_stomp", FoldingSpecials::chaseStomp);
        CHASE_STOMP_MISS = builder.nextAccessor("biped/skill/chase_b_ground_stomp_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.CHASE_STOMP, 1.130F, 1.150F).down().movingOn()));
        // --- Folding, out of the air ---
        CHASE_STORM = builder.nextAccessor("biped/skill/chase_b_storm", clip ->
            FoldingSpecials.storm(clip, SpecialTiming.of(SpecialPhases.CHASE_STORM, 0.150F, 0.240F, 1.612F, 1.672F, 1.922F), 0.0F, 0.0F));
        CHASE_STORM_MISS = builder.nextAccessor("biped/skill/chase_b_storm_miss", clip ->
            new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.CHASE_STORM, 0.860F, 0.900F).down().movingOn())
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 4.0)));
        BOUNCED = builder.nextAccessor("biped/skill/bounced_off_the_floor", clip -> SpecialFalls.staysAtTheFist(SpecialFalls.bounced(clip)));
        // --- Folding, off the enemy and back at him ---
        STAGGERED_NEAR = builder.nextAccessor(STAGGERED_NEAR_ID, clip -> SpecialFalls.staysAtTheFist(SpecialFalls.staggered(clip)));
        CHASE_OFF_FAR = builder.nextAccessor("biped/skill/chase_b_off_far", clip ->
            FoldingSpecials.leap(clip, SpecialHit.CHASE_OFF, SpecialTiming.of(SpecialPhases.CHASE_OFF, 0.100F, 0.200F, 0.280F, 0.860F, 0.940F), 0.10F, 0.200F,
                SpecialPaths.fittedTo(0.200F, 0.69F, SorceryConfig.SPECIAL::chaseCatchUp), foot(body().legR), foot(body().legL)));
        CHASE_RUSH = builder.nextAccessor("biped/skill/chase_b_rush", FoldingSpecials::rush);
        CHASE_RUSH_MISS = builder.nextAccessor("biped/skill/chase_b_rush_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.CHASE_RUSH, 1.800F, 1.850F)));
        CHASE_STORM_HOP = builder.nextAccessor("biped/skill/chase_b_storm_hop", clip ->
            FoldingSpecials.storm(clip, SpecialTiming.of(SpecialPhases.CHASE_STORM_HOP, FoldingSpecials.STORM_HOP_LEAVES, 0.390F, 1.762F, 1.822F, 2.072F), FoldingSpecials.STORM_HOP_TAKES, FoldingSpecials.STORM_HOP_LEAVES));
        // --- Braced, a third time ---
        DROPKICK_CHASE = builder.nextAccessor("biped/skill/planted_b_dropkick_chase", BracedSpecials::runsAfter);
        DROPKICK_CHASE_MISS = builder.nextAccessor(DROPKICK_CHASE_MISS_ID, clip ->
            BracedSpecials.hammerMissed(clip, SpecialPhases.DROPKICK_CHASE).setResourceLocation(EpicFightSorcery.MOD_ID, HAMMER_MISS_FILE));
        HAMMER = builder.nextAccessor("biped/skill/planted_b_sledge", BracedSpecials::hammerAfterTheSeries);
        HAMMER_MISS = builder.nextAccessor(HAMMER_MISS_FILE, clip -> BracedSpecials.hammerMissed(clip, SpecialPhases.HAMMER));
        // --- Braced, after a hit ---
        SHOULDER_SHOVE = builder.nextAccessor("biped/skill/planted_b_shove", BracedSpecials::shoulderShove);
        SHOULDER_SHOVE_MISS = builder.nextAccessor("biped/skill/planted_b_shove_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.SHOULDER_SHOVE, 0.880F, 0.900F)));
        SIDE_SWEEP_RIGHT = builder.nextAccessor("biped/skill/planted_b_clear_r", clip -> BracedSpecials.sweepsOneSide(clip, false));
        SIDE_SWEEP_LEFT = builder.nextAccessor("biped/skill/planted_b_clear_l", clip -> BracedSpecials.sweepsOneSide(clip, true));
        SIDE_SWEEP_RIGHT_MISS = builder.nextAccessor("biped/skill/planted_b_clear_r_miss", clip -> BracedSpecials.dragsHimRound(clip, false));
        SIDE_SWEEP_LEFT_MISS = builder.nextAccessor("biped/skill/planted_b_clear_l_miss", clip -> BracedSpecials.dragsHimRound(clip, true));
        BRACE = builder.nextAccessor("biped/skill/planted_b_brace", clip -> new BraceAnimation(BLEND, clip, BracedSpecials.BRACE_IS_SET, BracedSpecials.BRACE_LETS_GO, 1.450F)
            .withShortEntry(BRACE_SHORT_ENTRY));
        BRACE_ANSWER_STRIKE = builder.nextAccessor("biped/skill/planted_b_brace_answer", BracedSpecials::braceAnswerStrike);
        BRACE_ANSWER_MISS = builder.nextAccessor("biped/skill/planted_b_brace_answer_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.BRACE_ANSWER, 1.000F, 1.090F)));
        // --- Folding, clumsy after a miss ---
        // Each goes on from the picture in which the attack is over. Out of the leaps up and down the game's gravity brings him down.
        CHASE_UP_MISS = builder.nextAccessor("biped/skill/chase_b_up_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.CHASE_LEAP, 0.945F, 0.965F)));
        CHASE_DOWN_MISS = builder.nextAccessor("biped/skill/chase_b_down_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.CHASE_DOWN, 0.780F, 0.826F).down()));
        CHASE_ROUND_RIGHT_MISS = builder.nextAccessor("biped/skill/chase_b_side_kick_right_miss", clip -> FoldingSpecials.isPulledRound(clip, true));
        CHASE_ROUND_LEFT_MISS = builder.nextAccessor("biped/skill/chase_b_side_kick_left_miss", clip -> FoldingSpecials.isPulledRound(clip, false));
        CHASE_LOW_MISS = builder.nextAccessor("biped/skill/chase_b_low_circle_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.CHASE_LOW, 0.960F, 0.980F).down()));
        // --- Folding, standing ---
        CHASE_TOP = builder.nextAccessor("biped/skill/chase_b_spinning_top", FoldingSpecials::top);
        CHASE_TOP_MISS = builder.nextAccessor("biped/skill/chase_b_spinning_top_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.CHASE_TOP, 1.320F, 1.360F).down()));
        // --- Step-in, to the side ---
        cartwheelRight = StepInSpecials.cartwheel(builder, "biped/skill/compact_b_side_right", false);
        cartwheelLeft = StepInSpecials.cartwheel(builder, "biped/skill/compact_b_side_left", true);
        KICKED_OVER_RIGHT = builder.nextAccessor("biped/skill/kicked_over_right", clip -> SpecialFalls.kickedOver(clip));
        KICKED_OVER_LEFT = builder.nextAccessor("biped/skill/kicked_over_left", clip -> SpecialFalls.kickedOver(clip));
        // --- Braced in the air ---
        ELBOW_DROP_SHORT = builder.nextAccessor(ELBOW_DROP_SHORT_ID, clip ->
            BracedSpecials.elbowDrop(clip, LEAP_BLEND, 0.130F).setResourceLocation(EpicFightSorcery.MOD_ID, ELBOW_DROP_FILE));
        // The somersault ends in the very picture this one begins with.
        ELBOW_DROP_TURNED = builder.nextAccessor(ELBOW_DROP_TURNED_ID, clip ->
            BracedSpecials.elbowDrop(clip, 0.05F, 0.230F).setResourceLocation(EpicFightSorcery.MOD_ID, ELBOW_DROP_FILE));
        ELBOW_STOMP = builder.nextAccessor("biped/skill/planted_b_air_stomp", BracedSpecials::elbowStomp);
        PRESSED_DOWN = builder.nextAccessor("biped/skill/planted_b_air_stomp_target", SpecialFalls::pressedDown);
        // --- Step-in, with "sneak" held ---
        COUNTER_STANCES = List.of(builder.nextAccessor("biped/skill/compact_b_counter_stance", StepInSpecials::stance),
            builder.nextAccessor("biped/skill/compact_b_counter_stance_brim", StepInSpecials::stance),
            builder.nextAccessor("biped/skill/compact_b_counter_stance_point", StepInSpecials::stance),
            builder.nextAccessor("biped/skill/compact_b_counter_stance_frame", StepInSpecials::stance),
            builder.nextAccessor("biped/skill/compact_b_counter_stance_side", StepInSpecials::stance),
            builder.nextAccessor("biped/skill/compact_b_counter_stance_lean", StepInSpecials::stance));
        COUNTER_ANSWER = builder.nextAccessor("biped/skill/compact_b_counter_barrage", StepInSpecials::answer);
        // --- Step-in, after the last hit and in the air ---
        RISING_UPPERCUT = builder.nextAccessor("biped/skill/compact_b_rising_uppercut", StepInSpecials::uppercut);
        RISING_UPPERCUT_MISS = builder.nextAccessor("biped/skill/compact_b_rising_uppercut_miss", StepInSpecials::risingUppercutMiss);
        AIR_KICK = builder.nextAccessor("biped/skill/compact_b_airborne_kick", StepInSpecials::airKick);
        AIR_KICK_MISS = builder.nextAccessor("biped/skill/compact_b_airborne_kick_miss", StepInSpecials::airKickMiss);
        BENT_OVER = builder.nextAccessor(BENT_OVER_FILE, clip -> SpecialFalls.bounced(clip));
        // --- Plain style, once more ---
        // One long bound: off the rear foot at 0.47, a stamp with the front one at 0.80. With one step he is down at 0.47.
        TWO_HAND_PUSH = builder.nextAccessor("biped/skill/divergent_fist_b_push", clip ->
            PlainSpecials.push(clip, SpecialTiming.of(SpecialPhases.TWO_HAND_PUSH, 0.260F, 0.833F, PlainSpecials.PUSHED, 0.950F, 1.350F), 0.600F, SpecialPaths.endsInFront(0.900F, 1.10F)));
        TWO_HAND_PUSH_NEAR = builder.nextAccessor("biped/skill/divergent_fist_b_push_near", clip ->
            PlainSpecials.push(clip, SpecialTiming.of(SpecialPhases.TWO_HAND_PUSH, 0.260F, 0.500F, PlainSpecials.PUSHED_NEAR, 0.617F, 1.017F), 0.290F,
                SpecialPaths.jumpsAfter(new SpecialPaths.OffTheFloor(0.290F, 0.450F), 0.567F, 1.10F, () -> PlainSpecials.ONE_STEP_FURTHER)));
        TWO_HAND_PUSH_MISS = builder.nextAccessor("biped/skill/divergent_fist_b_push_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.TWO_HAND_PUSH, 0.900F, 0.950F)));
        FLYING_KICK = builder.nextAccessor("biped/skill/divergent_fist_b_turn_kick", clip -> PlainSpecials.flyingKick(clip, null));
        FLYING_KICK_MISS = builder.nextAccessor("biped/skill/divergent_fist_b_turn_kick_miss", clip ->
            catchesHimself(clip, SpecialPhases.FLYING_KICK, 0.620F, 2.000F));
        AXE_KICK = builder.nextAccessor("biped/skill/divergent_fist_b_axe_kick", PlainSpecials::axeKick);
        AXE_KICK_MISS = builder.nextAccessor("biped/skill/divergent_fist_b_axe_kick_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.AXE_KICK, 0.830F, 0.900F)));
        backKickRight = PlainSpecials.backKick(builder, "biped/skill/divergent_fist_b_back_kick_r", false);
        backKickLeft = PlainSpecials.backKick(builder, "biped/skill/divergent_fist_b_back_kick_l", true);
        // --- Whoever a blow from below has met ---
        THROWN_UP = builder.nextAccessor(THROWN_UP_ID, clip ->
            HeavyImpact.throwsTheHeadBack(HeavyImpact.foldsAndWaits(SpecialFalls.staysAtTheFist(SpecialFalls.thrown(clip)), HitKind.SPECIAL)));
        DIES_THROWN_UP = builder.nextAccessor(DIES_THROWN_UP_ID, clip ->
            HeavyImpact.throwsTheHeadBack(HeavyImpact.foldsAndWaits(SpecialFalls.staysAtTheFist(SpecialFalls.diesThrown(clip)), HitKind.SPECIAL)));
        THROWN_LAST = builder.nextAccessor(THROWN_LAST_ID, clip -> HeavyImpact.foldsAndWaits(SpecialFalls.staysAtTheFist(SpecialFalls.thrown(clip)), HitKind.HEAVIEST));
        DIES_THROWN_LAST = builder.nextAccessor(DIES_THROWN_LAST_ID, clip -> HeavyImpact.foldsAndWaits(SpecialFalls.staysAtTheFist(SpecialFalls.diesThrown(clip)), HitKind.HEAVIEST));
        // --- Step-in, to the side ---
        liverRight = StepInSpecials.liverBlow(builder, "biped/skill/compact_b_liver_right", false);
        liverLeft = StepInSpecials.liverBlow(builder, "biped/skill/compact_b_liver_left", true);
        FOLDED_OVER_THE_HOOK = builder.nextAccessor(FOLDED_ID, clip -> new WhipAnimation(clip, SpecialFalls.GIVES_WAY_UNTIL).slowerInALongStun()
            .waitsFolded(SpecialFalls.OVER_THE_FIST, HitKind.SPECIAL).setResourceLocation(EpicFightSorcery.MOD_ID, BENT_OVER_FILE));
        DIES_FOLDED = builder.nextAccessor(DIES_FOLDED_ID, clip -> HeavyImpact.foldsAndWaits(SpecialFalls.staysAtTheFist(SpecialFalls.diesThrown(clip)), HitKind.SPECIAL));
        // --- Step-in, between two hits ---
        KNEE_UP = builder.nextAccessor("biped/skill/compact_b_knee_up", StepInSpecials::kneeUp);
        kneeMiss = builder.nextAccessor("biped/skill/compact_b_knee_up_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.KNEE_UP, 0.780F, 0.860F)));
        REELS_FROM_THE_KNEE = builder.nextAccessor(REELS_ID, clip -> HeavyImpact.throwsTheHeadBack(new WhipAnimation(clip, 0.0F).slowerInALongStun()
            .waitsFolded(SpecialFalls.OVER_THE_FIST, HitKind.SPECIAL)
            .setResourceLocation(Animations.BIPED_HIT_LONG.registryName().getNamespace(), Animations.BIPED_HIT_LONG.registryName().getPath())));
        // --- Whoever is kicked in the back ---
        KICKED_IN_THE_BACK = builder.nextAccessor("biped/skill/kicked_in_the_back", clip -> SpecialFalls.bounced(clip));
        KICKED_IN_THE_BACK_LONG = builder.nextAccessor("biped/skill/kicked_in_the_back_long", clip -> SpecialFalls.bounced(clip));

        // --- Out of a run with somebody near ---
        // Up to 3.2 blocks a foot stands from the first picture on; from there on he comes down on it out of one bound.
        SpecialClips.NEAR.clear();
        SpecialClips.near(SpecialPhases.FLYING_KICK, 6.5F, builder.nextAccessor("biped/skill/divergent_fist_b_turn_kick_nearer", clip -> PlainSpecials.flyingKick(clip, new RunUp.Brakes(0.0F, 0.733F))),
            builder.nextAccessor("biped/skill/divergent_fist_b_turn_kick_near", clip -> PlainSpecials.flyingKick(clip, new RunUp.Brakes(0.270F, 0.733F))));
        SpecialClips.near(SpecialPhases.SLIDE, 5.5F, builder.nextAccessor("biped/skill/compact_b_slide_rush_nearer", clip -> StepInSpecials.slide(clip, new RunUp.Brakes(0.0F, 0.530F))),
            builder.nextAccessor("biped/skill/compact_b_slide_rush_near", clip -> StepInSpecials.slide(clip, new RunUp.Brakes(0.190F, 0.530F))));
        SpecialClips.near(SpecialPhases.DROPKICK, 6.5F, builder.nextAccessor("biped/skill/planted_b_dropkick_drive_nearer", clip -> BracedSpecials.dropkick(clip, new RunUp.Brakes(0.0F, 0.955F))),
            builder.nextAccessor("biped/skill/planted_b_dropkick_drive_near", clip -> BracedSpecials.dropkick(clip, new RunUp.Brakes(0.340F, 0.955F))));
        SpecialClips.near(SpecialPhases.CHASE_RUN, 5.4F, builder.nextAccessor("biped/skill/chase_b_forward_far_nearer", clip -> FoldingSpecials.leapOutOfARun(clip, new RunUp.Brakes(0.0F, 0.480F))),
            builder.nextAccessor("biped/skill/chase_b_forward_far_near", clip -> FoldingSpecials.leapOutOfARun(clip, new RunUp.Brakes(0.170F, 0.480F))));

        // --- Folding, the headbutt that kills ---
        CHASE_HEADBUTT_KILL = builder.nextAccessor("biped/skill/chase_b_headbutt_kill", FoldingSpecials::chaseHeadbuttKill);
        DRIVEN_INTO_THE_FLOOR = builder.nextAccessor("biped/skill/driven_into_the_floor", clip ->
            HeavyImpact.foldsFirst(SpecialFalls.staysAtTheFist(SpecialFalls.dies(new LongHitAnimation(BLEND, clip, Armatures.BIPED))), SpecialFalls.HANGS_AT_THE_BROW, SpecialHit.CHASE_HEADBUTT));

        // --- Whoever a flying body has met ---
        KNOCKED_OVER = builder.nextAccessor(KNOCKED_OVER_ID, clip -> SpecialFalls.staysAtTheFist(SpecialFalls.thrown(clip)));

        // --- Braced, out of a jump ---
        AIR_LARIAT = builder.nextAccessor("biped/skill/planted_b_air_lariat", BracedSpecials::lariat);
        AIR_LARIAT_MISS = builder.nextAccessor("biped/skill/planted_b_air_lariat_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.AIR_LARIAT, 0.940F, 0.980F).down()));
        FLIPPED = builder.nextAccessor(FLIPPED_FILE, clip -> SpecialFalls.turnsOverTheArm(new KnockdownAnimation(BLEND, clip, Armatures.BIPED)));
        // The game takes the dead one away before the clip has him sit up again.
        DIES_FLIPPED = builder.nextAccessor(DIES_FLIPPED_ID, clip ->
            SpecialFalls.turnsOverTheArm(SpecialFalls.dies(new LongHitAnimation(BLEND, clip, Armatures.BIPED).setResourceLocation(EpicFightSorcery.MOD_ID, FLIPPED_FILE))));

        // --- What the specials become with Focus ---
        backKickAwayRight = builder.nextAccessor("biped/skill/divergent_fist_b_back_kick_away_r", clip -> PlainSpecials.backKickAway(clip, false));
        backKickAwayLeft = builder.nextAccessor("biped/skill/divergent_fist_b_back_kick_away_l", clip -> PlainSpecials.backKickAway(clip, true));
        sideSweepRakeRight = builder.nextAccessor("biped/skill/planted_b_clear_rake_r", clip -> BracedSpecials.rakesThemTogether(clip, false));
        sideSweepRakeLeft = builder.nextAccessor("biped/skill/planted_b_clear_rake_l", clip -> BracedSpecials.rakesThemTogether(clip, true));
        AIR_KICK_LUNGE = builder.nextAccessor("biped/skill/compact_b_airborne_kick_lunge", StepInSpecials::airKickLunge);
        KNEE_BLOWS = builder.nextAccessor("biped/skill/compact_b_knee_blows", StepInSpecials::kneeBlows);
        SPRINT_START = builder.nextAccessor("biped/skill/compact_b_sprint_start", StepInSpecials::sprinterStart);
        SPRINT_GONE = builder.nextAccessor("biped/skill/compact_b_sprint_gone", clip -> StepInSpecials.nobodyHitsHim(0.0F, clip));
        SPRINT_BEHIND = builder.nextAccessor("biped/skill/compact_b_sprint_behind", clip -> new ActionAnimation(0.0F, clip, Armatures.BIPED));
        SPRINT_STOP = builder.nextAccessor("biped/skill/compact_b_sprint_stop", StepInSpecials::sprintStop);
        COUNTER_SLIPS_A_SHOT = builder.nextAccessor("biped/skill/compact_b_gone_from_wait", clip -> StepInSpecials.nobodyHitsHim(0.05F, clip));
        COUNTER_LUNGE = builder.nextAccessor("biped/skill/compact_b_far_lunge", StepInSpecials::lungeFromBehind);
        COUNTER_BEHIND_HOOK = builder.nextAccessor("biped/skill/compact_b_behind_hook", StepInSpecials::hookFromBehind);
        KICKED_OFF = builder.nextAccessor("biped/skill/kicked_off_the_floor", SpecialFalls::kickedOff);
        CHASE_TOP_TRAVELS = builder.nextAccessor("biped/skill/chase_b_spinning_top_travels", FoldingSpecials::topTravels);
        CHASE_RUN_OVER = builder.nextAccessor("biped/skill/chase_b_forward_over", FoldingSpecials::leapOverThem);
        CHASE_STOMP_FAR = builder.nextAccessor(CHASE_STOMP_FAR_ID, clip ->
            FoldingSpecials.stomp(clip, StompPath::beginsFar).setResourceLocation(EpicFightSorcery.MOD_ID, CHASE_STOMP_FILE));
        CHASE_NEXT = builder.nextAccessor(CHASE_NEXT_ID, clip ->
            FoldingSpecials.leapToTheNext(clip).setResourceLocation(EpicFightSorcery.MOD_ID, CHASE_FORWARD_FILE));
        DRIVEN_DOWN_ALIVE = builder.nextAccessor(DRIVEN_DOWN_ALIVE_ID, clip -> HeavyImpact.foldsFirst(SpecialFalls.staysAtTheFist(
            SpecialFalls.bounced(clip).setResourceLocation(EpicFightSorcery.MOD_ID, DRIVEN_FILE)), SpecialFalls.HANGS_AT_THE_BROW, SpecialHit.CHASE_HEADBUTT));

        // --- Plain style, with "sneak" held ---
        ANSWER_STANCE = builder.nextAccessor("biped/skill/divergent_fist_b_answer_stance", PlainSpecials::answerStance);
        ANSWER_CATCH = builder.nextAccessor("biped/skill/divergent_fist_b_answer_catch", PlainSpecials::answerCatch);
        RETURN_BLOW_AFTER_THE_CATCH = builder.nextAccessor(RETURN_BLOW_AFTER_ID, clip ->
            PlainSpecials.returnBlowAfterTheCatch(clip).setResourceLocation(EpicFightSorcery.MOD_ID, RETURN_BLOW_FILE));

        // --- Step-in, out of a run in the Zone ---
        ZONE_GLIDE = builder.nextAccessor("biped/skill/compact_b_zone_glide", StepInSpecials::zoneGlide);
        ZONE_BLOW = builder.nextAccessor("biped/skill/compact_b_zone_blow", StepInSpecials::zoneBlow);

        // --- Plain, out of a run in the Zone ---
        ZONE_BREACH = builder.nextAccessor("biped/skill/divergent_fist_b_zone_breach", PlainSpecials::zoneBreach);
        ZONE_BREACH_BLOW = builder.nextAccessor("biped/skill/divergent_fist_b_zone_breach_blow", PlainSpecials::zoneBreachBlow);

        // --- Braced, out of a run in the Zone ---
        ZONE_ROLLER = builder.nextAccessor("biped/skill/planted_b_zone_roller", BracedSpecials::zoneRoller);
        ZONE_ROLLER_BLOW = builder.nextAccessor("biped/skill/planted_b_zone_roller_blow", BracedSpecials::zoneRollerBlow);

        // --- Folding, out of a run in the Zone ---
        ZONE_SHADOW = builder.nextAccessor("biped/skill/chase_b_zone_shadow", FoldingSpecials::zoneShadow);
        ZONE_SHADOW_GONE = builder.nextAccessor("biped/skill/chase_b_zone_shadow_gone", FoldingSpecials::zoneShadowGone);
        ZONE_SHADOW_BLOW = builder.nextAccessor("biped/skill/chase_b_zone_shadow_blow", FoldingSpecials::zoneShadowBlow);
    }

    /** Called once, after every other clip of the mod, for the same reason. */
    static void buildShortEntries(AnimationBuilder builder) {
        // The same kind of clip as the stance, or a dedicated server, on which the tests compare the two, would not read the picture.
        ANSWER_STANCE_SHORT_ENTRY = builder.nextAccessor("biped/skill/divergent_fist_b_answer_stance_short_entry", clip -> new ActionAnimation(0.0F, clip, Armatures.BIPED));
        BRACE_SHORT_ENTRY = builder.nextAccessor("biped/skill/planted_b_brace_short_entry", clip -> new ActionAnimation(0.0F, clip, Armatures.BIPED));
        buildEndingsOfBefore(builder);
    }

    private static void buildEndingsOfBefore(AnimationBuilder builder) {
        FLYING_KICK_MISS_BEFORE = builder.nextAccessor("biped/skill/divergent_fist_b_turn_kick_miss_before", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.FLYING_KICK, 1.181F, 1.433F)));
        SLIDE_MISS_BEFORE = builder.nextAccessor("biped/skill/compact_b_slide_rush_roll_before", clip ->
            StepInSpecials.slideMiss(clip, SpecialTiming.missed(SpecialPhases.SLIDE, 1.343F, 1.383F).movingOn()));
        DROPKICK_MISS_BEFORE = builder.nextAccessor("biped/skill/planted_b_dropkick_drive_miss_before", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.DROPKICK, 1.340F, 1.360F)));
        CHASE_RUN_MISS_BEFORE = builder.nextAccessor("biped/skill/chase_b_forward_far_miss_before", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.CHASE_RUN, 0.880F, 0.900F)));
        FLYING_KICK_BEFORE = builder.nextAccessor("biped/skill/divergent_fist_b_turn_kick_before", clip -> new ActionAnimation(0.0F, clip, Armatures.BIPED));
        SLIDE_KICK_BEFORE = builder.nextAccessor("biped/skill/compact_b_slide_kick_kip_before", clip -> new ActionAnimation(0.0F, clip, Armatures.BIPED));
        DROPKICK_BEFORE = builder.nextAccessor("biped/skill/planted_b_dropkick_drive_before", clip -> new ActionAnimation(0.0F, clip, Armatures.BIPED));
        DROPKICK_CHASE_BEFORE = builder.nextAccessor("biped/skill/planted_b_dropkick_chase_before", clip -> new ActionAnimation(0.0F, clip, Armatures.BIPED));
        CHASE_RUN_BEFORE = builder.nextAccessor("biped/skill/chase_b_forward_far_before", clip -> new ActionAnimation(0.0F, clip, Armatures.BIPED));
    }
}
