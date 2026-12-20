package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.ex_cap.data.Moveset;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.deferred.ItemPresetRegister;
import yesman.epicfight.registry.deferred.MovesetRegister;
import yesman.epicfight.registry.deferred.holders.DeferredMoveset;
import yesman.epicfight.registry.deferred.holders.DeferredWeapon;
import yesman.epicfight.registry.entries.EpicFightProviderConditionals;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.WeaponCapability;

/**
 * STAND-IN movesets and weapon presets of the three character fighting styles (the author's
 * request of Dec 20; see {@link FightingStyle}).
 * <p>
 * Each style is the Divergent Fist moveset with one hit of the ground combo swapped for the one
 * clip the animation side has delivered for that character: the three motion studies under
 * {@code biped/lab}. Which hit is swapped is a rule, {@code fist/FightingStyleRules.swappedComboHit},
 * and a unit test keeps the three apart. No clip is made or changed here; the lab clips keep
 * their registration from {@code SorceryAnimations}, where their hit windows are marked as a
 * first guess.
 * <p>
 * This is a gameplay-side class on purpose: {@code SorceryMovesets} and {@code SorceryItemPresets}
 * are reserved for the animation side ({@code docs/agent-coordination.md}). When the full
 * movesets arrive (per character: four combo hits, a sprint attack, an air attack), the lists
 * below are where they go, and the stand-in swaps go away.
 * <p>
 * The presets are never bound to an item. {@code fist/SorcererFist} builds a weapon capability
 * from the preset of a Sorcerer's style and gives it to Epic Fight for the empty main hand. Like
 * {@code epicfight_sorcery:divergent_fist} they are in the fist category and add no numbers; a
 * style's numbers are in the config section {@code style}.
 */
public final class SorceryFightingStyles {
    private SorceryFightingStyles() {}

    /** A second register next to {@code SorceryMovesets.REGISTRY}; NeoForge allows several per mod. */
    public static final MovesetRegister MOVESETS = MovesetRegister.create(EpicFightSorcery.MOD_ID);
    public static final ItemPresetRegister PRESETS = ItemPresetRegister.create(EpicFightSorcery.MOD_ID);

    /** Step-in: the second hit is the short straight with a step, {@code biped/lab/step_in_cross}. */
    public static final DeferredMoveset STEP_IN_MOVESET = MOVESETS.registerMoveset("style_step_in",
        () -> base().addComboAttacks(
            SorceryAnimations.DIVERGENT_FIST_AUTO_1,
            SorceryAnimations.LAB_STEP_IN_CROSS,
            SorceryAnimations.DIVERGENT_FIST_AUTO_3,
            SorceryAnimations.DIVERGENT_FIST_DASH,
            Animations.FIST_AIR_SLASH));

    /** Braced: the third hit is the wide swing over a planted leg, {@code biped/lab/braced_sweep}. */
    public static final DeferredMoveset BRACED_MOVESET = MOVESETS.registerMoveset("style_braced",
        () -> base().addComboAttacks(
            SorceryAnimations.DIVERGENT_FIST_AUTO_1,
            SorceryAnimations.DIVERGENT_FIST_AUTO_2,
            SorceryAnimations.LAB_BRACED_SWEEP,
            SorceryAnimations.DIVERGENT_FIST_DASH,
            Animations.FIST_AIR_SLASH));

    /** Folding: the first hit is the long reach out of a coil, {@code biped/lab/folding_reach}. */
    public static final DeferredMoveset FOLDING_MOVESET = MOVESETS.registerMoveset("style_folding",
        () -> base().addComboAttacks(
            SorceryAnimations.LAB_FOLDING_REACH,
            SorceryAnimations.DIVERGENT_FIST_AUTO_2,
            SorceryAnimations.DIVERGENT_FIST_AUTO_3,
            SorceryAnimations.DIVERGENT_FIST_DASH,
            Animations.FIST_AIR_SLASH));

    public static final DeferredWeapon STEP_IN = preset("style_step_in", STEP_IN_MOVESET);
    public static final DeferredWeapon BRACED = preset("style_braced", BRACED_MOVESET);
    public static final DeferredWeapon FOLDING = preset("style_folding", FOLDING_MOVESET);

    /** The weapon preset a style's bare hands are built from. */
    public static DeferredWeapon presetOf(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> SorceryItemPresets.DIVERGENT_FIST;
            case STEP_IN -> STEP_IN;
            case BRACED -> BRACED;
            case FOLDING -> FOLDING;
        };
    }

    /**
     * What every style shares with the Divergent Fist moveset: the stance, the walk and the run.
     * Epic Fight reads the combo list by position: the last entry is the air attack, the one
     * before it the dash attack, everything earlier the ground combo.
     */
    private static Moveset.Builder base() {
        return Moveset.builder()
            .addLivingMotionModifier(LivingMotions.IDLE, SorceryAnimations.DIVERGENT_FIST_IDLE)
            .addLivingMotionModifier(LivingMotions.WALK, Animations.BIPED_WALK)
            .addLivingMotionModifier(LivingMotions.CHASE, Animations.BIPED_WALK)
            .addLivingMotionModifier(LivingMotions.RUN, SorceryAnimations.DIVERGENT_FIST_RUN);
    }

    /** Built like {@code SorceryItemPresets.DIVERGENT_FIST}, with the style's moveset. */
    private static DeferredWeapon preset(String name, DeferredMoveset moveset) {
        return PRESETS.registerWeapon(name,
            () -> WeaponCapability.builder()
                .category(CapabilityItem.WeaponCategories.FIST)
                .setTierValues(0, 0.0D, 0.0D, 0.0D)
                .addMoveset(CapabilityItem.Styles.COMMON, moveset)
                .addConditionals(EpicFightProviderConditionals.DEFAULT_1H_WIELD_STYLE));
    }
}
