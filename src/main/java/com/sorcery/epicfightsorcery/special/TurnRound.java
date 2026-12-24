package com.sorcery.epicfightsorcery.special;

import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.property.MoveCoordFunctions.MoveCoordGetter;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * Mahito goes round the enemy, and at the end of the clip he looks back at him. Only the drawing
 * has turned then: for Epic Fight the body still faces the old way, and the next clip would begin
 * with a spin. So at one moment the body turns by half a circle and the picture is turned back by
 * as much. Nobody sees that; from there on the clip ends, and the next one begins, the new way
 * round. The server and every client do it for themselves, at the same moment of the clip.
 * <p>
 * The player's own view turns more slowly and is {@code client/RoundCamera}'s work.
 */
public final class TurnRound {
    private TurnRound() {}

    /** Seconds in the clip: the kick is over, and no other clip may follow yet. */
    static final float BODY_AT = 0.70F;
    /** Seconds in the clip during which the view goes round. */
    private static final float VIEW_FROM = 0.45F;
    private static final float VIEW_UNTIL = 0.75F;

    /** Adds the turn to a clip whose drawing ends the other way round. */
    public static void addTo(SpecialAnimation clip) {
        clip.addProperty(StaticAnimationProperty.POSE_MODIFIER, (self, pose, patch, time, partialTick) -> {
            if (isTurned(self, patch)) {
                turn(pose, patch);
            }
        });
        clip.addEvents(AnimationEvent.InTimeEvent.create(BODY_AT, (AnimationEvent.E0) (patch, self, params) -> {
            if (patch instanceof PlayerPatch<?> player) {
                float yaw = Mth.wrapDegrees(player.getYRot() + 180.0F);
                // Where the body faced a tick ago too, or it would be drawn spinning for one tick.
                player.setYRotO(yaw);
                // Not sent: every side comes to this moment by itself.
                player.setModelYRot(yaw, false);
            }
        }, AnimationEvent.Side.BOTH));
        clip.getProperty(ActionAnimationProperty.COORD_GET).ifPresent(way ->
            clip.addProperty(ActionAnimationProperty.COORD_GET, goesOnAsDrawn(way)));
    }

    /** Has the body turned in this clip already? The moment the event above fires, and never while Epic Fight blends. */
    private static boolean isTurned(DynamicAnimation clip, LivingEntityPatch<?> patch) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return playing.getAnimation().get() == clip && playing.getElapsedTime() > BODY_AT;
    }

    /** Turns a pose by half a circle, seen from above. */
    public static void turn(Pose pose, LivingEntityPatch<?> patch) {
        // Straight up in the terms of the root joint, whose own axes lie differently.
        OpenMatrix4f rest = patch.getArmature().searchJointByName("Root").getLocalTransform().removeTranslation();
        Vec3f up = OpenMatrix4f.transform3v(OpenMatrix4f.invert(rest, null), new Vec3f(0.0F, 1.0F, 0.0F), null);
        // The root stands above the player's own place, so there is nothing to move, only to turn.
        pose.orElseEmpty("Root").rotation().premul(new Quaternionf(up.x, up.y, up.z, 0.0F));
    }

    /** The last few centimeters of the way are drawn for the old direction of the body. */
    private static MoveCoordGetter goesOnAsDrawn(MoveCoordGetter way) {
        return (self, patch, sheet, prevElapsedTime, elapsedTime) -> {
            Vec3f move = way.get(self, patch, sheet, prevElapsedTime, elapsedTime);
            if (isTurned(self, patch)) {
                move.x = -move.x;
                move.z = -move.z;
            }
            return move;
        };
    }

    /**
     * How much of the half circle the view has done, 0 to 1: slow, fast, slow.
     *
     * @param seconds in the clip
     */
    public static float viewTurned(float seconds) {
        float done = Mth.clamp((seconds - VIEW_FROM) / (VIEW_UNTIL - VIEW_FROM), 0.0F, 1.0F);
        return done * done * (3.0F - 2.0F * done);
    }
}
