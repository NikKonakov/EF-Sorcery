package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.AnimationManager.AnimationRegistryEvent;
import yesman.epicfight.api.animation.types.MovementAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.gameasset.Armatures;

/**
 * Stance, walk and run of the four fighting styles, and the one place where every clip of the mod is
 * registered. The ordinary hits are in {@link SorceryStyleHits}.
 * <p>
 * The clips live in {@code assets/epicfight_sorcery/animmodels/animations/biped/...}. The id passed to
 * {@code nextAccessor} is the path of the clip below that folder, without ".json". docs/content/animations.md has the table and the pictures.
 * <p>
 * A clip that no code registers must not lie in that folder: Epic Fight logs an error for it. Clips out
 * of use are in {@code docs/archive/unused-moves/clips}.
 * <p>
 * Play any of them in game with:
 * {@code /epicfight animator play @s epicfight_sorcery:biped/combat/compact_b_auto_1}
 */
public final class SorceryAnimations {
    private SorceryAnimations() {}

    /**
     * Bare hands swing at attack speed 4.0. With this basis the combo clips play exactly as authored
     * when the player has no attack speed bonus, and scale with attack speed otherwise.
     */
    static final float BARE_HAND_ATTACK_SPEED = 4.0F;

    /** Impact multiplier of every combo hit. Carried over from the 2025 version; tune in M3. */
    public static final float COMBO_IMPACT_MULTIPLIER = 2.7F;

    /** Seconds the body takes to blend into a stance, walk or run of a fighting style. Epic Fight's own default. */
    private static final float LIVING_BLEND = 0.15F;

    /** Seconds Folding takes into his run. From the upright stance his trunk goes down almost flat, and that needs longer. */
    private static final float FOLDING_RUN_BLEND = 0.25F;

    // Stance, walk and run of the four fighting styles. The prefixes are the clip files' names:
    // compact is the style Step-in, planted is Braced, loose is Folding.
    public static AnimationAccessor<StaticAnimation> DIVERGENT_FIST_B_IDLE;
    public static AnimationAccessor<MovementAnimation> DIVERGENT_FIST_B_WALK;
    public static AnimationAccessor<MovementAnimation> DIVERGENT_FIST_B_RUN;
    public static AnimationAccessor<StaticAnimation> COMPACT_B_IDLE;
    public static AnimationAccessor<MovementAnimation> COMPACT_B_WALK;
    public static AnimationAccessor<MovementAnimation> COMPACT_B_RUN;
    public static AnimationAccessor<StaticAnimation> PLANTED_B_IDLE;
    public static AnimationAccessor<MovementAnimation> PLANTED_B_WALK;
    public static AnimationAccessor<MovementAnimation> PLANTED_B_RUN;
    public static AnimationAccessor<StaticAnimation> LOOSE_B_IDLE;
    public static AnimationAccessor<MovementAnimation> LOOSE_B_WALK;
    public static AnimationAccessor<MovementAnimation> LOOSE_B_RUN;

    /** Mod bus listener. Epic Fight fires this event once while mods are being constructed. */
    public static void registerAnimations(AnimationRegistryEvent event) {
        event.newBuilder(EpicFightSorcery.MOD_ID, (builder) -> {
            build(builder);
            // Crouch, crouched step, jump, fall and landing of the four styles. Last, so no other id moves.
            SorceryStandardMotions.build(builder);
            // The special moves of the styles, after them for the same reason.
            SorcerySpecials.build(builder);
            // Block, parry, answer, dash and dodges of the styles.
            SorceryDefense.build(builder);
            SorceryGestures.build(builder);
            SorceryStyleHits.buildEndings(builder);
            SorceryIdleScenes.build(builder);
            SorceryEntries.build(builder);
            // What the body does with a skill of cursed energy: the kip-up. Last again.
            SorceryBodyClips.build(builder);
            // The dash of each style once more, for the cursed dash.
            SorceryDefense.buildQuickDashes(builder);
            SorceryDefense.buildRicochets(builder);
            SorceryBodyClips.buildRubble(builder);
            // For the test menu: the stances as they began before.
            SorcerySpecials.buildShortEntries(builder);
            // For the test menu too: the Brawler's dodge aside as it was.
            SorceryDefense.buildAsideAndAhead(builder);
            SorceryDefense.buildQuickDodges(builder);
            SorceryBodyClips.buildJump(builder);
            // The series of the styles with a weapon.
            SorceryWeaponHits.build(builder);
        });
    }

    private static void build(AnimationBuilder builder) {
        // Stance, walk and run of the four fighting styles.
        // The walk and run clips are made for the speed Epic Fight plays them at: MovementAnimation
        // scales a clip by how fast the player moves, about 1.0 at a walk and 1.16 at a sprint, and at
        // those speeds the planted foot stays where it is on the ground. So they get no speed modifier.
        // The stances are slow by themselves and play at normal speed.
        // None of the twelve has a layer file under data/: they move the whole body.
        DIVERGENT_FIST_B_IDLE = builder.nextAccessor("biped/living/divergent_fist_b_idle", (accessor) ->
            new StaticAnimation(LIVING_BLEND, true, accessor, Armatures.BIPED));
        DIVERGENT_FIST_B_WALK = builder.nextAccessor("biped/living/divergent_fist_b_walk", (accessor) ->
            new MovementAnimation(LIVING_BLEND, true, accessor, Armatures.BIPED));
        DIVERGENT_FIST_B_RUN = builder.nextAccessor("biped/living/divergent_fist_b_run", (accessor) ->
            new MovementAnimation(LIVING_BLEND, true, accessor, Armatures.BIPED));
        COMPACT_B_IDLE = builder.nextAccessor("biped/living/compact_b_idle", (accessor) ->
            new StaticAnimation(LIVING_BLEND, true, accessor, Armatures.BIPED));
        COMPACT_B_WALK = builder.nextAccessor("biped/living/compact_b_walk", (accessor) ->
            new MovementAnimation(LIVING_BLEND, true, accessor, Armatures.BIPED));
        COMPACT_B_RUN = builder.nextAccessor("biped/living/compact_b_run", (accessor) ->
            new MovementAnimation(LIVING_BLEND, true, accessor, Armatures.BIPED));
        PLANTED_B_IDLE = builder.nextAccessor("biped/living/planted_b_idle", (accessor) ->
            new StaticAnimation(LIVING_BLEND, true, accessor, Armatures.BIPED));
        PLANTED_B_WALK = builder.nextAccessor("biped/living/planted_b_walk", (accessor) ->
            new MovementAnimation(LIVING_BLEND, true, accessor, Armatures.BIPED));
        PLANTED_B_RUN = builder.nextAccessor("biped/living/planted_b_run", (accessor) ->
            new MovementAnimation(LIVING_BLEND, true, accessor, Armatures.BIPED));
        LOOSE_B_IDLE = builder.nextAccessor("biped/living/loose_b_idle", (accessor) ->
            new StaticAnimation(LIVING_BLEND, true, accessor, Armatures.BIPED));
        LOOSE_B_WALK = builder.nextAccessor("biped/living/loose_b_walk", (accessor) ->
            new MovementAnimation(LIVING_BLEND, true, accessor, Armatures.BIPED));
        LOOSE_B_RUN = builder.nextAccessor("biped/living/loose_b_run", (accessor) ->
            new MovementAnimation(FOLDING_RUN_BLEND, true, accessor, Armatures.BIPED));

        // The 24 ordinary hits of the four styles, after those. (The crouch, jump, fall and landing clips
        // come after the hits: registerAnimations above.)
        SorceryStyleHits.build(builder);
    }
}
