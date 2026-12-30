package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import java.util.function.Consumer;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The body in the {@link Rubble}: from the first pull at the ground to the throw. He can do nothing else until {@link RubbleForm#free}, but he turns
 * with his view until the stone leaves his hands, so he can follow somebody who runs. The hands are empty in this move, so the clip keeps the place of the stone in the joint of
 * the held weapon, {@link #STONE}.
 */
public final class RubbleAnimation extends ActionAnimation {

    /** The joint in which the clip carries the stone: its middle, x to his right, y ahead, z up. Only from the first pull to the release. */
    public static final String STONE = "Tool_R";

    private static final float BLEND = 0.15F;
    /** A hole deeper than this stops his steps, in blocks. */
    private static final double TOO_DEEP = 2.5;

    private final RubbleForm form;

    public RubbleAnimation(AnimationAccessor<? extends RubbleAnimation> accessor, RubbleForm form) {
        super(BLEND, form.free(), accessor, Armatures.BIPED);
        this.form = form;
        removeState(EntityState.TURNING_LOCKED);
        newTimePair(form.releases(), form.free());
        addState(EntityState.TURNING_LOCKED, true);
        addProperty(ActionAnimationProperty.AFFECT_SPEED, false);
        addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, TOO_DEEP));
        addEvents(
            on(form.tears(), patch -> Rubble.tearsOut(patch, form)),
            on(form.charges(), Rubble::charges),
            on(form.releases(), Rubble::throwsIt));
    }

    private static AnimationEvent.InTimeEvent<?> on(float seconds, Consumer<ServerPlayerPatch> what) {
        return AnimationEvent.InTimeEvent.create(seconds, (AnimationEvent.E0) (patch, self, params) -> {
            if (patch instanceof ServerPlayerPatch player) {
                what.accept(player);
            }
        }, AnimationEvent.Side.SERVER);
    }

    public RubbleForm form() {
        return this.form;
    }
}
