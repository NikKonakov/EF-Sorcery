package com.sorcery.epicfightsorcery.registry;

import static com.sorcery.epicfightsorcery.registry.SpecialParts.BLEND;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.LEAPS_FURTHER;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.RUNNING_BLEND;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.body;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.charge;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.endsTurned;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.fist;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.foot;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.stopsAtEdges;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.strike;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.struck;

import com.sorcery.epicfightsorcery.combat.fist.RunUp;
import com.sorcery.epicfightsorcery.combat.fist.StruckPicture;
import com.sorcery.epicfightsorcery.combat.special.ChargeAheadAnimation;
import com.sorcery.epicfightsorcery.combat.special.MissAnimation;
import com.sorcery.epicfightsorcery.combat.special.SideAfterDodge;
import com.sorcery.epicfightsorcery.combat.special.SpecialAims;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.combat.special.SpecialTiming;
import com.sorcery.epicfightsorcery.combat.special.StanceAnimation;
import com.sorcery.epicfightsorcery.combat.special.TurnRound;
import com.sorcery.epicfightsorcery.combat.special.Untouchable;
import com.sorcery.epicfightsorcery.combat.special.ZoneBreachRules;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.InteractionHand;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.property.MoveCoordFunctions;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation.JointColliderPair;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.api.collider.MultiOBBCollider;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.gameasset.Armatures;

/**
 * The special moves of the plain style ({@link com.sorcery.epicfightsorcery.core.data.FightingStyle#DIVERGENT}, Base for the player): how each clip is put together, and the
 * times in it, in seconds on the clip's own timeline. {@link SorcerySpecials} registers them.
 */
public final class PlainSpecials {
    private PlainSpecials() {}

    /** In {@link #backKick}: from here to there he rolls and no blow finds him; and the kick is over, where the miss goes on. */
    private static final float ROLLS_FROM = 0.050F;
    private static final float ROLLS_UNTIL = 0.396F;
    private static final float KICKED_BACK = 0.667F;
    /** With Focus the file of the way off the enemy goes on from here: the kick, and what the clip creeps on in its impact. */
    private static final float PUSHES_OFF = 0.700F;
    /** The sole is in his chest, and so many blocks he is away from him then. */
    private static final float BACK_KICK_ARRIVES = 0.600F;
    private static final float BACK_KICKS_FROM = 0.76F;
    /** He comes back at him from there along this line, and ends turned to him. */
    public static final float BACK_KICK_TURNS = 45.0F;
    /** So many blocks further than drawn the roll takes him, towards an enemy whom the hit before has pushed away. */
    private static final float ROLLS_FURTHER = 1.10F;

    /** With somebody up to so many blocks away {@link SorcerySpecials#TWO_HAND_PUSH_NEAR} plays: for less he only steps. */
    public static final float PUSH_WITH_ONE_STEP = 2.6F;
    /** Blocks its one step goes further than drawn at most, up to somebody that far away. */
    static final float ONE_STEP_FURTHER = 1.0F;
    /** In {@link SorcerySpecials#TWO_HAND_PUSH} and {@link SorcerySpecials#TWO_HAND_PUSH_NEAR}: the arms are out; with nobody hit {@link SorcerySpecials#TWO_HAND_PUSH_MISS} goes on from here. */
    static final float PUSHED = 0.917F;
    static final float PUSHED_NEAR = 0.583F;

    /** In {@link SorcerySpecials#FLYING_KICK}: the kick is over, and with nobody hit {@link SorcerySpecials#FLYING_KICK_MISS} goes on from this picture. */
    static final float FLYING_KICKED = 1.133F;
    /** In {@link SorcerySpecials#AXE_KICK}: the leg is up beside the head; the heel is on the floor; and with nobody hit {@link SorcerySpecials#AXE_KICK_MISS} goes on. */
    private static final float AXE_WAITS = 0.465F;
    private static final float AXE_LANDS = 0.600F;
    static final float AXE_KICKED = 0.700F;
    /** In {@link SorcerySpecials#GUARD_CRASH}: with nobody hit by now, {@link SorcerySpecials#GUARD_CRASH_MISS} goes on from this picture. */
    public static final float CRASH_MISSED = 1.800F;
    /** In {@link SorcerySpecials#GUARD_CRASH}: the forearms open and whoever they carried flies ahead. */
    public static final float CRASH_THROWS = 1.887F;
    /** In {@link SorcerySpecials#ANSWER_STANCE}: it catches a blow from here to there. */
    private static final float STANCE_LISTENS = 0.150F;
    private static final float STANCE_CLOSES = 1.200F;
    /**
     * In {@link SorcerySpecials#ANSWER_CATCH}: the blows take over. Its picture at 0.350 is that of the three blows at {@link #BLOWS_BEGIN}, and the blend
     * between the two clips is the way there. The picture then waits for the blows, which come from the server.
     */
    public static final float CATCH_GOES_ON = 0.300F;
    private static final float BLOWS_BEGIN = 0.5167F;
    private static final float BLOWS_BLEND = 0.05F;
    /** Blocks behind its first picture at which the drawing of the three blows has him at {@link #BLOWS_BEGIN}. */
    private static final float GIVEN_BACK = 0.16F;
    /** The foot of the flying kick is at the height of a chest, and it meets a wolf too. */
    private static final Collider WIDE_FOOT = new MultiOBBCollider(3, 0.65D, 0.4D, 0.65D, 0.0D, 0.3D, 0.0D);

    /**
     * Forearms up from 0.15 to 0.50 (SpecialMove), then right jab, left jab, and a straight from the hip. He steps with every blow,
     * and his way ends in front of the enemy, or he would stand inside one who was a step away. It follows a hit that has pushed
     * the enemy away, so the first step goes after him.
     */
    static SpecialAnimation returnBlow(AnimationAccessor<SpecialAnimation> clip) {
        return returnBlow(clip, BLEND, 0.0F, 0.60F, 0.440F, 0.0F, Untouchable.withSomebodyThereFrom(0.500F));
    }

    /**
     * The same drawing out of {@link #answerCatch}, from the first wind-up on. He has given back by {@link #GIVEN_BACK} there, as he does behind the short block
     * of the whole clip, so from here on he goes that much further. In the blend he stays where he is: the way of the part that is left out is not made up. He is turned to
     * whoever struck and stays so, wherever he looks.
     */
    static SpecialAnimation returnBlowAfterTheCatch(AnimationAccessor<SpecialAnimation> clip) {
        SpecialAnimation blows = returnBlow(clip, BLOWS_BLEND, BLOWS_BEGIN, 0.0F, BLOWS_BEGIN, GIVEN_BACK, Untouchable.withSomebodyThereFrom(0.0F));
        blows.addProperty(ActionAnimationProperty.MOVE_ON_LINK, false);
        return blows;
    }

    /**
     * @param skips     seconds of the drawing that are left out at its beginning
     * @param turns     until here he still turns to where he looks; 0 when he is turned to somebody already
     * @param steps     from here on the front foot is in the air, and what he goes further than drawn begins
     * @param givenBack blocks he stands behind the first picture of the drawing when the clip begins
     */
    private static SpecialAnimation returnBlow(AnimationAccessor<SpecialAnimation> clip, float blend, float skips, float turns, float steps, float givenBack,
                                               Untouchable when) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.RETURN_BLOW, 0.500F, 0.600F, 1.600F, 1.700F, 1.950F).skipping(skips);
        MoveCoordFunctions.MoveCoordSetter way = SpecialPaths.catchesUpAndEndsInFront(new SpecialPaths.OffTheFloor(steps, 0.650F),
            0.700F, 1.20F + givenBack, timing.stands(), 0.95F + givenBack, SorceryConfig.SPECIAL::returnCatchUp);
        return new SpecialAnimation(blend, clip, timing,
            List.of(SpecialHit.RETURN_RIGHT_JAB, SpecialHit.RETURN_LEFT_JAB, SpecialHit.RETURN_STRAIGHT), null,
            new Phase(0.0F, turns, 0.667F, 0.780F, 0.800F, 0.800F, InteractionHand.MAIN_HAND, fist(body().toolR)),
            new Phase(0.800F, 0.800F, 0.967F, 1.080F, 1.100F, 1.100F, InteractionHand.MAIN_HAND, fist(body().toolL)),
            strike(timing, 1.100F, 1.100F, 1.500F, fist(body().toolR))).untouchable(when)
            .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, way)
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
    }

    /** His forearms go up and he waits. With no blow by {@link #STANCE_CLOSES} they sink, and he tips forward onto the front foot and catches himself. */
    static StanceAnimation answerStance(AnimationAccessor<StanceAnimation> clip) {
        return new StanceAnimation(BLEND, clip,
            SpecialTiming.of(SpecialPhases.ANSWER_STANCE, STANCE_LISTENS, STANCE_LISTENS, STANCE_CLOSES, 1.250F, 1.700F).movingOn())
            .withShortEntry(SorcerySpecials.ANSWER_STANCE_SHORT_ENTRY);
    }

    /** The blow presses his forearms down and pushes him onto the rear foot. It plays as drawn. */
    static ActionAnimation answerCatch(AnimationAccessor<ActionAnimation> clip) {
        ActionAnimation gives = new ActionAnimation(0.0F, clip, Armatures.BIPED);
        gives.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return gives;
    }

    /**
     * One charge: runs, gathers behind both forearms (shut from 0.40 on), pushes off, and the forearms go out as the
     * window opens. It meets everybody in the way once, and whoever is hit goes along.
     */
    static SpecialAnimation guardCrash(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.GUARD_CRASH, 0.900F, 1.000F, CRASH_MISSED, 1.917F, 2.067F);
        return new SpecialAnimation(RUNNING_BLEND, clip, timing, List.of(SpecialHit.CRASH_RAM), null,
            strike(timing, 0.0F, timing.loads(), timing.strikes(), fist(body().handR), fist(body().handL))
                .addProperty(AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.setter(3.0F)))
            .outOfASprint(charge(SpecialPhases.GUARD_CRASH, 1.1F, timing.strikes(), timing.strikes()))
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
    }

    /**
     * He runs, jumps off the right foot at 0.733 and lies in the air with his back up when the left foot goes out at 1.05. It is
     * 0.75 blocks ahead of him then, on one line with his body and the enemy.
     */
    static SpecialAnimation flyingKick(AnimationAccessor<SpecialAnimation> clip, @Nullable RunUp.Brakes brakes) {
        float jumps = 0.733F;
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.FLYING_KICK, jumps, jumps, FLYING_KICKED, 1.720F, 2.150F);
        return new SpecialAnimation(RUNNING_BLEND, clip, timing, List.of(SpecialHit.FLYING_KICK), null,
            strike(timing, 0.0F, jumps, 1.050F, JointColliderPair.of(body().legL, WIDE_FOOT)))
            .outOfASprint(charge(SpecialPhases.FLYING_KICK, 1.10F, jumps, 1.080F).braking(brakes))
            .endedBefore(SorcerySpecials.FLYING_KICK_BEFORE, FLYING_KICKED, 0.0F)
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.staysAtABlackFlash(SpecialPaths.stopsAtEdges(0.0F, 2.5)));
    }

    /**
     * He falls as the game lets him fall, and in the fall he goes up to one block further than drawn, so that an enemy stands under
     * his heel. The leg waits beside his head until the floor is near: the heel meets it at the clip's own moment.
     */
    static SpecialAnimation axeKick(AnimationAccessor<SpecialAnimation> clip) {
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
    static SpecialAnimation push(AnimationAccessor<SpecialAnimation> clip, SpecialTiming timing, float commits, MoveCoordFunctions.MoveCoordSetter way) {
        return stopsAtEdges(new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.TWO_HAND_PUSH), SpecialAims::pushEverybodyAhead,
            strike(timing, 0.0F, commits, timing.strikes(), fist(body().toolR), fist(body().toolL))), way);
    }

    /** In {@link SorcerySpecials#ZONE_BREACH}: blocks to the enemy's middle at which he runs no further. In the blow: where that one stands when the fist arrives. */
    private static final float BREACH_STANDS_OFF = 1.55F;
    private static final float BREACH_STRIKES_FROM = 1.20F;
    private static final float BREACH_HIT_WINDOW = 0.030F;

    /** In the Zone in place of the flying kick: the forearms go up before him and he runs behind them, up to the first one on the line ({@code combat/special/ZoneBreach}). */
    static ChargeAheadAnimation zoneBreach(AnimationAccessor<ChargeAheadAnimation> clip) {
        ChargeAheadAnimation run = new ChargeAheadAnimation(RUNNING_BLEND, clip, SpecialPhases.ZONE_BREACH, ZoneBreachRules.STANCE, ZoneBreachRules.ENDS);
        MoveCoordFunctions.MoveCoordSetter way = SpecialPaths.runsInTheZone(ZoneBreachRules.WAY, SorceryConfig.STRENGTHENED.zoneBreachBlocks, BREACH_STANDS_OFF, other -> true);
        run.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, way)
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return run;
    }

    /** The forearms open, the last step lands, and the hips bring the right fist. With nobody there he stands in that pose. */
    static SpecialAnimation zoneBreachBlow(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.goesOn(SpecialPhases.ZONE_BREACH, ZoneBreachRules.HITS + BREACH_HIT_WINDOW, 0.550F, 1.250F);
        return stopsAtEdges(new SpecialAnimation(0.05F, clip, timing, List.of(SpecialHit.ZONE_BREACH), SpecialAims::strikeInTheRush,
            strike(timing, 0.0F, 0.0F, ZoneBreachRules.HITS - BREACH_HIT_WINDOW, fist(body().toolR))), SpecialPaths.endsInFront(ZoneBreachRules.HITS, BREACH_STRIKES_FROM));
    }

    /**
     * The clips of the back kick to one side. The roll ends a block beside the enemy's line, with the back to him, and from there hands and leg push
     * him at that one, half across the line. His player's own client moves him, and the server sees it a little late: so the box at the
     * foot is wide. After a miss the leg pulls him off his hands and he falls on his belly.
     * Out of a dodge he comes without the roll, and that one has its own file: the same kick with the short roll of before, behind which it begins.
     *
     * @param file of the kick; the names of the others begin with it
     */
    static SpecialClips.Side backKick(AnimationBuilder builder, String file, boolean toTheLeft) {
        float turns = toTheLeft ? BACK_KICK_TURNS : -BACK_KICK_TURNS;
        AnimationAccessor<SpecialAnimation> kick = builder.nextAccessor(file, clip -> backKick(clip, toTheLeft));
        AnimationAccessor<SpecialAnimation> afterADodge = builder.nextAccessor(file + "_dodged", clip -> {
            SpecialAnimation blow = backKick(clip, toTheLeft);
            TurnRound.maySetOutAt(blow, 0.375F);
            // He turns his back and drops onto his hands, and the leg comes.
            return blow.mayFollowADodge(new SideAfterDodge.Later(0.355F, 0.455F, BACK_KICK_ARRIVES, 1.066F, BACK_KICKS_FROM));
        });
        AnimationAccessor<MissAnimation> miss = builder.nextAccessor(file + "_miss", clip ->
            // He falls first and turns on the floor.
            endsTurned(new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.BACK_KICK, 1.000F, 1.050F).down().movingOn()),
                new TurnRound.Turn(0.930F, turns, 0.100F - KICKED_BACK, 0.700F - KICKED_BACK)));
        return new SpecialClips.Side(kick, new SpecialClips.Miss(miss, KICKED_BACK), afterADodge);
    }

    private static SpecialAnimation backKick(AnimationAccessor<SpecialAnimation> clip, boolean toTheLeft) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.BACK_KICK, ROLLS_FROM, 0.583F, KICKED_BACK, 1.267F, 1.317F);
        SpecialAnimation blow = stopsAtEdges(struck(StruckPicture.UP, new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.BACK_KICK), null,
            strike(timing, 0.0F, 0.0F, timing.strikes(), JointColliderPair.of(toTheLeft ? body().legL : body().legR, WIDE_FOOT))).slipsBlows(ROLLS_FROM, ROLLS_UNTIL)),
            SpecialPaths.jumpsAfter(new SpecialPaths.OffTheFloor(0.100F, ROLLS_UNTIL), BACK_KICK_ARRIVES, BACK_KICKS_FROM, () -> ROLLS_FURTHER));
        TurnRound.addTo(blow, new TurnRound.Turn(1.110F, toTheLeft ? BACK_KICK_TURNS : -BACK_KICK_TURNS, 0.100F, 0.700F));
        return blow;
    }

    /**
     * What follows the back kick with Focus. His weight comes onto the bent knee, both legs push at once and trail behind him, he turns half round in the air and comes down on both feet one after the
     * other, slides and stands. The endlag is the one of the kick and is over when he stands. A wall stops him, and he goes over no edge. It is an ending of a move like that of a miss,
     * so it is the same kind of clip.
     */
    static MissAnimation backKickAway(AnimationAccessor<MissAnimation> clip, boolean toTheLeft) {
        // The knee takes his weight until 0.08, both legs push until 0.12, and both feet are down at 0.50.
        return endsTurned(new MissAnimation(clip, SpecialTiming.goesOn(SpecialPhases.BACK_KICK, 0.100F, 0.750F, 0.850F)),
            new TurnRound.Turn(1.300F, toTheLeft ? BACK_KICK_TURNS : -BACK_KICK_TURNS, 0.100F, 0.700F).seenFrom(PUSHES_OFF));
    }
}
