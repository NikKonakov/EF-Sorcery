package com.sorcery.epicfightsorcery.registry;

import static com.sorcery.epicfightsorcery.registry.SpecialParts.BLEND;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.LEAPS_FURTHER;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.LEAP_BLEND;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.RUNNING_BLEND;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.STONE_FOLLOWS;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.body;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.charge;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.endsTurned;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.fist;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.foot;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.offTheFloor;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.staggers;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.stopsAtEdges;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.strike;
import static com.sorcery.epicfightsorcery.registry.SpecialParts.struck;

import com.sorcery.epicfightsorcery.combat.fist.HitSplash;
import com.sorcery.epicfightsorcery.combat.fist.RunUp;
import com.sorcery.epicfightsorcery.combat.fist.StruckPicture;
import com.sorcery.epicfightsorcery.combat.special.GlideAnimation;
import com.sorcery.epicfightsorcery.combat.special.GoesOn;
import com.sorcery.epicfightsorcery.combat.special.HeavyImpact;
import com.sorcery.epicfightsorcery.combat.special.MissAnimation;
import com.sorcery.epicfightsorcery.combat.special.SideAfterDodge;
import com.sorcery.epicfightsorcery.combat.special.SpecialAims;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.combat.special.SpecialTiming;
import com.sorcery.epicfightsorcery.combat.special.StanceAnimation;
import com.sorcery.epicfightsorcery.combat.special.StrengthenedRules;
import com.sorcery.epicfightsorcery.combat.special.TurnRound;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.ZoneGlideRules;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.InteractionHand;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.property.MoveCoordFunctions;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.animation.types.DodgeAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.api.utils.TimePairList;
import yesman.epicfight.gameasset.Armatures;

/**
 * The special moves of Step-in (Brawler for the player): how each clip is put together, and the
 * times in it, in seconds on the clip's own timeline. {@link SorcerySpecials} registers them.
 */
public final class StepInSpecials {
    private StepInSpecials() {}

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
    /** In {@link SorcerySpecials#KNEE_UP}: blocks between him and the enemy when the knee is highest. */
    private static final float KNEES_FROM = 0.85F;
    /** Blocks up to which he goes after somebody whom the hit before has pushed away. Only while the feet are on their way. */
    private static final float HOOK_FURTHER = 0.70F;
    /** In {@link SorcerySpecials#KNEE_UP}: the knee is highest, and its attack is over. */
    private static final float KNEE_HIGHEST = 0.325F;
    static final float KNEED = 0.350F;
    /** In the same clip: {@link SorcerySpecials#KNEE_BLOWS} goes on from this picture; and until the second one it still looks about the same, so they can begin later. */
    public static final float BLOWS_FOLLOW = 0.400F;
    public static final float KNEE_COMES_DOWN = 0.600F;
    /** In {@link SorcerySpecials#KNEE_BLOWS}: the hook, the fist from above and the one under the chin arrive, and how far from the enemy's middle he is drawn then. */
    private static final float KNEE_HOOK = 0.220F;
    private static final float KNEE_FIST_DOWN = 0.520F;
    private static final float KNEE_CHIN = 0.800F;
    private static final List<SpecialPaths.Beside> KNEE_BLOW_PLACES = List.of(new SpecialPaths.Beside(KNEE_HOOK, 0.70F, 0.0F),
        new SpecialPaths.Beside(KNEE_FIST_DOWN, 1.10F, 0.0F), new SpecialPaths.Beside(KNEE_CHIN, 1.45F, 0.0F));
    /** Seconds before and after its moment in which one of the first two can meet him. */
    private static final float KNEE_BLOW_WINDOW = 0.030F;

    /** Seconds from any picture of any stance into the slip. Shorter, and an arm that is stretched out would jump. */
    private static final float ANSWER_BLEND = 0.08F;
    /** In {@link SorcerySpecials#COUNTER_ANSWER}: the hook, the seventeen punches, right fist first, and the last blow arrive; and the hit window closes. */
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

    /** In {@link SorcerySpecials#RISING_UPPERCUT}: the attack is over, and with nobody hit {@link SorcerySpecials#RISING_UPPERCUT_MISS} goes on from this picture. */
    static final float UPPERCUT_MISSED = 0.325F;
    /** In the same clip: the fist arrives; he is down again; and how high the drawing lifts him. */
    private static final float UPPERCUT_ARRIVES = 0.325F;
    /** In the same clip: both have almost risen as high as they go. */
    public static final float UPPERCUT_AT_THE_TOP = 0.600F;
    private static final float UPPERCUT_LANDS = 1.085F;
    private static final float UPPERCUT_DRAWN_HEIGHT = 2.2F;
    /** In {@link SorcerySpecials#AIR_KICK}: the foot arrives; with nobody hit {@link SorcerySpecials#AIR_KICK_MISS} goes on from the second picture. */
    private static final float AIR_KICK_ARRIVES = 0.335F;
    static final float AIR_KICKED = 0.433F;
    /** In the same clip: the leg is stretched a little earlier, but here it points straight at the enemy. */
    private static final float AIR_KICK_STRAIGHT = 0.350F;
    /** In the same clip: he hangs until here, then falls; from the second picture on he waits for the floor, and meets it in the third. */
    private static final float AIR_KICK_HANGS = 0.500F;
    private static final float AIR_KICK_WAITS = 0.660F;
    public static final float AIR_KICK_LANDS = 0.785F;
    /** In {@link SorcerySpecials#AIR_KICK_LUNGE}: he pushes off, and both fists are at the enemy. */
    public static final float LUNGE_TAKES_OFF = 0.160F;
    private static final float LUNGE_ARRIVES = 0.490F;
    /** Blocks between him and the enemy's middle then; and how far away the enemy is for whom the way is as drawn. */
    public static final float LUNGE_STANDS_OFF = 1.2F;
    /** In {@link SorcerySpecials#SPRINT_START}: the rear leg pushes him off. */
    public static final float SPRINT_PUSHES_OFF = 0.620F;
    /** In {@link SorcerySpecials#ZONE_GLIDE}: blocks to the enemy's middle at which he glides no further. In {@link SorcerySpecials#ZONE_BLOW}: the fist arrives. */
    private static final float GLIDE_STANDS_OFF = 1.66F;
    private static final float GLIDE_BLOW_ARRIVES = 0.160F;
    /** Blocks between him and the enemy's middle then. */
    private static final float GLIDE_BLOW_STANDS_OFF = 1.31F;
    /** In every stance: it answers up to here, and from here it can be played once more without anything to see of it. */
    public static final float STANCE_CLOSES = 1.250F;
    public static final float STANCE_AGAIN = 0.300F;
    /** In {@link SorcerySpecials#COUNTER_LUNGE}: the long step begins, and the fist is at the enemy. */
    private static final float SHOT_LUNGE_STEPS = 0.240F;
    private static final float SHOT_LUNGE_ARRIVES = 0.440F;
    /** In {@link SorcerySpecials#COUNTER_BEHIND_HOOK}: he waits, the front foot goes out, and the fist is at the enemy, so far from his middle. */
    private static final float SHOT_HOOK_WAITS = 0.120F;
    private static final float SHOT_HOOK_STEPS = 0.170F;
    private static final float SHOT_HOOK_ARRIVES = 0.345F;
    private static final float HOOK_STANDS_OFF = 0.98F;
    private static final float LUNGE_DRAWN = 3.25F + LUNGE_STANDS_OFF;
    /** Seconds into its first picture: out of the landing after the kick, both arms still low. */
    private static final float LUNGE_BLEND = 0.12F;
    /** From the kick to the fists, out of a jump: its impact, the way down, the lunge. For so long the enemy can do nothing. */
    public static final float UNTIL_THE_FISTS = 1.40F;
    /** In {@link SorcerySpecials#SLIDE}: he has slid as far as he goes, and with nobody touched {@link SorcerySpecials#SLIDE_MISS} goes on from this picture. */
    static final float SLIDE_MISSED = 1.400F;

    /**
     * Two seconds with the right fist at the waist and the left hand on it. He looks down, winds up with half a step back
     * and bursts forward; he turns with the player until then. The front foot stamps as the fist arrives, and he brakes
     * over it for 0.4 seconds, so the way is measured up to the struck pose: it ends in front of whoever stands there,
     * aimed at or not. The foot is down 0.45 blocks ahead of where the server knows him then.
     */
    static SpecialAnimation finalBlow(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.FINAL_BLOW, 1.860F, 1.920F, 2.120F, 2.520F, 2.860F);
        SpecialAnimation blow = new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.FINAL_BLOW), null,
            strike(timing, 0.0F, timing.loads(), 2.050F, fist(body().toolR)))
            .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, SpecialPaths.stepsBackAndEndsInFront(timing.stands(), 1.20F))
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, SpecialPaths.stepsBackAndEndsInFront(timing.stands(), 1.20F))
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return HitSplash.cracksTheFloor(blow.protectedAsOnTheCardOf(SpecialMove.FINAL_BLOW).givesWayToTheGuard(), 2.100F, 0.45, () -> 1.0, STONE_FOLLOWS);
    }

    /**
     * Back onto the shoulders, and out of them he jumps feet first into the enemy, flies on behind him and lands on his
     * feet: he sinks, pushes himself up and stands. The soles arrive 0.38 seconds after the touch, blend included.
     */
    static SpecialAnimation slideKick(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.goesOn(SpecialPhases.SLIDE, 0.390F, 1.000F, 1.120F);
        MoveCoordFunctions.MoveCoordSetter way = SpecialPaths.kicksWhomHeTouched(0.330F, 0.74F, 1.5F);
        // The touch and the kick are one blow, so nothing gets in between.
        return new SpecialAnimation(0.05F, clip, timing, List.of(SpecialHit.SLIDE_KICK), SpecialAims::strikeTouched,
            strike(timing, 0.0F, 0.0F, 0.310F, foot(body().legR), foot(body().legL))).protectedAsOnTheCardOf(SpecialMove.SLIDE).goesOnWith(GoesOn.SERIES)
            .endedBefore(SorcerySpecials.SLIDE_KICK_BEFORE, 0.390F, 0.0F)
            .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, way)
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 3.2));
    }

    /** The slide has met nobody. If he still holds "forward" he runs on after it. */
    static MissAnimation slideMiss(AnimationAccessor<MissAnimation> clip, SpecialTiming timing) {
        MissAnimation ending = new MissAnimation(clip, timing);
        ending.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 3.2));
        return givesTheSprintBack(ending);
    }

    static MissAnimation risingUppercutMiss(AnimationAccessor<MissAnimation> clip) {
        return new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.RISING_UPPERCUT, 1.200F, 1.360F).down().movingOn())
                .addProperty(ActionAnimationProperty.MOVE_VERTICAL, true)
                .addProperty(ActionAnimationProperty.NO_GRAVITY_TIME, TimePairList.create(0.0F, UPPERCUT_LANDS - UPPERCUT_MISSED))
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 4.0));
    }

    static MissAnimation airKickMiss(AnimationAccessor<MissAnimation> clip) {
        return new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.AIR_KICK, 0.740F, 0.990F).down().movingOn(),
                SpecialPaths.waitsForTheFloor(AIR_KICK_WAITS - AIR_KICKED, 0.790F - AIR_KICKED))
                .addProperty(ActionAnimationProperty.MOVE_VERTICAL, false)
                .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 4.0));
    }

    static SpecialAnimation kneeUp(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.KNEE_UP, 0.115F, 0.275F, KNEED, 0.570F, 0.860F);
        return stopsAtEdges(struck(StruckPicture.at(KNEE_HIGHEST), new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.KNEE_UP), SpecialAims::strikeTheOneInFront,
            strike(timing, 0.0F, 0.0F, timing.strikes(), foot(body().legR)))),
            SpecialPaths.jumpsAfter(new SpecialPaths.OffTheFloor(0.020F, 0.170F), KNEE_HIGHEST, KNEES_FROM, () -> HOOK_FURTHER));
    }

    /**
     * With Focus after that knee: the raised leg stamps down ahead and the left hook goes round under the ribs, the right fist comes over the top onto the
     * head, and out of that crouch the left one goes up under the chin. He steps after the enemy, whom each blow drives back a little.
     */
    static SpecialAnimation kneeBlows(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.goesOn(SpecialPhases.KNEE_BLOWS, KNEE_CHIN + KNEE_BLOW_WINDOW, 0.950F, 1.300F);
        float second = (KNEE_HOOK + KNEE_FIST_DOWN) / 2.0F;
        float third = (KNEE_FIST_DOWN + KNEE_CHIN) / 2.0F;
        SpecialAnimation blows = struck(StruckPicture.at(KNEE_CHIN), new SpecialAnimation(0.0F, clip, timing, List.of(SpecialHit.KNEE_HOOK, SpecialHit.KNEE_FIST_DOWN, SpecialHit.KNEE_CHIN), SpecialAims::strikeTheSameAgain,
            new Phase(0.0F, 0.0F, KNEE_HOOK - KNEE_BLOW_WINDOW, KNEE_HOOK + KNEE_BLOW_WINDOW, second, second, InteractionHand.MAIN_HAND, fist(body().toolL)),
            new Phase(second, second, KNEE_FIST_DOWN - KNEE_BLOW_WINDOW, KNEE_FIST_DOWN + KNEE_BLOW_WINDOW, third, third, InteractionHand.MAIN_HAND, fist(body().toolR)),
            strike(timing, third, third, KNEE_CHIN - KNEE_BLOW_WINDOW, fist(body().toolL))));
        // None of the three is where the fist is furthest ahead.
        blows.phases[0].addProperty(StruckPicture.OF_STRIKE, StruckPicture.at(KNEE_HOOK));
        blows.phases[1].addProperty(StruckPicture.OF_STRIKE, StruckPicture.at(KNEE_FIST_DOWN));
        return stopsAtEdges(blows, SpecialPaths.goesAlongWith(KNEE_BLOW_PLACES, 0.0F, () -> HOOK_FURTHER, KNEE_CHIN));
    }

    /**
     * He sinks under the enemy, the legs stretch, the hips turn, and the fist comes last, in the plane between the two all the way. Both
     * stand still while it is at the chin ({@link HeavyImpact}), and his feet are on the floor: he takes off when that is over. Two blocks
     * high and no higher than the ceiling he hangs for the pause after a hit, with the fist up. A dodge or a block may follow there,
     * another blow only when he is down.
     */
    static SpecialAnimation uppercut(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.RISING_UPPERCUT, 0.205F, 0.275F, UPPERCUT_MISSED, 0.715F, 1.220F).down();
        SpecialAnimation leap = struck(StruckPicture.at(UPPERCUT_ARRIVES), new SpecialAnimation(LEAP_BLEND, clip, timing, List.of(SpecialHit.RISING_UPPERCUT),
            SpecialAims::strikeUpwards, strike(timing, 0.0F, 0.180F, timing.strikes(), fist(body().toolR))));
        leap.addProperty(ActionAnimationProperty.NO_GRAVITY_TIME, TimePairList.create(0.0F, UPPERCUT_LANDS));
        leap.givesNoPunchUntil(UPPERCUT_LANDS);
        return offTheFloor(leap, SpecialPaths.asHighAs(SpecialPaths.fittedTo(UPPERCUT_ARRIVES, 0.78F, () -> LEAPS_FURTHER),
            UPPERCUT_DRAWN_HEIGHT, SorceryConfig.SPECIAL.uppercutHeight::get), 4.0);
    }

    /**
     * The right leg swings from far behind to the left, trunk and arms turn against it, and he hangs in the air until it is over. Then the
     * game's gravity brings him down, and the clip waits for the floor. In the wind-up he goes to the place beside the enemy from which
     * it is drawn, whether that one stands on the floor or flies ({@link SpecialPaths#goesAlongWith}).
     */
    static SpecialAnimation airKick(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.AIR_KICK, 0.200F, 0.300F, 0.420F, 0.930F, 1.300F).down();
        SpecialAnimation kick = struck(StruckPicture.at(AIR_KICK_STRAIGHT), new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.AIR_KICK),
            SpecialAims::strikeTheSameAgain, SpecialPaths.waitsForTheFloor(AIR_KICK_WAITS, AIR_KICK_LANDS),
            strike(timing, 0.0F, 0.100F, timing.strikes(), foot(body().legR))));
        kick.addProperty(ActionAnimationProperty.NO_GRAVITY_TIME, TimePairList.create(0.0F, AIR_KICK_HANGS));
        return offTheFloor(kick, SpecialPaths.goesAlongWith(List.of(new SpecialPaths.Beside(AIR_KICK_ARRIVES, 1.20F, 0.30F)), 0.0F,
            () -> LEAPS_FURTHER, AIR_KICK_ARRIVES), 4.0);
    }

    /**
     * With Focus after that kick: he sinks onto the front foot, springs off flat and long, and both fists go in as his foot comes down. Only the part off
     * the floor is made longer or shorter.
     */
    static SpecialAnimation airKickLunge(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.AIR_KICK_LUNGE, LUNGE_TAKES_OFF, 0.470F, 0.540F, 0.980F, 1.020F);
        return stopsAtEdges(new SpecialAnimation(LUNGE_BLEND, clip, timing, List.of(SpecialHit.AIR_KICK_FISTS), SpecialAims::strikeInTheRush,
            strike(timing, 0.0F, 0.0F, timing.strikes(), fist(body().toolR), fist(body().toolL))),
            SpecialPaths.jumpsAfter(new SpecialPaths.OffTheFloor(LUNGE_TAKES_OFF, timing.strikes()), LUNGE_ARRIVES, LUNGE_STANDS_OFF,
                () -> Math.max(0.0F, SorceryConfig.STRENGTHENED.lungeBlocks.get().floatValue() - LUNGE_DRAWN)));
    }

    /**
     * With Focus in place of the slide he brakes out of the run into the start: both hands on the floor, the seat low, the head up. At 0.62 the rear leg
     * pushes him off, and up to there he can still aim. The run ends a block in front of whoever is nearer than it is long.
     */
    static MissAnimation sprinterStart(AnimationAccessor<MissAnimation> clip) {
        float ends = 0.917F;
        // It has no way back of its own: before its end he is gone or brakes.
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.VANISHING_SPRINT, 0.570F, SPRINT_PUSHES_OFF, ends - 0.002F, ends - 0.001F, ends).down();
        MoveCoordFunctions.MoveCoordSetter way = SpecialPaths.endsInFront(ends, 1.0F);
        return new MissAnimation(RUNNING_BLEND, clip, timing, SPRINT_PUSHES_OFF)
            .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, way)
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
    }

    /**
     * In the Zone in place of the slide: he brakes over the left foot, stamps with the right one in front, turns the trunk away and charges the right fist at the left
     * hip. Then the right leg drives him off, the trunk turns through, and he glides low over the floor with the fist far behind him.
     */
    static GlideAnimation zoneGlide(AnimationAccessor<GlideAnimation> clip) {
        GlideAnimation glide = new GlideAnimation(RUNNING_BLEND, clip);
        MoveCoordFunctions.MoveCoordSetter way = SpecialPaths.runsInTheZone(ZoneGlideRules.WAY, SorceryConfig.STRENGTHENED.glideBlocks, GLIDE_STANDS_OFF, other -> true);
        glide.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, way)
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        return glide;
    }

    /** Its blow, out of the last pictures of the glide: the hips go round, and the fist comes over them into whoever stands there. With nobody there he stands in that pose. */
    static SpecialAnimation zoneBlow(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.goesOn(SpecialPhases.ZONE_GLIDE, 0.200F, 0.620F, 1.060F);
        return stopsAtEdges(new SpecialAnimation(0.05F, clip, timing, List.of(SpecialHit.ZONE_GLIDE), SpecialAims::strikeInTheRush,
            strike(timing, 0.0F, 0.0F, GLIDE_BLOW_ARRIVES - 0.030F, fist(body().toolR))), SpecialPaths.endsInFront(GLIDE_BLOW_ARRIVES, GLIDE_BLOW_STANDS_OFF));
    }

    /** Nobody to come out behind: he brakes, slides and stands. */
    static MissAnimation sprintStop(AnimationAccessor<MissAnimation> clip) {
        return new MissAnimation(clip, SpecialTiming.missed(SpecialPhases.VANISHING_SPRINT, 0.880F, 0.920F).movingOn())
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
    }

    /** Nothing meets him while this plays, and what is shot flies on through him. */
    static ActionAnimation nobodyHitsHim(float blend, AnimationAccessor<ActionAnimation> clip) {
        return new ActionAnimation(blend, clip, Armatures.BIPED) {
            {
                this.stateSpectrumBlueprint.newTimePair(0.0F, Float.MAX_VALUE)
                    .addState(EntityState.ATTACK_RESULT, source -> AttackResult.ResultType.MISSED)
                    .addState(EntityState.PROJECTILE_IMPACT_RESULT, DodgeAnimation.IGNORE_ALL_PROJECTILES);
            }
        };
    }

    /**
     * He has come out behind whoever shot, with the right fist far behind him, and one long step takes the whole body through it. Drawn for somebody 3.5
     * blocks away; the step alone is made longer or shorter. It is the second part of the answer: nothing gets at him before the blow has landed or gone past.
     */
    static SpecialAnimation lungeFromBehind(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.COUNTER_LUNGE, SHOT_LUNGE_STEPS, 0.420F, 0.500F, 0.880F, 0.940F);
        return stopsAtEdges(new SpecialAnimation(0.0F, clip, timing, List.of(SpecialHit.COUNTER_SHOT), SpecialAims::strikeInTheRush,
            strike(timing, 0.0F, 0.0F, timing.strikes(), fist(body().toolR))).protectedAsOnTheCardOf(SpecialMove.COUNTER_BARRAGE),
            SpecialPaths.jumpsAfter(new SpecialPaths.OffTheFloor(SHOT_LUNGE_STEPS, timing.strikes()), SHOT_LUNGE_ARRIVES, LUNGE_STANDS_OFF, () -> LEAPS_FURTHER));
    }

    /**
     * The same with a full gauge: he has come out near him, low and wound up to the left, waits there until that one has turned round, and one step takes the
     * left fist into his face. Drawn for somebody 1.8 blocks away.
     */
    static SpecialAnimation hookFromBehind(AnimationAccessor<SpecialAnimation> clip) {
        SpecialTiming timing = SpecialTiming.of(SpecialPhases.COUNTER_BEHIND_HOOK, SHOT_HOOK_WAITS, 0.330F, 0.410F, 0.860F, 0.980F);
        return stopsAtEdges(new SpecialAnimation(0.0F, clip, timing, List.of(SpecialHit.COUNTER_SHOT), SpecialAims::strikeInTheRush,
            strike(timing, 0.0F, 0.0F, timing.strikes(), fist(body().toolL))).protectedAsOnTheCardOf(SpecialMove.COUNTER_BARRAGE),
            SpecialPaths.jumpsAfter(new SpecialPaths.OffTheFloor(SHOT_HOOK_STEPS, timing.strikes()), SHOT_HOOK_ARRIVES, HOOK_STANDS_OFF, () -> LEAPS_FURTHER));
    }

    /** Seconds of {@link SorcerySpecials#KICKED_OFF} that have passed for somebody whom the Air Kick met so long ago. */
    public static float kickedOffSince(float seconds) {
        return StrengthenedRules.kickedOff(seconds, SorceryConfig.HIT_STOP.impactSeconds(SpecialHit.AIR_KICK), SpecialFalls.FOLDED_OVER_THE_LEG);
    }

    /** He stands ready from 0.12 to 1.25 and lets the arms sink after that. All stances share these times. */
    static StanceAnimation stance(AnimationAccessor<StanceAnimation> clip) {
        return new StanceAnimation(BLEND, clip,
            SpecialTiming.of(SpecialPhases.COUNTER_STANCE, 0.120F, 0.120F, STANCE_CLOSES, 1.300F, 1.700F).movingOn());
    }

    /**
     * His head leaves the line of the blow, and the left fist is there. Then he steps in and punches with both hands in turn, and after
     * one breath the whole body goes through the right fist. All blows meet whoever struck, and he stays in front of him; whoever stands beside that one
     * gets the punches and the last blow too.
     */
    static SpecialAnimation answer(AnimationAccessor<SpecialAnimation> clip) {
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
        return new SpecialAnimation(ANSWER_BLEND, clip, timing, List.copyOf(hits), SpecialAims::answerEverybodyInFront, strikes.toArray(Phase[]::new)).protectedAsOnTheCardOf(SpecialMove.COUNTER_BARRAGE)
            .addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way)
            .addProperty(ActionAnimationProperty.COORD_SET_TICK, way)
            .addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
    }

    /**
     * One charge: a long stride onto the left foot, a second one out of which he throws himself onto the hip, each longer than a step
     * of his run, and he slides on at twice the speed of a sprint. The sole stays at the shin of the first enemy it comes to, wherever on the way he stands, and the kick
     * follows. When he blocks, the slide ends there and he sits for the endlag. With nobody there he brakes and rolls
     * ({@link SorcerySpecials#SLIDE_MISS}).
     */
    static SpecialAnimation slide(AnimationAccessor<SpecialAnimation> clip, @Nullable RunUp.Brakes brakes) {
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
    static <A extends StaticAnimation> A givesTheSprintBack(A clip) {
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
     * The two clips of the cartwheel to one side. He looks at the enemy when it begins and cannot turn after that; 1.8 blocks to
     * the side are part of the drawing. After a miss he slides on, low, with a hand on the floor.
     *
     * @param file of the kick; the name of the other one begins with it
     * @param toTheLeft then the right leg kicks, the one away from the side he goes to
     */
    static SpecialClips.Side cartwheel(AnimationBuilder builder, String file, boolean toTheLeft) {
        AnimationAccessor<SpecialAnimation> kick = builder.nextAccessor(file, clip -> {
            SpecialTiming timing = SpecialTiming.of(SpecialPhases.CARTWHEEL_KICK, 0.170F, 0.367F, WHEEL_KICKED, 0.900F, 0.940F);
            return stopsAtEdges(new SpecialAnimation(BLEND, clip, timing, List.of(SpecialHit.CARTWHEEL_KICK), SpecialAims::strikeTheOneInFront,
                strike(timing, 0.0F, 0.0F, timing.strikes(), foot(toTheLeft ? body().legR : body().legL))).slipsBlows(WHEEL_SLIPS_FROM, WHEEL_SLIPS_UNTIL),
                MoveCoordFunctions.RAW_COORD);
        });
        AnimationAccessor<MissAnimation> miss = builder.nextAccessor(file + "_miss", clip ->
            staggers(clip, SpecialTiming.missed(SpecialPhases.CARTWHEEL_KICK, 0.990F, 1.050F)));
        return new SpecialClips.Side(kick, new SpecialClips.Miss(miss, WHEEL_KICKED));
    }

    /**
     * The two clips of the liver blow to one side. The two sides are drawn apart: to the left the front foot goes out and the lead hand
     * strikes, to the right the rear ones do. The head goes under the blow, one leap takes him a quarter round the enemy, and from there the hook goes
     * under the ribs. After a miss the fist pulls him round, and the other foot has to step across to catch him.
     *
     * @param file of the hook; the name of the other one begins with it
     */
    static SpecialClips.Side liverBlow(AnimationBuilder builder, String file, boolean toTheLeft) {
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
        return new SpecialClips.Side(hook, new SpecialClips.Miss(miss, HOOKED));
    }
}
