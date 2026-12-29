package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.lang.ref.WeakReference;
import java.util.Optional;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.PoseModifier;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.property.MoveCoordFunctions.MoveCoordGetter;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * A special to the side takes him round the enemy (half a circle, a quarter or an eighth, by style), and at the end of the clip
 * he looks at that one from there. Only the drawing has turned then: for Epic Fight the body still faces the old way, and the next clip
 * would begin with a spin. So at one moment the body turns to the enemy, about as far as the drawing has, and the picture is turned
 * back by as much. Nobody sees that; from there on the clip ends, and the next one begins, the new
 * way round. The server and every client do it for themselves, at the same moment of the clip.
 * <p>
 * The player's own view turns more slowly and is {@code client/RoundCamera}'s work.
 */
public final class TurnRound {
    private TurnRound() {}

    /**
     * When and how far a clip turns. With an enemy, body and view turn to where he really is; the numbers are those of the drawing.
     *
     * @param bodyAt    seconds in the clip: the drawing has gone round, and no other clip may follow yet
     * @param degrees   how far he has turned from the way he faced at the start, with the sign of a yaw: more than 0 is to his right
     * @param viewFrom  seconds in the clip at which the player's view begins to go round when nobody is there. With an enemy it stays
     *                  on him from the first step on ({@link EyesOnHim})
     * @param viewUntil and at which it is done. Before he is free again: from then on Epic Fight turns the body to the view
     * @param aside     degrees by which the view stays to the side of him until just before the end, in the third person: for a clip
     *                  with a blow that his own back would hide
     * @param toHim     false for a blow that sends whoever it meets off to the side: with an enemy too he turns as far as the drawing, or
     *                  body and view would go after the first one who flies
     */
    public record Turn(float bodyAt, float degrees, float viewFrom, float viewUntil, float aside, boolean toHim) {

        public Turn(float bodyAt, float degrees, float viewFrom, float viewUntil, float aside) {
            this(bodyAt, degrees, viewFrom, viewUntil, aside, true);
        }

        public Turn(float bodyAt, float degrees, float viewFrom, float viewUntil) {
            this(bodyAt, degrees, viewFrom, viewUntil, 0.0F);
        }

        /** The same turn, whoever is there. */
        public Turn asDrawn() {
            return new Turn(bodyAt, degrees, viewFrom, viewUntil, aside, false);
        }

        /** Degrees a second of the view as drawn, in the middle, where it is quickest: following the enemy it turns no quicker. */
        public float quickest() {
            return 1.5F * Math.abs(degrees) / (viewUntil - viewFrom);
        }

        /** How much of the whole turn the view has done, 0 to 1: slow, fast, slow. */
        public float viewTurned(float seconds) {
            float done = Mth.clamp((seconds - viewFrom) / (viewUntil - viewFrom), 0.0F, 1.0F);
            return done * done * (3.0F - 2.0F * done);
        }

        /** The same turn in a clip that begins so many seconds after the start of this one. */
        public Turn seenFrom(float seconds) {
            return new Turn(bodyAt - seconds, degrees, viewFrom - seconds, viewUntil - seconds, aside, toHim);
        }
    }

    /** The turn of a clip, on the clip itself: {@code client/RoundCamera} asks for it. */
    private static final StaticAnimationProperty<Turn> OF_CLIP = new StaticAnimationProperty<>();

    /** The turn of this clip, if it has one. */
    public static Optional<Turn> of(StaticAnimation clip) {
        return clip.getProperty(OF_CLIP);
    }

    /** From the drawing he turns no further than this to where the enemy really is, in degrees. */
    private static final float FURTHER_THAN_DRAWN = 60.0F;

    /**
     * Whom somebody goes round, where that one was seen last, and how far the body has turned to him.
     *
     * @param place  null when there is nobody
     * @param turned null while it has not
     */
    public record Round(WeakReference<LivingEntity> enemy, @Nullable Vec3 place, @Nullable Float turned) {}

    /** His round, or null. It is on the entity: as keys of a map the server's player and the client's, who have the same id, are one. */
    @Nullable
    private static Round roundOf(LivingEntity mover) {
        return mover.getData(SorceryAttachments.TURN_ROUND).orElse(null);
    }

    private static void remember(LivingEntity mover, @Nullable Round round) {
        mover.setData(SorceryAttachments.TURN_ROUND, Optional.ofNullable(round));
    }

    /** In the first tick of the clip, not at the key: only then a dash faces the way it goes. */
    private static final float SETS_OUT = 0.02F;

    /** Whoever stood in front of him before he went aside is the one. */
    private static void setsOut(LivingEntityPatch<?> patch, ActionAnimation clip, float seconds, Predicate<LivingEntity> counts) {
        LivingEntity mover = patch.getOriginal();
        LivingEntity enemy = SpecialPaths.whomHeGoesRound(mover, SpecialPaths.onHisLine(mover, patch.getYRot(), clip, seconds), patch.getYRot(), counts).orElse(null);
        remember(mover, new Round(new WeakReference<>(enemy), enemy == null ? null : enemy.position(), null));
    }

    /** For a clip that may also begin later than its first pictures: he looks for him then, too. */
    public static void maySetOutAt(ActionAnimation clip, float seconds) {
        clip.addEvents(AnimationEvent.InTimeEvent.create(seconds, (AnimationEvent.E0) (patch, self, params) -> {
            if (roundOf(patch.getOriginal()) == null) {
                setsOut(patch, clip, seconds, other -> true);
            }
        }, AnimationEvent.Side.BOTH));
    }

    /**
     * Where the one is whom he goes round. Whoever is gone in the middle, dead of the kick or blown up, is still looked at where he was
     * seen last: so body and view go on to the end of the way and stop there. Empty when there was nobody from the start.
     */
    public static Optional<Vec3> whereHeIs(LivingEntity mover, float partialTick) {
        Round round = roundOf(mover);
        if (round == null || round.place() == null) {
            return Optional.empty();
        }
        LivingEntity enemy = round.enemy().get();
        if (enemy == null || enemy.isRemoved() || enemy.level() != mover.level()) {
            return Optional.of(round.place());
        }
        Vec3 place = enemy.getPosition(partialTick);
        remember(mover, new Round(round.enemy(), place, round.turned()));
        return Optional.of(place);
    }

    /** The yaw at which one looks from one place to another. */
    public static float yawTo(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Mth.atan2(to.z - from.z, to.x - from.x)) - 90.0F;
    }

    /** How far his body turns: to the enemy, or as far as the drawing when nobody is there. */
    private static float turnsBy(LivingEntityPatch<?> patch, Turn turn) {
        LivingEntity mover = patch.getOriginal();
        return whereHeIs(mover, 1.0F).map(place -> {
            float off = Mth.wrapDegrees(yawTo(mover.position(), place) - patch.getYRot() - turn.degrees());
            return turn.degrees() + Mth.clamp(off, -FURTHER_THAN_DRAWN, FURTHER_THAN_DRAWN);
        }).orElse(turn.degrees());
    }

    /** How far his body has turned in the clip that plays. */
    private static float turned(LivingEntityPatch<?> patch, Turn turn) {
        Round round = roundOf(patch.getOriginal());
        return round == null || round.turned() == null ? turn.degrees() : round.turned();
    }

    /**
     * The yaw he faces once the clip that plays now has turned him: for whatever happens at a blow that comes before the body turns. Without a turn it is
     * the way he faces.
     */
    static float facesThen(LivingEntityPatch<?> patch) {
        float turns = patch.getAnimator().getPlayerFor(null).getAnimation().get() instanceof StaticAnimation clip
            ? of(clip).filter(turn -> !isTurned(clip, patch, turn)).map(turn -> turnsBy(patch, turn)).orElse(0.0F) : 0.0F;
        return patch.getYRot() + turns;
    }

    /** Has the body turned within the clip that plays now, and the picture been turned back? */
    public static boolean hasTurned(LivingEntityPatch<?> patch) {
        return patch.getAnimator().getPlayerFor(null).getAnimation().get() instanceof StaticAnimation clip
            && of(clip).filter(turn -> isTurned(clip, patch, turn)).isPresent();
    }

    /** Adds the turn to a clip whose drawing ends the other way round. */
    public static void addTo(ActionAnimation clip, Turn turn) {
        addTo(clip, turn, other -> true);
    }

    /** @param counts whom he may go round; he runs past everybody else */
    public static void addTo(ActionAnimation clip, Turn turn, Predicate<LivingEntity> counts) {
        clip.addProperty(OF_CLIP, turn);
        // The pause of the clip works on the turned picture: there he faces the way his stance does.
        PoseModifier pause = clip.getProperty(StaticAnimationProperty.POSE_MODIFIER).orElse(null);
        clip.addProperty(StaticAnimationProperty.POSE_MODIFIER, (self, pose, patch, time, partialTick) -> {
            if (isTurned(self, patch, turn)) {
                turnBack(pose, patch, turned(patch, turn));
            }
            if (pause != null) {
                pause.modify(self, pose, patch, time, partialTick);
            }
        });
        // The ending of a miss goes on with the one of the clip before.
        if (turn.viewFrom() >= 0.0F) {
            // Whom he went round the last time is forgotten at once, also by a clip that asks for nobody.
            clip.addEvents(StaticAnimationProperty.ON_BEGIN_EVENTS, AnimationEvent.SimpleEvent.create(
                (AnimationEvent.E0) (patch, self, params) -> remember(patch.getOriginal(), null), AnimationEvent.Side.BOTH));
            if (turn.toHim()) {
                clip.addEvents(AnimationEvent.InTimeEvent.create(SETS_OUT,
                    (AnimationEvent.E0) (patch, self, params) -> setsOut(patch, clip, SETS_OUT, counts), AnimationEvent.Side.BOTH));
                // Seen in every tick up to the turn, or whoever is gone by then would be looked at where he stood at the start.
                clip.addEvents(AnimationEvent.InPeriodEvent.create(SETS_OUT, turn.bodyAt(),
                    (AnimationEvent.E0) (patch, self, params) -> whereHeIs(patch.getOriginal(), 1.0F), AnimationEvent.Side.BOTH));
            }
        }
        clip.addEvents(AnimationEvent.InTimeEvent.create(turn.bodyAt(), (AnimationEvent.E0) (patch, self, params) -> {
            if (patch instanceof PlayerPatch<?> player) {
                float degrees = turnsBy(patch, turn);
                Round round = roundOf(player.getOriginal());
                if (round != null) {
                    remember(player.getOriginal(), new Round(round.enemy(), round.place(), degrees));
                }
                float yaw = Mth.wrapDegrees(player.getYRot() + degrees);
                // Where the body faced a tick ago too, or it would be drawn spinning for one tick.
                player.setYRotO(yaw);
                // Not sent: every side comes to this moment by itself.
                player.setModelYRot(yaw, false);
            }
        }, AnimationEvent.Side.BOTH));
        clip.getProperty(ActionAnimationProperty.COORD_GET).ifPresent(way ->
            clip.addProperty(ActionAnimationProperty.COORD_GET, goesOnAsDrawn(way, turn)));
    }

    /** Has the body turned in this clip already? The moment the event above fires, and never while Epic Fight blends. */
    private static boolean isTurned(DynamicAnimation clip, LivingEntityPatch<?> patch, Turn turn) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return playing.getAnimation().get() == clip && playing.getElapsedTime() > turn.bodyAt();
    }

    /** Turns a pose, seen from above, against a turn of the body by so many degrees of yaw. */
    public static void turnBack(Pose pose, LivingEntityPatch<?> patch, float degrees) {
        // Straight up in the terms of the root joint, whose own axes lie differently.
        OpenMatrix4f rest = patch.getArmature().searchJointByName("Root").getLocalTransform().removeTranslation();
        Vec3f up = OpenMatrix4f.transform3v(OpenMatrix4f.invert(rest, null), new Vec3f(0.0F, 1.0F, 0.0F), null);
        // A yaw goes clockwise, and Epic Fight reads a rotation the other way round than its axis says (OpenMatrix4f.fromQuaternion):
        // so against the turn it is the number with the other sign. The root stands above the player's own place: nothing to move.
        pose.orElseEmpty("Root").rotation().premul(new Quaternionf().rotationAxis(-degrees * Mth.DEG_TO_RAD, up.x, up.y, up.z));
    }

    /** The last few centimeters of the way are drawn for the old direction of the body. */
    private static MoveCoordGetter goesOnAsDrawn(MoveCoordGetter way, Turn turn) {
        return (self, patch, sheet, prevElapsedTime, elapsedTime) -> {
            Vec3f move = way.get(self, patch, sheet, prevElapsedTime, elapsedTime);
            if (isTurned(self, patch, turn)) {
                Vec3 drawn = new Vec3(move.x, move.y, move.z).yRot(turned(patch, turn) * Mth.DEG_TO_RAD);
                move.x = (float) drawn.x;
                move.z = (float) drawn.z;
            }
            return move;
        };
    }
}
