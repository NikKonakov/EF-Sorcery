package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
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
 * Movesets with STAND-IN hits, and weapon presets, of the three character fighting styles (the author's
 * request of Dec 20; see {@link FightingStyle}).
 * <p>
 * Each style has its own stance, walk and run ({@link #living}, its own clips since Dec 23) and the
 * Divergent Fist combo with one hit swapped for the one clip the animation side has delivered
 * for that character: the three motion studies under {@code biped/lab}. Which hit is swapped is a rule, {@code fist/FightingStyleRules.swappedComboHit},
 * and a unit test keeps the three apart. No clip is made or changed here; the lab clips keep
 * their registration from {@code SorceryAnimations}, where their hit windows are marked as a
 * first guess.
 * <p>
 * This is a gameplay-side class on purpose: {@code SorceryMovesets} and {@code SorceryItemPresets}
 * are reserved for the animation side ({@code docs/agent-coordination.md}). When the full
 * hits arrive (per character: four combo hits, a sprint attack, an air attack), the lists below
 * are where they go, and the stand-in swaps go away. A fourth combo hit needs no other change: the rules read the combo by position
 * ({@code fist/FightingStyleRules.finisherIndex}). New ground hits have to keep the speed rule,
 * {@code fist/FightingStyleRules.followsAttackSpeed}.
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
        () -> base(FightingStyle.STEP_IN).addComboAttacks(
            SorceryAnimations.DIVERGENT_FIST_AUTO_1,
            SorceryAnimations.LAB_STEP_IN_CROSS,
            SorceryAnimations.DIVERGENT_FIST_AUTO_3,
            SorceryAnimations.DIVERGENT_FIST_DASH,
            Animations.FIST_AIR_SLASH));

    /** Braced: the third hit is the wide swing over a planted leg, {@code biped/lab/braced_sweep}. */
    public static final DeferredMoveset BRACED_MOVESET = MOVESETS.registerMoveset("style_braced",
        () -> base(FightingStyle.BRACED).addComboAttacks(
            SorceryAnimations.DIVERGENT_FIST_AUTO_1,
            SorceryAnimations.DIVERGENT_FIST_AUTO_2,
            SorceryAnimations.LAB_BRACED_SWEEP,
            SorceryAnimations.DIVERGENT_FIST_DASH,
            Animations.FIST_AIR_SLASH));

    /** Folding: the first hit is the long reach out of a coil, {@code biped/lab/folding_reach}. */
    public static final DeferredMoveset FOLDING_MOVESET = MOVESETS.registerMoveset("style_folding",
        () -> base(FightingStyle.FOLDING).addComboAttacks(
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
     * The clips a style stands, walks and runs in. Epic Fight calls these "living motions".
     *
     * @param idle standing in battle mode
     * @param walk walking, and walking after a target
     * @param run  sprinting
     */
    public record Living(AnimationAccessor<? extends StaticAnimation> idle,
                         AnimationAccessor<? extends StaticAnimation> walk,
                         AnimationAccessor<? extends StaticAnimation> run) {}

    /**
     * Each style has its own stance, walk and run (the author's word of 2026-12-21: a viewer
     * should name the style from the movement alone, and the old stance and run are not wanted).
     * One entry per style, so one style's clips can be replaced without touching the others.
     * <p>
     * The default style's three clips are also written in {@code SorceryMovesets.DIVERGENT_FIST},
     * the moveset they are played from. It is listed here too, so that one method answers for
     * all four styles.
     */
    public static Living living(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> new Living(
                SorceryAnimations.DIVERGENT_FIST_B_IDLE,
                SorceryAnimations.DIVERGENT_FIST_B_WALK,
                SorceryAnimations.DIVERGENT_FIST_B_RUN);
            case STEP_IN -> new Living(
                SorceryAnimations.COMPACT_B_IDLE,
                SorceryAnimations.COMPACT_B_WALK,
                SorceryAnimations.COMPACT_B_RUN);
            case BRACED -> new Living(
                SorceryAnimations.PLANTED_B_IDLE,
                SorceryAnimations.PLANTED_B_WALK,
                SorceryAnimations.PLANTED_B_RUN);
            case FOLDING -> new Living(
                SorceryAnimations.LOOSE_B_IDLE,
                SorceryAnimations.LOOSE_B_WALK,
                SorceryAnimations.LOOSE_B_RUN);
        };
    }

    /**
     * Whether a standing clip is the stance of one of the four styles. A client asks this about
     * the clip Epic Fight would play for a player who stands still: yes means the player fights
     * with bare hands in a style, and no message from the server is needed to know it.
     *
     * @param idle the clip registered for standing still, or null when there is none
     */
    public static boolean isStyleStance(AssetAccessor<? extends StaticAnimation> idle) {
        for (FightingStyle style : FightingStyle.values()) {
            if (living(style).idle().equals(idle)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The start of a character style's moveset: its own stance, walk and run ({@link #living}).
     * The combo is added by the caller. Epic Fight reads the combo list by position: the last
     * entry is the air attack, the one before it the dash attack, everything earlier the ground
     * combo; the last ground hit is the one the style's finisher numbers apply to.
     */
    private static Moveset.Builder base(FightingStyle style) {
        Living living = living(style);
        SorceryStandardMotions.Motions motions = SorceryStandardMotions.of(style);
        return Moveset.builder()
            .addLivingMotionModifier(LivingMotions.IDLE, living.idle())
            .addLivingMotionModifier(LivingMotions.WALK, living.walk())
            .addLivingMotionModifier(LivingMotions.CHASE, living.walk())
            .addLivingMotionModifier(LivingMotions.RUN, living.run())
            // Crouch, crouched step, jump, fall and landing of the style.
            .addLivingMotionModifier(LivingMotions.KNEEL, motions.kneel())
            .addLivingMotionModifier(LivingMotions.SNEAK, motions.sneak())
            .addLivingMotionModifier(LivingMotions.JUMP, motions.jump())
            .addLivingMotionModifier(LivingMotions.FALL, motions.fall())
            .addLivingMotionModifier(LivingMotions.LANDING_RECOVERY, motions.landing());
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
