package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.ex_cap.data.Moveset;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.deferred.MovesetRegister;
import yesman.epicfight.registry.deferred.holders.DeferredMoveset;

/**
 * Movesets: which animations a weapon style uses.
 */
public final class SorceryMovesets {
    private SorceryMovesets() {}

    public static final MovesetRegister REGISTRY = MovesetRegister.create(EpicFightSorcery.MOD_ID);

    /**
     * Divergent Fist: three combo hits, the dash punch, and Epic Fight's own fist air attack
     * (there is no Divergent Fist air clip yet). Stance, walk and run are the plain style's own
     * (since Dec 23); {@code SorceryFightingStyles.living} names the same three, and a GameTest
     * keeps the two lists equal.
     * <p>
     * Epic Fight reads the combo list by position: the last entry is the air attack, the one
     * before it is the dash attack, everything earlier is the ground combo.
     */
    public static final DeferredMoveset DIVERGENT_FIST = REGISTRY.registerMoveset("divergent_fist",
        () -> Moveset.builder()
            .addLivingMotionModifier(LivingMotions.IDLE, SorceryAnimations.DIVERGENT_FIST_B_IDLE)
            .addLivingMotionModifier(LivingMotions.WALK, SorceryAnimations.DIVERGENT_FIST_B_WALK)
            .addLivingMotionModifier(LivingMotions.CHASE, SorceryAnimations.DIVERGENT_FIST_B_WALK)
            .addLivingMotionModifier(LivingMotions.RUN, SorceryAnimations.DIVERGENT_FIST_B_RUN)
            .addComboAttacks(
                SorceryAnimations.DIVERGENT_FIST_AUTO_1,
                SorceryAnimations.DIVERGENT_FIST_AUTO_2,
                SorceryAnimations.DIVERGENT_FIST_AUTO_3,
                SorceryAnimations.DIVERGENT_FIST_DASH,
                Animations.FIST_AIR_SLASH)
            // Crouch, crouched step, jump, fall and landing of the style.
            .addLivingMotionModifier(LivingMotions.KNEEL, SorceryStandardMotions.of(FightingStyle.DIVERGENT).kneel())
            .addLivingMotionModifier(LivingMotions.SNEAK, SorceryStandardMotions.of(FightingStyle.DIVERGENT).sneak())
            .addLivingMotionModifier(LivingMotions.JUMP, SorceryStandardMotions.of(FightingStyle.DIVERGENT).jump())
            .addLivingMotionModifier(LivingMotions.FALL, SorceryStandardMotions.of(FightingStyle.DIVERGENT).fall())
            .addLivingMotionModifier(LivingMotions.LANDING_RECOVERY, SorceryStandardMotions.of(FightingStyle.DIVERGENT).landing())
    );
}
