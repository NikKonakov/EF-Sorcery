package com.sorcery.epicfightsorcery.special;

import java.util.Optional;
import net.minecraft.util.Mth;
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
 * Mahito goes round the enemy, and at the end of the clip he looks back at him. Only the drawing
 * has turned then: for Epic Fight the body still faces the old way, and the next clip would begin
 * with a spin. So at one moment the body turns as far as the drawing has, and the picture is turned
 * back by as much. Nobody sees that; from there on the clip ends, and the next one begins, the new
 * way round. The server and every client do it for themselves, at the same moment of the clip.
 * <p>
 * The player's own view turns more slowly and is {@code client/RoundCamera}'s work.
 */
public final class TurnRound {
    private TurnRound() {}

    /**
     * When and how far a clip turns.
     *
     * @param bodyAt    seconds in the clip: the drawing has gone round, and no other clip may follow yet
     * @param degrees   how far he has turned from the way he faced at the start, with the sign of a yaw: more than 0 is to his right
     * @param viewFrom  seconds in the clip at which the player's view begins to go round
     * @param viewUntil and at which it is done. Before he is free again: from then on Epic Fight turns the body to the view
     */
    public record Turn(float bodyAt, float degrees, float viewFrom, float viewUntil) {

        /** How much of the whole turn the view has done, 0 to 1: slow, fast, slow. */
        public float viewTurned(float seconds) {
            float done = Mth.clamp((seconds - viewFrom) / (viewUntil - viewFrom), 0.0F, 1.0F);
            return done * done * (3.0F - 2.0F * done);
        }

        /** The same turn in a clip that begins so many seconds after the start of this one. */
        public Turn seenFrom(float seconds) {
            return new Turn(bodyAt - seconds, degrees, viewFrom - seconds, viewUntil - seconds);
        }
    }

    /** The turn of a clip, on the clip itself: {@code client/RoundCamera} asks for it. */
    private static final StaticAnimationProperty<Turn> OF_CLIP = new StaticAnimationProperty<>();

    /** The turn of this clip, if it has one. */
    public static Optional<Turn> of(StaticAnimation clip) {
        return clip.getProperty(OF_CLIP);
    }

    /** Adds the turn to a clip whose drawing ends the other way round. */
    public static void addTo(ActionAnimation clip, Turn turn) {
        clip.addProperty(OF_CLIP, turn);
        // The pause of the clip works on the turned picture: there he faces the way his stance does.
        PoseModifier pause = clip.getProperty(StaticAnimationProperty.POSE_MODIFIER).orElse(null);
        clip.addProperty(StaticAnimationProperty.POSE_MODIFIER, (self, pose, patch, time, partialTick) -> {
            if (isTurned(self, patch, turn)) {
                turnBack(pose, patch, turn.degrees());
            }
            if (pause != null) {
                pause.modify(self, pose, patch, time, partialTick);
            }
        });
        clip.addEvents(AnimationEvent.InTimeEvent.create(turn.bodyAt(), (AnimationEvent.E0) (patch, self, params) -> {
            if (patch instanceof PlayerPatch<?> player) {
                float yaw = Mth.wrapDegrees(player.getYRot() + turn.degrees());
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
                Vec3 drawn = new Vec3(move.x, move.y, move.z).yRot(turn.degrees() * Mth.DEG_TO_RAD);
                move.x = (float) drawn.x;
                move.z = (float) drawn.z;
            }
            return move;
        };
    }
}
