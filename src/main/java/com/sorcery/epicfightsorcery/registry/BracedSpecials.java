package com.sorcery.epicfightsorcery.registry;

import static com.sorcery.epicfightsorcery.registry.SpecialParts.BLEND;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.RUNNING_BLEND;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.body;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.charge;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.endsTurned;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.fist;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.foot;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.stopsAtEdges;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.strike;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.struck;

import com.sorcery.epicfightsorcery.combat.fist.HitSplash;
import com.sorcery.epicfightsorcery.combat.fist.RunUp;
import com.sorcery.epicfightsorcery.combat.fist.StruckPicture;
import com.sorcery.epicfightsorcery.combat.special.AirDrop;
import com.sorcery.epicfightsorcery.combat.special.ChargeAheadAnimation;
import com.sorcery.epicfightsorcery.combat.special.Lariat;
import com.sorcery.epicfightsorcery.combat.special.LariatRules;
import com.sorcery.epicfightsorcery.combat.special.MissAnimation;
import com.sorcery.epicfightsorcery.combat.special.SideAfterDodge;
import com.sorcery.epicfightsorcery.combat.special.SpecialAims;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.combat.special.SpecialTiming;
import com.sorcery.epicfightsorcery.combat.special.TurnRound;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.ZoneRoller;
import com.sorcery.epicfightsorcery.combat.special.ZoneRollerRules;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.List;
import javax.annotation.Nullable;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.property.MoveCoordFunctions;
import yesman.epicfight.api.animation.types.AttackAnimation.JointColliderPair;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.api.collider.MultiOBBCollider;

/**
 * The special moves of Braced (Powerhouse for the player): how each clip is put together, and the
 * times in it, in seconds on the clip's own timeline. {@link SorcerySpecials} registers them.
 */
public final class BracedSpecials {
    private BracedSpecials() {}

    /** In {@link SorcerySpecials#DROPKICK}: the kick is over, and with nobody hit {@link SorcerySpecials#DROPKICK_MISS} goes on from this picture. */
    static final float DROPKICK_MISSED = 1.560F;
    /** In {@link SorcerySpecials#DROPKICK}: he has rolled onto his feet and is not up yet, and {@link SorcerySpecials#DROPKICK_CHASE} begins with this picture. */
    public static final float CHASE_FOLLOWS = 2.240F;
    /** In {@link SorcerySpecials#HAMMER}: both hands are on the floor, and the blow is over. */
    static final float HAMMER_STRUCK = 0.630F;
    /** In {@link SorcerySpecials#DROPKICK_CHASE}: every picture of that blow comes so much later than in {@link SorcerySpecials#HAMMER}. */
    static final float CHASE_TAKES_LONGER = 0.400F;
    /** In the same clip: he is in the air already, in the middle of the long bound. */
    public static final float CHASE_IN_THE_BOUND = 0.460F;
    /** In the same clip: from here on his direction stays. */
    public static final float CHASE_RAISES_HIS_FISTS = 0.700F;
    /** So far in front of the enemy's middle he stands when both hands come down, as drawn. */
    private static final float HAMMER_STAND_OFF = 1.0F;
    /** In {@link SorcerySpecials#AIR_LARIAT}: the arm is at the neck of whoever stands where the clip expects him. */
    private static final float NECK_ON_THE_ARM = 0.505F;
    /** In {@link SorcerySpecials#GROUND_BLOW}: he is still down on his fists, and all its endings begin in this picture. */
    public static final float GROUND_BLOW_ENDS = 1.200F;
    /** In {@link SorcerySpecials#ELBOW_DROP}: the whole body lies flat; both its endings begin in this picture. */
    public static final float ELBOW_DROP_ENDS = 0.685F;
    /** In {@link SorcerySpecials#ELBOW_STOMP}: he comes down on the head; he may go over into the drop without a somersault; and he has turned over. */
    public static final float ELBOW_STOMP_COMES_DOWN = 0.290F;
    public static final float ELBOW_STOMP_WITHOUT_A_TURN = 1.100F;
    public static final float ELBOW_STOMP_TURNED_OVER = 1.720F;
    /** In {@link SorcerySpecials#SHOULDER_SHOVE}: the shoulder has gone through; with nobody hit, {@link SorcerySpecials#SHOULDER_SHOVE_MISS} goes on from here. */
    static final float SHOVE_THROUGH = 0.460F;
    /** In {@link SorcerySpecials#SIDE_SWEEP_RIGHT} and {@link SorcerySpecials#SIDE_SWEEP_LEFT}: the arm is behind him; with nobody hit, the ending goes on from here. */
    static final float SWEPT = 0.740F;
    /** One big step takes him round the enemy by about so much, and he turns to him by as much. */
    public static final float SWEEP_TURNS = 45.0F;
    /** In the clip of the sweep: his body turns by as much ({@link TurnRound}). */
    public static final float SWEEP_TURNS_BODY = 0.760F;
    /** In {@link SorcerySpecials#BRACE_ANSWER_STRIKE}: the fist is through; with nobody hit, the ending goes on from here. */
    static final float ANSWERED = 0.740F;
    /** In the same clip: the fist is where it strikes. */
    public static final float ANSWER_LANDS = 0.690F;
    /** In {@link SorcerySpecials#BRACE}: he has set himself, and he lets go. */
    public static final float BRACE_IS_SET = 0.260F;
    /** In the same clip: he has stamped, risen again and stands. From here on nothing but his breath moves. */
    public static final float BRACE_STANDS = 0.665F;
    public static final float BRACE_LETS_GO = 1.200F;
    /** In the clip of the sweep: with Focus the hand bites here, and the rake goes on from this picture. */
    public static final float RAKE_BITES = 0.750F;
    /** In the clip of the rake: the hips begin to pull, and the other arm has closed the heap. */
    public static final float RAKE_PULLS = 0.050F;
    public static final float RAKE_CLOSES = 0.300F;
    /** Out of the stand into the blow that meets it: it must be seen at once. */
    private static final float STRUCK_BLEND = 0.05F;

    /** The shoulder and the upper arm: the joint is the shoulder, and the arm hangs down along the body when he shoves. */
    private static final Collider SHOULDER = new MultiOBBCollider(3, 0.45D, 0.45D, 0.45D, 0.0D, 0.1D, 0.0D);

    /** In {@link SorcerySpecials#ZONE_ROLLER}: blocks to the middle of whoever stops him. In the blow: where that one stands when the fists arrive. */
    private static final float ROLLER_STANDS_OFF = 1.45F;
    private static final float ROLLER_STRIKES_FROM = 1.15F;
    private static final float ROLLER_HIT_WINDOW = 0.030F;

    /** In the Zone in place of the dropkick: he stamps, goes down behind the shoulder and runs, through everybody but those who stop him ({@code combat/special/ZoneRoller}). */
    static ChargeAheadAnimation zoneRoller(AnimationAccessor<ChargeAheadAnimation> clip) {
        ChargeAheadAnimation run = new ChargeAheadAnimation(RUNNING_BLEND, clip, SpecialPhases.ZONE_ROLLER, ZoneRollerRules.STANCE, ZoneRollerRules.ENDS);
        MoveCoordFunctions.MoveCoordSetter way = SpecialPaths.runsInTheZone(ZoneRollerRules.WAY, SorceryConfig.STRENGTHENED.zoneRollerBlocks, ROLLER_STANDS_OFF,
            other -> !ZoneRoller.letsHimThrough(other));
        run.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, way)
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return run;
    }

    /** His foot stops him, the heap runs on a little, he sits back, and both fists come out of the legs and the hips. */
    static SpecialAnimation zoneRollerBlow(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.goesOn(SpecialPhases.ZONE_ROLLER, ZoneRollerRules.HITS + ROLLER_HIT_WINDOW, 0.840F, 1.700F);
        return stopsAtEdges(new SpecialAnimation(0.0F, clip, timing, List.of(SpecialHit.ZONE_ROLLER), SpecialAims::strikeTheHeap,
            strike(timing, 0.0F, 0.0F, ZoneRollerRules.HITS - ROLLER_HIT_WINDOW, fist(body().toolR), fist(body().toolL))
                .addProperty(AttackPhaseProperty.SWING_SOUND, SorcerySounds.SWING_MASSIVE_HEAVY.get())),
            SpecialPaths.endsInFront(ZoneRollerRules.HITS, ROLLER_STRIKES_FROM));
    }

    /** Goes on from the picture in which he is down on his fists: he sinks, steps and tears upward. */
    static SpecialAnimation groundWave(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.GROUND_WAVE, 0.200F, 0.375F, 0.475F, 0.500F, 0.875F);
        return struck(StruckPicture.UP, new SpecialAnimation(0.0F, clip, timing, List.of(SpecialHit.GROUND_BLOW), SpecialAims::tearOutTheWave,
            strike(timing, 0.0F, 0.0F, 0.375F, fist(body().toolR), fist(body().toolL))).protectedAsOnTheCardOf(SpecialMove.GROUND_BLOW))
            .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, null);
    }

    /** Out of the pose of the last hit. That hit has thrown the enemy back, and a short heavy leap takes the Powerhouse after him. */
    static SpecialAnimation hammerAfterTheSeries(AnimationAccessor<SpecialAnimation> clip) {
        float topOfTheSwing = 0.455F;
        return hammer(clip, BLEND, SpecialPhases.HAMMER, SpecialHit.HAMMER, topOfTheSwing, topOfTheSwing, 0.0F,
            SpecialPaths.jumpsAfter(new SpecialPaths.OffTheFloor(0.200F, 0.500F), 0.600F, HAMMER_STAND_OFF, SorceryConfig.SPECIAL::hammerCatchUp));
    }

    /**
     * Winds up the other way, and from 0.15 to 0.355 the right foot is in the air: the step goes in between the enemy's feet,
     * further when the hit has pushed him away. The shoulder arrives with the foot.
     */
    static SpecialAnimation shoulderShove(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.SHOULDER_SHOVE, 0.150F, 0.335F, SHOVE_THROUGH, 0.620F, 1.050F);
        MoveCoordFunctions.MoveCoordSetter way = SpecialPaths.jumpsAfter(new SpecialPaths.OffTheFloor(0.150F, 0.355F), 0.370F, 0.95F,
            SorceryConfig.SPECIAL::followUpCatchUp);
        return new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.SHOULDER_SHOVE), null,
            strike(timing, 0.0F, timing.loads(), 0.355F, JointColliderPair.of(body().armR, SHOULDER)))
            .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, way)
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
    }

    /** The first picture is the blow that meets him: half a block back on both feet, then the front foot steps in. */
    static SpecialAnimation braceAnswerStrike(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.BRACE_ANSWER, 0.430F, ANSWER_LANDS, ANSWERED, 0.850F, 1.150F);
        MoveCoordFunctions.MoveCoordSetter way = SpecialPaths.slidesBackAndStepsIn(new SpecialPaths.OffTheFloor(0.430F, ANSWER_LANDS), 0.700F, 1.10F,
            SorceryConfig.SPECIAL::followUpCatchUp);
        return new SpecialAnimation(STRUCK_BLEND, clip, timing, List.of(SpecialHit.BRACE_ANSWER), null,
            strike(timing, 0.0F, 0.0F, timing.strikes(), fist(body().toolR))).protectedAsOnTheCardOf(SpecialMove.BRACE_ANSWER)
            .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, way)
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
    }

    /** Its last picture waits for the drop, which comes from the server. */
    static SpecialAnimation elbowStomp(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.goesOn(SpecialPhases.ELBOW_DROP, AirDrop.SINKS_WITH_HIM, 1.735F, 1.760F).down();
        return struck(StruckPicture.at(AirDrop.SINKS_WITH_HIM), new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.ELBOW_STOMP), AirDrop::stomps,
            strike(timing, 0.0F, 0.0F, AirDrop.STANDS_ON_HIM, foot(body().legR), foot(body().legL))).protectedAsOnTheCardOf(SpecialMove.ELBOW_DROP))
            .movedBy((self, patch, sheet, before, now) -> AirDrop.jumpsOnHim(self, patch, before, now), timing.next() + 1.0F);
    }

    /**
     * He flies stretched behind his right arm, lands heavily on one foot, and one big step catches him. Where he is in the air is worked out by
     * code ({@link Lariat#flies}); until he throws himself forward he can still aim.
     */
    static SpecialAnimation lariat(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.AIR_LARIAT, LariatRules.THROWS, LariatRules.STRIKES, LariatRules.LANDS, 0.830F, 0.980F);
        SpecialAnimation lariat = struck(StruckPicture.at(NECK_ON_THE_ARM), new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.AIR_LARIAT),
            Lariat::takesThemByTheNeck, Lariat.WAITS, strike(timing, 0.0F, timing.loads(), timing.strikes(), fist(body().toolR))
                .addProperty(AttackPhaseProperty.SWING_SOUND, SorcerySounds.SWING_MASSIVE_SWEEP.get())))
            .movedBy(Lariat::flies, LariatRules.LANDS + 0.01F);
        // What is left of the jump would come on top of his way. Once he is down the game's gravity holds him on the floor.
        lariat.addProperty(ActionAnimationProperty.STOP_MOVEMENT, true);
        lariat.addProperty(ActionAnimationProperty.REMOVE_DELTA_MOVEMENT, false);
        return lariat;
    }

    /**
     * The Powerhouse's two hands from above, into the floor: the end of his series, and of the run after a dropkick.
     *
     * @param loads   up to here the wind-up may be shown slowly
     * @param commits from here on the player cannot turn any more
     * @param later   by so much every picture of the blow comes later than in {@link SorcerySpecials#HAMMER}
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

    /** The Powerhouse's two hands have met nobody: the floor throws them over his head, and he stumbles a step on. */
    static MissAnimation hammerMissed(AnimationAccessor<MissAnimation> clip, SpecialPhases phases) {
        MissAnimation missed = new MissAnimation(clip, SpecialTiming.missed(phases, 0.880F, 0.900F).movingOn());
        missed.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return missed;
    }

    /**
     * The Powerhouse runs after whoever staggers from his broken block. The steps are made longer or shorter so that he is in front of him
     * when both hands come down. He turns with the enemy and not with the player ({@code combat/special/RunsAfter}).
     */
    static SpecialAnimation runsAfter(AnimationAccessor<SpecialAnimation> clip) {
        // The blend only counts when he leaves out the push for the long bound.
        SpecialAnimation run = hammer(clip, RUNNING_BLEND, SpecialPhases.DROPKICK_CHASE, SpecialHit.DROPKICK_CHASE, 0.530F + CHASE_TAKES_LONGER, 0.0F,
            CHASE_TAKES_LONGER, SpecialPaths.runsUpTo(0.960F, HAMMER_STAND_OFF)).protectedAsOnTheCardOf(SpecialMove.DROPKICK);
        run.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD);
        // Its first pictures come out of the roll, so they are other ones too.
        return run.endedBefore(SorcerySpecials.DROPKICK_CHASE_BEFORE, 0.0F, 0.0F);
    }

    /**
     * The Powerhouse's hands, joined into one fist, go up behind his head and down on the floor. The first pictures show
     * whom it is meant for: he turns with the player until he falls into the blow. He goes 0.65 blocks into it, less
     * when somebody stands nearer, because the fists have to come down at the enemy's feet and not behind him.
     */
    static SpecialAnimation groundBlow(AnimationAccessor<SpecialAnimation> clip) {
        float falls = 0.890F;
        float lands = 1.000F;
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.GROUND_BLOW, falls, lands, GROUND_BLOW_ENDS, 1.210F, 1.700F).down();
        return struck(StruckPicture.DOWN, new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.GROUND_BLOW), SpecialAims::strikeFloor,
            strike(timing, 0.0F, falls, lands, fist(body().toolR), fist(body().toolL))))
            .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, SpecialPaths.endsInFront(lands, 0.90F))
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, SpecialPaths.endsInFront(lands, 0.90F));
    }

    /**
     * The one clip of the three that lifts the player: its file has a track of its own for the way ("Coord"),
     * with a hop of one block. He runs, throws all of himself through the enemy and goes on into half a roll over the shoulder, as
     * far as there is a floor, never over an edge. Out of that roll he runs on after an enemy whose block has broken.
     */
    static SpecialAnimation dropkick(AnimationAccessor<SpecialAnimation> clip, @Nullable RunUp.Brakes brakes) {
        float opens = 1.240F;
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.DROPKICK, 0.940F, 0.940F, DROPKICK_MISSED, 2.360F, 2.680F).down();
        SpecialAnimation kick = new SpecialAnimation(RUNNING_BLEND, clip, timing, List.of(SpecialHit.DROPKICK), null,
            strike(timing, 0.0F, timing.strikes(), opens, foot(body().legR), foot(body().legL))
                .addProperty(AttackPhaseProperty.SWING_SOUND, SorcerySounds.SWING_RUSH.get()));
        kick.addProperty(ActionAnimationProperty.MOVE_VERTICAL, true);
        kick.outOfASprint(charge(SpecialPhases.DROPKICK, 1.05F, 0.955F, opens).keeping(0.85F).braking(brakes)).endedBefore(SorcerySpecials.DROPKICK_BEFORE, DROPKICK_MISSED, 0.0F);
        kick.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.staysAtABlackFlash(SpecialPaths.stopsAtEdges(0.0F, 2.5)));
        // The right foot stamps, and he throws himself off it.
        return HitSplash.cracksTheFloor(kick, 0.800F, 0.4, () -> 1.0);
    }

    /**
     * Winds up to the other side, and one big step from 0.16 s on takes him round the enemy and turns him to that one; then the arm goes from in front
     * of him to behind him in a sixth of a second. Whoever stands there is hit as it passes ({@link SpecialAims#sweepTheSide}). The way is as drawn, for an
     * enemy a block and a half ahead.
     */
    static SpecialAnimation sweepsOneSide(AnimationAccessor<SpecialAnimation> clip, boolean toTheLeft) {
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
        return new TurnRound.Turn(SWEEP_TURNS_BODY, toTheLeft ? SWEEP_TURNS : -SWEEP_TURNS, 0.160F, 0.740F).asDrawn();
    }

    /** The arm has met nobody and pulls him once round himself, over the other foot. */
    static MissAnimation dragsHimRound(AnimationAccessor<MissAnimation> clip, boolean toTheLeft) {
        MissAnimation round = new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.SIDE_SWEEP, 0.930F, 0.950F).movingOn());
        round.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        TurnRound.addTo(round, turnsWithTheSweep(toTheLeft).seenFrom(SWEPT));
        return round;
    }

    /**
     * What follows the sweep with Focus, once the arm has passed everybody. The hand bites, he drops his hips and steps back under himself, the hips pull
     * first and the arm last, the other arm closes the heap, and he steps up to it. Out of the series he goes on with the next hit. It is a part of a move
     * that has hit, so it is the same kind of clip as an ending.
     */
    static MissAnimation rakesThemTogether(AnimationAccessor<MissAnimation> clip, boolean toTheLeft) {
        return endsTurned(new MissAnimation(clip, SpecialTiming.goesOn(SpecialPhases.SIDE_SWEEP, RAKE_CLOSES, 0.400F, 0.800F)),
            turnsWithTheSweep(toTheLeft).seenFrom(RAKE_BITES));
    }

    /**
     * He stops in the air, raises the elbow and drops like a stone ({@link AirDrop#drops}). The clip waits in the dive until the
     * floor is two ticks away, so the elbow meets it at the clip's own moment, from however high.
     *
     * @param skips seconds left out at the beginning
     */
    static SpecialAnimation elbowDrop(AnimationAccessor<SpecialAnimation> clip, float blend, float skips) {
        float waitsAt = 0.420F;
        float floor = 0.520F;
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.ELBOW_DROP, waitsAt, floor, 0.620F, ELBOW_DROP_ENDS, 1.100F).down().skipping(skips);
        return struck(StruckPicture.DOWN, new SpecialAnimation(blend, clip, timing, List.of(SpecialHit.ELBOW_DROP), SpecialAims::strikeWithElbow,
            SpecialPaths.waitsForTheFloor(waitsAt, floor), strike(timing, 0.0F, 0.0F, floor, fist(body().elbowL))).protectedAsOnTheCardOf(SpecialMove.ELBOW_DROP))
            .movedBy((self, patch, sheet, before, now) -> AirDrop.drops(self, patch, before, now), floor + 0.01F);
    }
}
