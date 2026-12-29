package com.sorcery.epicfightsorcery.combat.fist;

import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import java.util.Map;
import java.util.function.DoubleSupplier;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.EntityState.StateFactor;
import yesman.epicfight.api.utils.datastructure.ParameterizedHashMap;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The last hit of a ground combo. It has a price: from the moment its hit window closes he stands in the struck pose and can
 * do nothing, no new series, no step, no block and no dodge, whether it landed or not. After that comes
 * what is left of {@link BlowPause the pause}.
 * <p>
 * One thing is allowed all the time, or it would be lost: the special that follows a last hit that landed
 * ({@code combat/special/FollowUps}). {@code combat/special/SpecialPress.endsTheSeries} lets it through; to everything else Epic Fight says no by
 * the states below.
 */
public final class SeriesEnd extends ComboAttackAnimation {

    /** What Epic Fight asks before it lets a player do something, and the answers while he can do nothing. */
    private static final Map<StateFactor<Boolean>, Boolean> BUSY = Map.of(
        EntityState.COMBO_ATTACKS_DOABLE, false,
        EntityState.SKILL_EXECUTABLE, false,
        EntityState.MOVEMENT_LOCKED, true,
        EntityState.UPDATE_LIVING_MOTION, false,
        EntityState.TURNING_LOCKED, true,
        EntityState.INACTION, true);

    private final float stands;
    private final DoubleSupplier endlag;
    /** Seconds in the clip at which the hit window of its last blow closes. */
    private final float lastContact;

    /**
     * @param stands seconds in the clip at which he comes to stand; from here the endlag counts
     * @param endlag real seconds; asked every time, because it is a config value. 0 = none
     * @param strikes the blow, or more of them one after the other
     */
    public SeriesEnd(float blend, AnimationAccessor<ComboAttackAnimation> accessor, float stands, DoubleSupplier endlag, Phase... strikes) {
        super(blend, accessor, Armatures.BIPED, strikes);
        this.stands = stands;
        this.endlag = endlag;
        this.lastContact = strikes[strikes.length - 1].contact;
    }

    /**
     * Puts the pause on it, as {@link BlowPause#hold} does on every other hit. Call it last.
     *
     * @param next   seconds in the clip, as drawn, from which something else might follow without the endlag
     * @param chosen real seconds he stands, the endlag among them
     */
    public SeriesEnd pauses(float next, DoubleSupplier chosen) {
        return BlowPause.hold(this, this.lastContact, this.stands, next, chosen, this.endlag, true);
    }

    /**
     * The same for a blow he begins with his back to where he looks: the body keeps the way it has.
     *
     * @param turnsUntil seconds in the clip from which he cannot turn any more, 0 for the whole blow
     */
    public SeriesEnd pausesWithWeapon(float turnsUntil, float next, DoubleSupplier chosen) {
        return BlowPause.hold(this, turnsUntil, this.stands, next, chosen, this.endlag, false);
    }

    /** The same with a weapon in his hands ({@link BlowPause#holdWithWeapon}). */
    public SeriesEnd pausesWithWeapon(float next, DoubleSupplier chosen) {
        return pausesWithWeapon(this.lastContact, next, chosen);
    }

    private boolean isBusy(float time) {
        // Before that he is in the blow, and Epic Fight's own states are right.
        return time >= this.lastContact && BlowPauseRules.isInEndlag(time, this.stands, (float) this.endlag.getAsDouble());
    }

    @Override
    public ParameterizedHashMap<StateFactor<?>> getStatesMap(LivingEntityPatch<?> patch, float time) {
        ParameterizedHashMap<StateFactor<?>> states = super.getStatesMap(patch, time);
        if (isBusy(time)) {
            BUSY.forEach((factor, answer) -> states.put(factor, (Object) answer));
        }
        return states;
    }

    @Override
    @SuppressWarnings("unchecked") // The answer belongs to the question: both are of the same type.
    public <T> T getState(StateFactor<T> factor, LivingEntityPatch<?> patch, float time) {
        Boolean busy = isBusy(time) ? BUSY.get(factor) : null;
        return busy != null ? (T) busy : super.getState(factor, patch, time);
    }
}
