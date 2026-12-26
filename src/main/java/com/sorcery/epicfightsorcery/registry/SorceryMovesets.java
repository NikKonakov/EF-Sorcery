package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.ex_cap.data.Moveset;
import yesman.epicfight.registry.deferred.MovesetRegister;
import yesman.epicfight.registry.deferred.holders.DeferredMoveset;

/**
 * Movesets: which animations a weapon style uses.
 */
public final class SorceryMovesets {
    private SorceryMovesets() {}

    public static final MovesetRegister REGISTRY = MovesetRegister.create(EpicFightSorcery.MOD_ID);

    /**
     * Divergent Fist, the plain style: its own four combo hits, sprint attack and air attack
     * ({@link SorceryStyleHits}), its own stance, walk and run (all since Dec 23) and its own block
     * ({@link SorceryDefense}).
     * {@code SorceryFightingStyles.living} names the same stance, walk and run, and a GameTest
     * keeps the two lists equal.
     */
    public static final DeferredMoveset DIVERGENT_FIST = REGISTRY.registerMoveset("divergent_fist",
        () -> SorceryEntries.addTo(SorceryIdleScenes.addTo(SorceryDefense.addTo(Moveset.builder(), FightingStyle.DIVERGENT), FightingStyle.DIVERGENT),
                FightingStyle.DIVERGENT)
            .addLivingMotionModifier(LivingMotions.IDLE, SorceryAnimations.DIVERGENT_FIST_B_IDLE)
            .addLivingMotionModifier(LivingMotions.WALK, SorceryAnimations.DIVERGENT_FIST_B_WALK)
            .addLivingMotionModifier(LivingMotions.CHASE, SorceryAnimations.DIVERGENT_FIST_B_WALK)
            .addLivingMotionModifier(LivingMotions.RUN, SorceryAnimations.DIVERGENT_FIST_B_RUN)
            .addComboAttacks(SorceryStyleHits.of(FightingStyle.DIVERGENT).inEpicFightsOrder())
            // Crouch, crouched step, jump, fall and landing of the style.
            .addLivingMotionModifier(LivingMotions.KNEEL, SorceryStandardMotions.of(FightingStyle.DIVERGENT).kneel())
            .addLivingMotionModifier(LivingMotions.SNEAK, SorceryStandardMotions.of(FightingStyle.DIVERGENT).sneak())
            .addLivingMotionModifier(LivingMotions.JUMP, SorceryStandardMotions.of(FightingStyle.DIVERGENT).jump())
            .addLivingMotionModifier(LivingMotions.FALL, SorceryStandardMotions.of(FightingStyle.DIVERGENT).fall())
            .addLivingMotionModifier(LivingMotions.LANDING_RECOVERY, SorceryStandardMotions.of(FightingStyle.DIVERGENT).landing())
            .addLivingMotionModifier(SorceryGestures.MOTION, SorceryGestures.of(FightingStyle.DIVERGENT))
    );
}
