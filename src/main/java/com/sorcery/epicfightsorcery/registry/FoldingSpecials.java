package com.sorcery.epicfightsorcery.registry;

import static com.sorcery.epicfightsorcery.registry.SpecialParts.LEAP_BLEND;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.RUNNING_BLEND;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.STONE_FOLLOWS_THE_HEAD;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.body;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.charge;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.fist;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.foot;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.offTheFloor;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.staggers;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.strike;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.struck;

import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.combat.fist.HitSplash;
import com.sorcery.epicfightsorcery.combat.fist.PhaseClock;
import com.sorcery.epicfightsorcery.combat.fist.RunUp;
import com.sorcery.epicfightsorcery.combat.fist.StruckPicture;
import com.sorcery.epicfightsorcery.combat.special.DrivenDown;
import com.sorcery.epicfightsorcery.combat.special.GoesOn;
import com.sorcery.epicfightsorcery.combat.special.LongLeap;
import com.sorcery.epicfightsorcery.combat.special.MissAnimation;
import com.sorcery.epicfightsorcery.combat.special.ShadowStanceAnimation;
import com.sorcery.epicfightsorcery.combat.special.ShadowWay;
import com.sorcery.epicfightsorcery.combat.special.SideAfterDodge;
import com.sorcery.epicfightsorcery.combat.special.SpecialAims;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.combat.special.SpecialTiming;
import com.sorcery.epicfightsorcery.combat.special.StompPath;
import com.sorcery.epicfightsorcery.combat.special.TurnRound;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.ZoneShadowRules;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import javax.annotation.Nullable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.property.MoveCoordFunctions;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation.JointColliderPair;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.api.collider.MultiOBBCollider;
import yesman.epicfight.api.utils.TimePairList;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The special moves of Folding (Trickster for the player): how each clip is put together, and the
 * times in it, in seconds on the clip's own timeline. {@link SorcerySpecials} registers them.
 */
public final class FoldingSpecials {
    private FoldingSpecials() {}

    /** In {@link SorcerySpecials#CHASE_OFF_FAR}: {@link SorcerySpecials#CHASE_RUSH} begins with this picture. */
    public static final float RUSH_BEGINS = 0.830F;
    /** In {@link SorcerySpecials#CHASE_OFF}: he stands. After a hit he would stay there for half a second, so the rush begins here, in the same pose. */
    public static final float LANDS_FROM_THE_FLIP = 0.810F;
    /** Whoever has glided away from a plain flip is up to so many blocks further off than any other leap goes after somebody. */
    private static final float RUSH_CATCHES_UP = 6.0F;
    /** In {@link SorcerySpecials#CHASE_RUSH}: off the floor; the fist is at the enemy; and past him, where {@link SorcerySpecials#CHASE_RUSH_MISS} goes on. */
    public static final float RUSH_TAKES_OFF = 0.620F;
    /** The air is heard while his weight is still going forward, or half of it would be over when he arrives. */
    private static final float RUSH_IS_HEARD = 0.420F;
    private static final float RUSH_ARRIVES = 0.880F;
    static final float RUSH_PAST_HIM = 0.960F;
    /** In {@link SorcerySpecials#CHASE_RUSH}: he is in the pose he hits with, and the fist can meet somebody. */
    private static final float RUSH_STRIKES = 0.800F;

    /** In {@link SorcerySpecials#CHASE_STORM}: seconds at which the seven kicks arrive, right leg first. */
    private static final float[] STORM_KICKS = {0.270F, 0.400F, 0.520F, 0.630F, 0.730F, 0.820F, 0.955F};
    /** Seconds before and after that in which a kick can meet somebody. */
    private static final float STORM_KICK_WINDOW = 0.03F;
    /** In {@link SorcerySpecials#CHASE_STORM}: the somersault has begun, the heel arrives, and he is down on the floor. */
    private static final float STORM_TURNS_OVER = 1.055F;
    private static final float STORM_HEEL = 1.508F;
    private static final float STORM_FLOOR = 1.597F;
    /** In {@link SorcerySpecials#CHASE_STORM}: two kicks have met nobody, {@link SorcerySpecials#CHASE_STORM_MISS} goes on from this picture. */
    static final float STORM_MISSED = 0.450F;
    /** In {@link SorcerySpecials#CHASE_STORM_HOP}: by so much every picture from the first kick on comes later, and until then his foot is down. */
    static final float STORM_HOP_TAKES = 0.150F;
    static final float STORM_HOP_LEAVES = 0.175F;
    /** Where he is drawn round the enemy, from the first kick to the floor. */
    private static final List<SpecialPaths.Beside> STORM_PLACES = List.of(new SpecialPaths.Beside(0.270F, 0.99F, 0.74F),
        new SpecialPaths.Beside(0.520F, 1.01F, 0.86F), new SpecialPaths.Beside(0.820F, 1.03F, 1.02F), new SpecialPaths.Beside(0.955F, 1.07F, 1.02F),
        new SpecialPaths.Beside(1.106F, 1.20F, 1.38F), new SpecialPaths.Beside(1.218F, 1.10F, 1.70F), new SpecialPaths.Beside(1.329F, 0.82F, 1.76F),
        new SpecialPaths.Beside(1.429F, 0.75F, 1.58F), new SpecialPaths.Beside(1.531F, 0.52F, 1.04F), new SpecialPaths.Beside(STORM_FLOOR, 0.39F, 0.0F));
    /** In {@link SorcerySpecials#CHASE_FORWARD} and {@link SorcerySpecials#CHASE_START}: the kick is over; with nobody hit, {@link SorcerySpecials#CHASE_MISS} goes on from here. */
    static final float FORWARD_KICKED = 0.467F;
    static final float START_KICKED = 0.827F;
    /** The same in {@link SorcerySpecials#CHASE_UP}, {@link SorcerySpecials#CHASE_DOWN}, {@link SorcerySpecials#CHASE_ROUND_RIGHT}, {@link SorcerySpecials#CHASE_ROUND_LEFT} and {@link SorcerySpecials#CHASE_LOW}. */
    static final float UP_KICKED = 0.342F;
    static final float DOWN_KICKED = 0.640F;
    static final float ROUND_KICKED = 1.020F;
    static final float LOW_SWEPT = 0.540F;
    /** In {@link SorcerySpecials#CHASE_HEADBUTT}: the head has swung through; with nobody hit, {@link SorcerySpecials#CHASE_HEADBUTT_MISS} goes on from here. */
    static final float HEADBUTT_SWUNG = 0.620F;
    /** In {@link SorcerySpecials#CHASE_HEADBUTT_KILL}: the dead one hits the floor. */
    private static final float HEADBUTT_HITS_THE_FLOOR = 0.150F;
    /** In {@link SorcerySpecials#CHASE_STOMP}: feet and fists meet the floor; and what he does next begins in the second picture. */
    private static final float STOMP_LANDS = StompPath.LANDS;
    static final float STOMP_LANDED = 0.790F;
    /** The picture of the fall that waits for the floor. */
    private static final float STOMP_WAITS = 0.597F;
    /** Blocks the fall into the spinning top goes further than drawn at most: more would look like flying. */
    private static final float HEAVY_CATCHES_UP = 1.5F;
    /** In {@link SorcerySpecials#CHASE_TOP}: seconds at which a leg goes past whoever stands in front, when the last kick arrives, and when it is over. */
    private static final float[] TOP_KICKS = {0.960F, 1.140F, 1.280F, 1.400F, 1.520F};
    private static final float TOP_KICK_WINDOW = 0.05F;
    /** In {@link SorcerySpecials#CHASE_TOP}: he has drawn his legs in for the last turn. */
    private static final float TOP_GATHERS = 1.700F;
    private static final float TOP_LAST_KICK = 1.900F;
    static final float TOP_IS_OVER = 1.950F;
    /** In {@link SorcerySpecials#CHASE_ROUND_RIGHT} and {@link SorcerySpecials#CHASE_ROUND_LEFT}: the sole is at the enemy's back. */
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
    /**
     * The leap out of a run carries all of him against the enemy: whoever is in front of his body is met too, down to the floor under him,
     * where the foot alone passed over the lowest and beside the narrow ones. As {@code SorceryStyleHits.BEHIND_THE_KNEE}. At the root the
     * box stands upright and faces where the player does, however the clip turns his body: 1.05 to each side, and its middle 0.55 ahead.
     */
    private static final Collider BEHIND_THE_FOOT = new MultiOBBCollider(3, 1.05D, 1.0D, 0.75D, 0.0D, 0.30D, -0.55D);
    private static final double LEAP_MEETS_BESIDE = 1.2;

    /** The head: its joint is the neck, and the box reaches a little over the forehead. As big as a fist's. */
    private static final Collider HEAD = new MultiOBBCollider(3, 0.4D, 0.4D, 0.4D, 0.0D, 0.25D, 0.0D);

    /**
     * The whole leg of the low sweep, from the knee joint on. It reaches 1.5 blocks from the player in front of him
     * and 2.0 behind, 0.8 further than the drawn shoe: a hit pushes the enemies apart, and the sweep is for all of
     * them (0.3 of it is the author's wish). It is longer and not thicker, so that it stays low.
     */
    private static final Collider SWEEPING_LEG = new MultiOBBCollider(5, 0.35D, 0.75D, 0.35D, 0.0D, 0.5D, 0.0D);

    /**
     * Down on his hands, off the floor from 0.285 to 0.455, and as the front foot stamps the back that was bent like a bow
     * drives the forehead up. It goes on from the picture in which hit 4 is held.
     */
    static SpecialAnimation chaseHeadbutt(AnimationAccessor<SpecialAnimation> clip) {
        return HitSplash.cracksTheFloor(
            leap(clip, SpecialHit.CHASE_HEADBUTT, SpecialTiming.of(SpecialPhases.CHASE_HEADBUTT, 0.240F, 0.530F, HEADBUTT_SWUNG, 0.950F, 1.030F), 0.24F, 0.530F,
                SpecialPaths.jumpsAfter(new SpecialPaths.OffTheFloor(0.285F, 0.455F), 0.560F, 0.87F, SorceryConfig.SPECIAL::chaseCatchUp),
                JointColliderPair.of(body().head, HEAD)),
            0.460F, 0.2, SorceryConfig.SPECIAL.headbuttCrack::get, STONE_FOLLOWS_THE_HEAD);
    }

    /**
     * A hop up out of any height with one tight roll, head first; then he hangs there like a frog, knees wide and arms up, and
     * drops ({@link StompPath}). The floor breaks and the enemy is hit in one moment. He can aim until the roll is over.
     */
    static SpecialAnimation chaseStomp(AnimationAccessor<SpecialAnimation> clip) {
        return stomp(clip, StompPath::begins);
    }

    /** @param begins what his own client finds out about the way when the clip begins */
    static SpecialAnimation stomp(AnimationAccessor<SpecialAnimation> clip, BiConsumer<LivingEntityPatch<?>, AssetAccessor<? extends StaticAnimation>> begins) {
        AnimationEvent.E0 findsHisWay = (patch, self, params) -> begins.accept(patch, self);
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.CHASE_STOMP, 0.499F, STOMP_LANDS, STOMP_LANDED, 1.040F, 1.120F).down();
        return struck(StruckPicture.DOWN, new SpecialAnimation(LEAP_BLEND, clip, timing, List.of(SpecialHit.CHASE_STOMP), SpecialAims::stomp,
            SpecialPaths.waitsForTheFloor(STOMP_WAITS, STOMP_LANDS), strike(timing, 0.0F, 0.454F, STOMP_LANDS, fist(body().toolR), fist(body().toolL))))
            .movedBy(StompPath::goes, STOMP_LANDED)
            .addEvents(StaticAnimationProperty.ON_BEGIN_EVENTS, AnimationEvent.SimpleEvent.create(findsHisWay, AnimationEvent.Side.LOCAL_CLIENT));
    }

    static MissAnimation chaseHeadbuttKill(AnimationAccessor<MissAnimation> clip) {
        // He stands open on his hands, and the next move may come. From there he shoves himself off and stands up.
        float open = 0.460F;
        PhaseClock.Moments drawn = new PhaseClock.Moments(PhaseClock.Start.AT_ONCE, 0.0F, 0.0F, 0.0F, open, 1.000F);
        MissAnimation down = new MissAnimation(clip, open, false, patch -> {
            float endlag = SorceryConfig.SPECIAL.lengths(SpecialPhases.CHASE_HEADBUTT).endlagHit();
            return new PhaseClock(drawn, new PhaseClock.Lengths(0.0F, 0.0F, endlag, endlag, endlag), BlowOutcome.HIT, SorceryConfig.STYLE.hitPauseSeconds.get().floatValue());
        });
        down.addEvents(AnimationEvent.InTimeEvent.create(HEADBUTT_HITS_THE_FLOOR, (AnimationEvent.E0) (patch, self, params) -> {
            if (patch instanceof ServerPlayerPatch player) {
                DrivenDown.meetsTheFloor(player);
            }
        }, AnimationEvent.Side.SERVER));
        return down.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
    }

    static SpecialAnimation leapOutOfARun(AnimationAccessor<SpecialAnimation> clip, @Nullable RunUp.Brakes brakes) {
        RunUp run = charge(SpecialPhases.CHASE_RUN, 1.05F, 0.480F, 0.760F).lookingAside(LEAP_MEETS_BESIDE).braking(brakes);
        return leap(clip, SpecialHit.CHASE_START, startsTheChase(SpecialPhases.CHASE_RUN, 0.400F, 1.327F, 1.600F), 0.40F, 0.727F, run.way(), foot(body().legR),
            JointColliderPair.of(body().rootJoint, BEHIND_THE_FOOT)).outOfASprint(run).goesOnWith(GoesOn.LEAP)
            .endedBefore(SorcerySpecials.CHASE_RUN_BEFORE, START_KICKED, 0.0F);
    }

    /** In {@link SorcerySpecials#CHASE_RUN_OVER} everything from the kick on comes so much later than in {@link SorcerySpecials#CHASE_RUN}. */
    private static final float OVER_TAKES_LONGER = 0.1833F;
    static final float OVER_KICKED = START_KICKED + OVER_TAKES_LONGER;

    /**
     * The same leap with Focus. He turns to the one he looks at at the press and flies at him alone, higher, for he goes over everybody in between, and longer:
     * half as far again. The way in the air is worked out ({@link LongLeap}), up to the take-off and after the kick it is as drawn.
     */
    static SpecialAnimation leapOverThem(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.CHASE_RUN_OVER, 0.400F, 0.400F, OVER_KICKED, 1.327F + OVER_TAKES_LONGER, 1.600F + OVER_TAKES_LONGER);
        SpecialAnimation over = leap(clip, SpecialHit.CHASE_START, SpecialAims::kickOnlyHim, timing, 0.0F, 0.727F + OVER_TAKES_LONGER, MoveCoordFunctions.RAW_COORD,
            foot(body().legR)).endedBefore(SorcerySpecials.CHASE_RUN_BEFORE, OVER_KICKED, OVER_TAKES_LONGER);
        return over.addProperty(ActionAnimationProperty.COORD_GET, LongLeap::goes)
            .addProperty(ActionAnimationProperty.NO_GRAVITY_TIME, TimePairList.create(LongLeap.TAKES_OFF, LongLeap.ARRIVES));
    }

    /** The leap forward at an enemy who was chosen for it: he is looked at before the first picture, and the way may be as long as he can be away. */
    static SpecialAnimation leapToTheNext(AnimationAccessor<SpecialAnimation> clip) {
        return leap(clip, SpecialHit.CHASE_FORWARD, SpecialAims::kickOnlyHim, SpecialTiming.of(SpecialPhases.CHASE_LEAP, 0.100F, 0.317F, FORWARD_KICKED, 0.600F, 0.650F),
            0.0F, 0.367F, SpecialPaths.fittedTo(0.400F, 1.05F, () -> SorceryConfig.STRENGTHENED.nextEnemyBlocks.get().floatValue()), foot(body().legR));
    }

    static MissAnimation fliesPast(AnimationAccessor<MissAnimation> clip, SpecialPhases phases) {
        return staggers(clip, SpecialTiming.missed(phases, 0.860F, 0.880F));
    }

    /** The leap that opens the chase, from standing and out of a run. */
    static SpecialTiming startsTheChase(SpecialPhases phases, float strikes, float stands, float next) {
        return SpecialTiming.of(phases, 0.400F, strikes, START_KICKED, stands, next);
    }

    /**
     * A leap of the Trickster's chase. Like the dropkick it lifts the player: the file has a track for the
     * way ("Coord"). When its kick has landed and he is down, he is soon free, so that the next leap can
     * follow.
     *
     * @param commits from here on the player cannot turn any more
     * @param opens   the hit window
     * @param way     fits the way up to the kick to where the enemy is
     */
    static SpecialAnimation leap(AnimationAccessor<SpecialAnimation> clip, SpecialHit hit, SpecialTiming timing, float commits, float opens,
                                         MoveCoordFunctions.MoveCoordSetter way, JointColliderPair... limbs) {
        return leap(clip, hit, null, timing, commits, opens, way, limbs);
    }

    /** @param aim who is hit; null = whoever the limb touches */
    static SpecialAnimation leap(AnimationAccessor<SpecialAnimation> clip, SpecialHit hit, @Nullable SpecialAnimation.Aim aim, SpecialTiming timing,
                                         float commits, float opens, MoveCoordFunctions.MoveCoordSetter way, JointColliderPair... limbs) {
        SpecialAnimation leap = new SpecialAnimation(LEAP_BLEND, clip, timing, List.of(hit), aim,
            strike(timing, 0.0F, commits, opens, limbs));
        // The leap down begins in the air, about a jump above the floor, so for it an edge is that much deeper.
        return offTheFloor(leap, way, hit == SpecialHit.CHASE_DOWN ? 4.0 : 2.5);
    }

    /**
     * He hangs in front of the enemy and kicks him seven times, left and right, high and low, pushes off his face into a
     * somersault and comes down on him with the heel. Nothing pulls him to the floor before that. All eight blows meet the same
     * enemy, with Focus also those beside him ({@link SpecialAims#kickInAStorm}), and on his way he stays with him, however he gives way.
     *
     * @param later  seconds by which everything comes later than in {@link SorcerySpecials#CHASE_STORM}
     * @param leaves seconds until he is off the floor
     */
    static SpecialAnimation storm(AnimationAccessor<SpecialAnimation> clip, SpecialTiming timing, float later, float leaves) {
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
            new SpecialAnimation(LEAP_BLEND, clip, timing, List.copyOf(hits), SpecialAims::kickInAStorm, strikes.toArray(Phase[]::new))
                .protectedAsOnTheCardOf(SpecialMove.CHASE_STORM));
        storm.addProperty(ActionAnimationProperty.NO_GRAVITY_TIME, TimePairList.create(0.0F, later + STORM_FLOOR));
        List<SpecialPaths.Beside> places = STORM_PLACES.stream()
            .map(place -> new SpecialPaths.Beside(later + place.time(), place.gap(), place.above())).toList();
        return offTheFloor(storm, SpecialPaths.goesAlongWith(places, leaves, SorceryConfig.SPECIAL::chaseCatchUp, Float.MAX_VALUE), 4.0);
    }

    /**
     * The rush back at whom he has just pushed off. He draws the fist back and stands until the floor breaks under him; from
     * there he flies in the pose he hits with. Only the way from there to
     * the enemy is made longer or shorter. He flies past him on the left and stops behind him. Nothing is blended into it.
     */
    static SpecialAnimation rush(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.CHASE_RUSH, RUSH_TAKES_OFF, RUSH_STRIKES, RUSH_PAST_HIM, 1.280F, 1.710F);
        SpecialAnimation rush = new SpecialAnimation(0.0F, clip, timing, List.of(SpecialHit.CHASE_RUSH), SpecialAims::strikeInTheRush,
            strike(timing, 0.0F, RUSH_TAKES_OFF, RUSH_STRIKES, fist(body().toolR))).protectedAsOnTheCardOf(SpecialMove.CHASE_OFF);
        rush.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, SpecialPaths.jumpsAfter(
                new SpecialPaths.OffTheFloor(RUSH_TAKES_OFF, RUSH_ARRIVES), RUSH_ARRIVES, 0.93F, () -> SorceryConfig.SPECIAL.chaseCatchUp() + RUSH_CATCHES_UP))
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        rush.addEvents(AnimationEvent.InTimeEvent.create(RUSH_IS_HEARD, Animations.ReusableSources.PLAY_SOUND, AnimationEvent.Side.SERVER)
            .params(SorcerySounds.SWING_RUSH.get()));
        return HitSplash.cracksTheFloor(rush, RUSH_TAKES_OFF, -0.3, () -> 1.6);
    }

    /**
     * The answer to a raised shield: a very short step out of the line, one low bound in a bow all
     * the way round the enemy, and behind him, on the foot that lands, he unwinds; the outer leg goes round on the outside, in one
     * big circle, and the sole ends in the middle of his back. It goes through a shield as well. In the short step no blow finds him; in the turn every hit
     * breaks it off. The way is fitted so that he ends one block straight behind the enemy, however near that one stood; how
     * far he swings out to the side is part of the drawing ({@link SpecialPaths#mayGoRound} asks for room).
     *
     * @param leg        the knee of the leg that kicks
     * @param toTheRight of the enemy
     */
    static SpecialAnimation round(AnimationAccessor<SpecialAnimation> clip, Joint leg, boolean toTheRight) {
        // He stands only after TurnRound has turned the body.
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.CHASE_ROUND, 0.130F, 0.900F, ROUND_KICKED, 1.120F, 1.570F);
        SpecialAnimation round = struck(StruckPicture.BEHIND, new SpecialAnimation(LEAP_BLEND, clip, timing, List.of(SpecialHit.CHASE_ROUND), null,
            strike(timing, 0.0F, 0.10F, timing.strikes(), foot(leg)))).slipsBlows(ROUND_SLIPS_FROM, ROUND_SLIPS_UNTIL);
        MoveCoordFunctions.MoveCoordSetter way =
            SpecialPaths.jumpsAfter(ROUND_STEP, ROUND_KICK_ARRIVES, -SpecialPaths.BEHIND_THE_ENEMY, SorceryConfig.SPECIAL::chaseCatchUp);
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
     * When body and view turn in the clip of the way round. On the right of the enemy he turns to his left. Both turn to where the
     * enemy really is, and the view stays on him all the way (the move held him so fast that he could not turn).
     * Only with nobody there does the view wait until he has whirled and then go as far as the drawing.
     */
    private static TurnRound.Turn turnsRound(boolean toTheRight) {
        return new TurnRound.Turn(1.060F, toTheRight ? -ROUND_TURNS : ROUND_TURNS, 0.740F, 1.110F, 45.0F);
    }

    /** The leg does not stop: it pulls him round once more, comes down far outside, and he sits down into it. Body and view turn at the moment they would have. */
    static MissAnimation isPulledRound(AnimationAccessor<MissAnimation> clip, boolean toTheRight) {
        MissAnimation pulled = staggers(clip, SpecialTiming.missed(SpecialPhases.CHASE_ROUND, 1.080F, 1.130F));
        TurnRound.addTo(pulled, turnsRound(toTheRight).seenFrom(ROUND_KICKED));
        return pulled;
    }

    /** Down on his hands, and the straight leg goes once round him. Each enemy is hit when it passes him, and only once. */
    static SpecialAnimation sweep(AnimationAccessor<SpecialAnimation> clip) {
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
    static SpecialAnimation top(AnimationAccessor<SpecialAnimation> clip) {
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
            .protectedAsOnTheCardOf(SpecialMove.CHASE_TOP);
        MoveCoordFunctions.MoveCoordSetter way = SpecialPaths.jumpsAfter(new SpecialPaths.OffTheFloor(timing.loads(), 0.790F), 0.800F, 1.10F,
            () -> Math.min(HEAVY_CATCHES_UP, SorceryConfig.SPECIAL.chaseCatchUp()));
        top.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way);
        top.addProperty(ActionAnimationProperty.COORD_SET_TICK, way);
        top.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return top;
    }

    /** In {@link SorcerySpecials#CHASE_TOP}: up to this picture he turns on the spot; {@link SorcerySpecials#CHASE_TOP_TRAVELS} begins with it. */
    public static final float TOP_SETS_OUT = 0.950F;
    /** In {@link SorcerySpecials#CHASE_TOP_TRAVELS}: the quick kicks, the last one, and with nobody met {@link SorcerySpecials#CHASE_TOP_MISS} goes on. */
    private static final float[] TRAVEL_KICKS = {0.100F, 0.300F, 0.485F, 0.710F, 0.865F, 1.030F};
    private static final float TRAVEL_GATHERS = 1.317F;
    private static final float TRAVEL_LAST_KICK = 1.517F;
    public static final float TRAVEL_IS_OVER = 1.567F;
    /** The same: up to here he steers. Then both hands stand, and he turns on the spot for the last kick. */
    private static final float TRAVEL_STEERS = 1.300F;

    /**
     * The top on its way through the crowd, from hand to hand, so that none of them slides. He goes where the player looks. Every kick meets whoever is round
     * him at that moment; whom he has passed gets no more, and the last one is for those at the end. Nothing breaks him off, but what hits him hurts him.
     */
    static SpecialAnimation topTravels(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.goesOn(SpecialPhases.CHASE_TOP, TRAVEL_IS_OVER, 1.897F, 1.957F);
        List<SpecialHit> hits = new ArrayList<>();
        List<Phase> strikes = new ArrayList<>();
        JointColliderPair[] feet = {foot(body().legR), foot(body().legL)};
        float begins = 0.0F;
        for (int kick = 0; kick < TRAVEL_KICKS.length; kick++) {
            float at = TRAVEL_KICKS[kick];
            float ends = kick + 1 < TRAVEL_KICKS.length ? (at + TOP_KICK_WINDOW + TRAVEL_KICKS[kick + 1]) / 2.0F : TRAVEL_GATHERS;
            strikes.add(new Phase(begins, begins, at, at + TOP_KICK_WINDOW, ends, ends, InteractionHand.MAIN_HAND, feet));
            hits.add(SpecialHit.CHASE_TOP_KICK);
            begins = ends;
        }
        strikes.add(strike(timing, begins, begins, TRAVEL_LAST_KICK, feet));
        hits.add(SpecialHit.CHASE_TOP);
        SpecialAnimation top = new SpecialAnimation(0.0F, clip, timing, List.copyOf(hits), SpecialAims::kickEverybodyRound, strikes.toArray(Phase[]::new))
            .steersUntil(TRAVEL_STEERS);
        top.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD);
        top.addProperty(ActionAnimationProperty.COORD_SET_TICK, null);
        top.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return top;
    }

    /** In {@link SorcerySpecials#ZONE_SHADOW}: blocks to the middle of whoever is in his way at which the run-in stops. */
    private static final float SHADOW_BRAKES_BEFORE = 1.6F;
    /** Blocks to the middle of the picked one where he comes out, and where he stands when the fist arrives. */
    private static final double SHADOW_COMES_OUT = 2.18;
    private static final double SHADOW_STRIKES_FROM = 1.05;
    /** Blocks in a tick, in the last step: whoever backs off is reached, and whoever runs is not. */
    private static final double SHADOW_STEP = 0.35;
    private static final float SHADOW_HIT_WINDOW = 0.030F;

    /**
     * In the Zone in place of the leap: two steps take the run out, he sinks over the front leg with the fingers of one hand on the floor and the other arm high
     * behind him, and charges. Then the back leg throws him off, low.
     */
    static ShadowStanceAnimation zoneShadow(AnimationAccessor<ShadowStanceAnimation> clip) {
        ShadowStanceAnimation stance = new ShadowStanceAnimation(RUNNING_BLEND, clip);
        stance.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, SpecialPaths.stopsInFront(MoveCoordFunctions.RAW_COORD, SHADOW_BRAKES_BEFORE, LivingEntity::isAlive))
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return stance;
    }

    /** Three long steps, of which three moments are to be seen. The drawing is played as long as {@code special.phases.zoneShadow} says he is gone. */
    static ActionAnimation zoneShadowGone(AnimationAccessor<ActionAnimation> clip) {
        ActionAnimation gone = StepInSpecials.nobodyHitsHim(0.0F, clip);
        gone.addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, (playing, patch, speed, before, now) ->
                ZoneShadowRules.IS_GONE_FOR / Math.max(0.05F, SorceryConfig.SPECIAL.lengths(SpecialPhases.ZONE_SHADOW).attack()))
            .addProperty(ActionAnimationProperty.MOVE_VERTICAL, true)
            .addProperty(ActionAnimationProperty.NO_GRAVITY_TIME, TimePairList.create(0.0F, Float.MAX_VALUE))
            .addProperty(ActionAnimationProperty.COORD_GET, ShadowWay.toHim(clip, SHADOW_COMES_OUT));
        return gone;
    }

    /** He is there again and takes one long low step; the front leg opens under him, and the fist comes from beside the knee up into the body. */
    static SpecialAnimation zoneShadowBlow(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.goesOn(SpecialPhases.ZONE_SHADOW, ZoneShadowRules.HITS + SHADOW_HIT_WINDOW, 0.620F, 1.620F);
        SpecialAnimation blow = new SpecialAnimation(0.0F, clip, timing, List.of(SpecialHit.ZONE_SHADOW), SpecialAims::kickOnlyHim,
            strike(timing, 0.0F, 0.0F, ZoneShadowRules.HITS - SHADOW_HIT_WINDOW, fist(body().toolR)));
        blow.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, MoveCoordFunctions.RAW_COORD)
            .addProperty(ActionAnimationProperty.COORD_GET, ShadowWay.upToHim(clip, SHADOW_STRIKES_FROM, ZoneShadowRules.HITS, SHADOW_STEP));
        return blow;
    }
}
