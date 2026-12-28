package com.sorcery.epicfightsorcery.energy.skills;

import java.util.function.Consumer;
import javax.annotation.Nullable;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.MainFrameAnimation;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The body in the {@link CursedJump}: the charge, the jump and the landing. Unlike an attack or a step the clip moves nobody: he stands, or he flies with the
 * speed the jump gave him and steers as in any jump.
 */
public final class CursedJumpAnimation extends MainFrameAnimation {

    /** Seconds the body takes from its stance into the first picture of the crouch. */
    public static final float BLENDS_IN = 0.08F;
    /** Seconds until he is down in the crouch, {@link #BLENDS_IN} among them; the trembling after it is the charge. Measured in the clip. */
    public static final float SINKS = 0.30F;
    /** The same from one picture of the jump into the next. */
    public static final float GOES_OVER = 0.05F;
    /** Seconds from one crouch into the other, when an enemy above comes into view or is lost. */
    public static final float TURNS_TO_HIM = 0.12F;
    /** So long, in seconds of the jump's clip, his legs push before the feet leave the ground. */
    public static final float PUSHES = 0.10F;
    /** So long, in seconds of that clip, a leg comes down in a push off the air before the sole meets it. */
    public static final float MEETS_THE_AIR = 0.07F;
    /** The fist of the jump at an enemy meets him, in seconds of its clip. */
    public static final float FIST_MEETS = 0.19F;

    /**
     * @param blend  seconds from whatever he did before into the first picture
     * @param locked seconds in which he can do nothing else and stands still; he may turn
     * @param at     seconds in the clip at which something happens on the server
     * @param then   what happens there, or null
     */
    public CursedJumpAnimation(AnimationAccessor<? extends CursedJumpAnimation> accessor, float blend, float locked, float at, @Nullable Consumer<ServerPlayerPatch> then) {
        super(blend, accessor, Armatures.BIPED);
        if (locked > 0.0F) {
            newTimePair(0.0F, locked);
            addState(EntityState.MOVEMENT_LOCKED, true);
            addState(EntityState.UPDATE_LIVING_MOTION, false);
            addState(EntityState.COMBO_ATTACKS_DOABLE, false);
            addState(EntityState.SKILL_EXECUTABLE, false);
            addState(EntityState.CAN_USE_ITEM, false);
            addState(EntityState.INACTION, true);
        }
        addProperty(StaticAnimationProperty.FIXED_HEAD_ROTATION, true);
        if (then != null) {
            addEvents(AnimationEvent.InTimeEvent.create(at, (AnimationEvent.E0) (patch, self, params) -> {
                if (patch instanceof ServerPlayerPatch player) {
                    then.accept(player);
                }
            }, AnimationEvent.Side.SERVER));
        }
    }

    /** As long as he can do nothing else his body also stays turned the way it was turned as the clip began, wherever he looks. */
    public CursedJumpAnimation staysTurned() {
        addState(EntityState.TURNING_LOCKED, true);
        return this;
    }
}
