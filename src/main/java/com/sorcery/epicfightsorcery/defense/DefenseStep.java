package com.sorcery.epicfightsorcery.defense;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.special.SpecialPaths;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.property.AnimationEvent.InTimeEvent;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.types.DodgeAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.EntityState.StateFactor;
import yesman.epicfight.api.utils.datastructure.ParameterizedHashMap;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The dash or a dodge of a bare-hand fighting style. Epic Fight's dodge clip, with these differences:
 * <ul>
 *   <li>Blows miss him only for the first part of it, as long as {@link DefenseNumbers} says. Epic Fight's own
 *       protects from the first picture to the last.</li>
 *   <li>He does not slide over an edge.</li>
 *   <li>A speed effect does not make it longer: it ends where the drawing puts the feet.</li>
 * </ul>
 */
public final class DefenseStep extends DodgeAnimation {

    private static final float BLEND = 0.05F;
    /** The room a standing player takes up, a little narrower: Epic Fight's own numbers for its Step. */
    private static final float WIDTH = 0.6F;
    private static final float HEIGHT = 1.65F;

    private final FightingStyle style;
    private final DefenseMove move;
    private final float free;

    /** @param free seconds in the clip from which he can punch, block, walk and dodge again; the way is done by then */
    public DefenseStep(AnimationAccessor<? extends DefenseStep> accessor, FightingStyle style, DefenseMove move, float free) {
        super(BLEND, free, accessor, WIDTH, HEIGHT, Armatures.BIPED);
        this.style = style;
        this.move = move;
        this.free = free;
        this.addProperty(ActionAnimationProperty.AFFECT_SPEED, false);
        this.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        this.addEvents(InTimeEvent.create(0.0F, Animations.ReusableSources.PLAY_STEPPING_SOUND, AnimationEvent.Side.CLIENT));
    }

    public FightingStyle style() {
        return this.style;
    }

    public DefenseMove move() {
        return this.move;
    }

    /** Seconds in the clip from which he can do something else. */
    public float free() {
        return this.free;
    }

    /** Do blows still miss him at this moment of the clip? Asked on both sides. */
    public boolean protectsAt(float time) {
        return time < SorceryConfig.defense(this.style).protectedSeconds(this.move);
    }

    @Override
    public void begin(LivingEntityPatch<?> patch) {
        super.begin(patch);
        if (patch instanceof ServerPlayerPatch player) {
            StyleDefense.stepBegins(player, this);
        }
    }

    @Override
    public ParameterizedHashMap<StateFactor<?>> getStatesMap(LivingEntityPatch<?> patch, float time) {
        // Epic Fight makes this map anew for every question.
        ParameterizedHashMap<StateFactor<?>> states = super.getStatesMap(patch, time);
        if (!protectsAt(time)) {
            states.remove(EntityState.ATTACK_RESULT);
            states.remove(EntityState.PROJECTILE_IMPACT_RESULT);
        }
        return states;
    }

    @Override
    public <T> T getState(StateFactor<T> factor, LivingEntityPatch<?> patch, float time) {
        boolean protection = factor == EntityState.ATTACK_RESULT || factor == EntityState.PROJECTILE_IMPACT_RESULT;
        return protection && !protectsAt(time) ? factor.defaultValue() : super.getState(factor, patch, time);
    }
}
