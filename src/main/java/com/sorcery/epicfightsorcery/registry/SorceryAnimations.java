package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.cemoves.DashRules;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.AnimationManager.AnimationRegistryEvent;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.PlaybackSpeedModifier;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.DashAttackAnimation;
import yesman.epicfight.api.animation.types.GuardAnimation;
import yesman.epicfight.api.animation.types.MovementAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.api.collider.OBBCollider;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.gameasset.ColliderPreset;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.registry.entries.EpicFightSounds;
import yesman.epicfight.world.damagesource.StunType;

/**
 * Divergent Fist animations. The ordinary hits of the four fighting styles, the plain one
 * included, are in {@link SorceryStyleHits}.
 * <p>
 * The clips live in {@code assets/epicfight_sorcery/animmodels/animations/biped/...}. The id passed to
 * {@code nextAccessor} is the path of the clip below that folder, without ".json".
 * <p>
 * All phase times are seconds on the clip's own timeline. They were measured from the hand and foot
 * paths in each clip; docs/animations.md has the table and a preview of every clip.
 * <p>
 * Play any of them in game with:
 * {@code /epicfight animator play @s epicfight_sorcery:biped/combat/divergent_fist_auto_1}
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

    /** The idle clip is 0.67 s long. Slowed down it reads as breathing instead of bouncing. */
    private static final PlaybackSpeedModifier IDLE_SPEED = (self, entitypatch, speed, prevElapsedTime, elapsedTime) -> 0.35F;

    /** Seconds the body takes to blend into a stance, walk or run of a fighting style. Epic Fight's own default. */
    private static final float LIVING_BLEND = 0.15F;

    /** Big box around the fist for the dash, so a fast body does not pass through a target between ticks. */
    public static final Collider DIVERGENT_FIST_DASH_COLLIDER = new OBBCollider(1.0D, 1.0D, 1.0D, 0.0D, -1.0D, -0.1D);

    // The old combo chain and dash. Since Dec 23 every style has its own hits (SorceryStyleHits) and no
    // moveset uses these four; they still play by command, to compare.
    public static AnimationAccessor<ComboAttackAnimation> DIVERGENT_FIST_AUTO_1;
    public static AnimationAccessor<ComboAttackAnimation> DIVERGENT_FIST_AUTO_2;
    public static AnimationAccessor<ComboAttackAnimation> DIVERGENT_FIST_AUTO_3;
    public static AnimationAccessor<DashAttackAnimation> DIVERGENT_FIST_DASH;

    // Single moves for skills
    public static AnimationAccessor<AttackAnimation> DIVERGENT_FIST_STRONG_STRIKE;
    public static AnimationAccessor<AttackAnimation> DIVERGENT_FIST_HEAVY_PUNCH;
    public static AnimationAccessor<AttackAnimation> DIVERGENT_FIST_TRIPLE_KICK;
    /** Early 0.75 s sketch of the kick. Kept so it can be compared in game; not used by any moveset. */
    public static AnimationAccessor<AttackAnimation> DIVERGENT_FIST_TRIPLE_KICK_DRAFT;

    // Stance
    public static AnimationAccessor<StaticAnimation> DIVERGENT_FIST_IDLE;
    public static AnimationAccessor<MovementAnimation> DIVERGENT_FIST_RUN;

    // Lab clips: motion studies made by the presentation agent (Codex), checkpoint 01.
    // No moveset uses them. They exist so each one can be watched in game with /epicfight animator play
    // before anyone decides to keep it. docs/codex-intake.md has the table and the test steps.
    public static AnimationAccessor<AttackAnimation> LAB_FOLDING_REACH;
    public static AnimationAccessor<AttackAnimation> LAB_BRACED_SWEEP;
    public static AnimationAccessor<AttackAnimation> LAB_STEP_IN_CROSS;

    // TEMPORARY cross guard: both forearms crossed in an X. Made by a gameplay agent on the author's
    // request of 2026-12-20 so the guard reads as a guard until the animation owner delivers the real
    // clips; those replace these two (docs/agent-coordination.md, M6 row). Used by cemoves/BareHandGuard.
    public static AnimationAccessor<StaticAnimation> TEMP_CROSS_GUARD;
    public static AnimationAccessor<GuardAnimation> TEMP_CROSS_GUARD_HIT;

    // Stance, walk and run of the four fighting styles (Dec 23). The prefixes are the clip files' names:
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
        });
    }

    private static void build(AnimationBuilder builder) {
        // Left jab. The fist is out by 0.08 s and stays out until about 0.2 s.
        DIVERGENT_FIST_AUTO_1 = builder.nextAccessor("biped/combat/divergent_fist_auto_1", (accessor) ->
            new ComboAttackAnimation(0.08F, 0.0F, 0.03F, 0.13F, 0.25F, null, Armatures.BIPED.get().toolL, accessor, Armatures.BIPED)
                .addProperty(AttackPhaseProperty.IMPACT_MODIFIER, ValueModifier.multiplier(COMBO_IMPACT_MULTIPLIER))
                .addProperty(AttackPhaseProperty.STUN_TYPE, StunType.HOLD)
                .addProperty(AttackPhaseProperty.PARTICLE, EpicFightParticles.AIR_BURST)
                .addProperty(AttackPhaseProperty.HIT_SOUND, EpicFightSounds.BLUNT_HIT.get())
                .addProperty(AttackAnimationProperty.BASIS_ATTACK_SPEED, BARE_HAND_ATTACK_SPEED));

        // Right straight. Full reach between 0.17 and 0.2 s.
        DIVERGENT_FIST_AUTO_2 = builder.nextAccessor("biped/combat/divergent_fist_auto_2", (accessor) ->
            new ComboAttackAnimation(0.08F, 0.05F, 0.08F, 0.2F, 0.26F, null, Armatures.BIPED.get().toolR, accessor, Armatures.BIPED)
                .addProperty(AttackPhaseProperty.IMPACT_MODIFIER, ValueModifier.multiplier(COMBO_IMPACT_MULTIPLIER))
                .addProperty(AttackPhaseProperty.STUN_TYPE, StunType.HOLD)
                .addProperty(AttackPhaseProperty.PARTICLE, EpicFightParticles.AIR_BURST)
                .addProperty(AttackPhaseProperty.HIT_SOUND, EpicFightSounds.BLUNT_HIT.get())
                .addProperty(AttackAnimationProperty.BASIS_ATTACK_SPEED, BARE_HAND_ATTACK_SPEED));

        // Left finisher. Winds back until 0.17 s, then whips forward and is fully out at 0.25 s.
        DIVERGENT_FIST_AUTO_3 = builder.nextAccessor("biped/combat/divergent_fist_auto_3", (accessor) ->
            new ComboAttackAnimation(0.08F, 0.12F, 0.17F, 0.28F, 0.33F, null, Armatures.BIPED.get().toolL, accessor, Armatures.BIPED)
                .addProperty(AttackPhaseProperty.IMPACT_MODIFIER, ValueModifier.multiplier(COMBO_IMPACT_MULTIPLIER))
                .addProperty(AttackPhaseProperty.STUN_TYPE, StunType.HOLD)
                .addProperty(AttackPhaseProperty.PARTICLE, EpicFightParticles.AIR_BURST)
                .addProperty(AttackPhaseProperty.HIT_SOUND, EpicFightSounds.BLUNT_HIT.get())
                .addProperty(AttackAnimationProperty.BASIS_ATTACK_SPEED, BARE_HAND_ATTACK_SPEED));

        // Dash punch. The arm comes up until 0.17 s, then the clip carries the body about 6 blocks
        // forward until 0.33 s. The hit window is the travel. Plays at authored speed, like Epic Fight's own fist dash.
        DIVERGENT_FIST_DASH = builder.nextAccessor("biped/combat/divergent_fist_dash", (accessor) ->
            new DashAttackAnimation(0.06F, 0.1F, 0.17F, 0.34F, 0.4F, DIVERGENT_FIST_DASH_COLLIDER, Armatures.BIPED.get().toolR, accessor, Armatures.BIPED)
                .addProperty(AttackPhaseProperty.STUN_TYPE, StunType.KNOCKDOWN)
                .addProperty(AttackPhaseProperty.PARTICLE, EpicFightParticles.AIR_BURST)
                .addProperty(AttackPhaseProperty.SWING_SOUND, EpicFightSounds.ROCKET_JUMP.get())
                .addProperty(AttackPhaseProperty.HIT_SOUND, EpicFightSounds.BLUNT_HIT.get())
                .addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, Animations.ReusableSources.CONSTANT_ONE));

        // Crouched right punch. Winds back until 0.08 s, lands by 0.17 s, then holds the pose.
        DIVERGENT_FIST_STRONG_STRIKE = builder.nextAccessor("biped/combat/divergent_fist_strong_strike", (accessor) ->
            new AttackAnimation(0.1F, 0.05F, 0.09F, 0.2F, 0.33F, null, Armatures.BIPED.get().toolR, accessor, Armatures.BIPED)
                .addProperty(AttackPhaseProperty.PARTICLE, EpicFightParticles.AIR_BURST)
                .addProperty(AttackPhaseProperty.HIT_SOUND, EpicFightSounds.BLUNT_HIT.get())
                .addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, Animations.ReusableSources.CONSTANT_ONE));

        // Step in, pull back, then a right haymaker that lands at 1.25 s. The clip holds the last pose until 1.45 s.
        DIVERGENT_FIST_HEAVY_PUNCH = builder.nextAccessor("biped/skill/divergent_fist_heavy_punch_skill", (accessor) ->
            new AttackAnimation(0.1F, 0.95F, 1.08F, 1.3F, 1.4F, null, Armatures.BIPED.get().toolR, accessor, Armatures.BIPED)
                .addProperty(AttackPhaseProperty.PARTICLE, EpicFightParticles.AIR_BURST)
                .addProperty(AttackPhaseProperty.HIT_SOUND, EpicFightSounds.BLUNT_HIT.get())
                .addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, Animations.ReusableSources.CONSTANT_ONE));

        // Jumping triple kick with the left leg: kicks land at about 0.8, 1.0 and 1.33 s, landing at about 1.7 s.
        // The clip runs to 4.0 s; recovery at 1.8 s lets the player act instead of watching the long stand-up.
        DIVERGENT_FIST_TRIPLE_KICK = builder.nextAccessor("biped/skill/divergent_fist_triple_kick_skill", (accessor) ->
            new AttackAnimation(0.1F, accessor, Armatures.BIPED,
                new Phase(0.0F, 0.65F, 0.73F, 0.85F, 0.9F, 0.9F, Armatures.BIPED.get().legL, ColliderPreset.FIST)
                    .addProperty(AttackPhaseProperty.PARTICLE, EpicFightParticles.AIR_BURST)
                    .addProperty(AttackPhaseProperty.HIT_SOUND, EpicFightSounds.BLUNT_HIT.get()),
                new Phase(0.9F, 0.9F, 0.93F, 1.05F, 1.2F, 1.2F, Armatures.BIPED.get().legL, ColliderPreset.FIST)
                    .addProperty(AttackPhaseProperty.PARTICLE, EpicFightParticles.AIR_BURST)
                    .addProperty(AttackPhaseProperty.HIT_SOUND, EpicFightSounds.BLUNT_HIT.get()),
                new Phase(1.2F, 1.2F, 1.23F, 1.38F, 1.8F, Float.MAX_VALUE, Armatures.BIPED.get().legL, ColliderPreset.FIST)
                    .addProperty(AttackPhaseProperty.STUN_TYPE, StunType.LONG)
                    .addProperty(AttackPhaseProperty.PARTICLE, EpicFightParticles.AIR_BURST)
                    .addProperty(AttackPhaseProperty.HIT_SOUND, EpicFightSounds.BLUNT_HIT.get()))
                .addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, Animations.ReusableSources.CONSTANT_ONE));

        // The left foot is highest and furthest forward at about 0.63 s.
        DIVERGENT_FIST_TRIPLE_KICK_DRAFT = builder.nextAccessor("biped/combat/divergent_fist_triple_kick", (accessor) ->
            new AttackAnimation(0.1F, 0.45F, 0.55F, 0.7F, 0.75F, ColliderPreset.FIST, Armatures.BIPED.get().legL, accessor, Armatures.BIPED)
                .addProperty(AttackPhaseProperty.PARTICLE, EpicFightParticles.AIR_BURST)
                .addProperty(AttackPhaseProperty.HIT_SOUND, EpicFightSounds.BLUNT_HIT.get())
                .addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, Animations.ReusableSources.CONSTANT_ONE));

        DIVERGENT_FIST_IDLE = builder.nextAccessor("biped/living/divergent_fist_idle", (accessor) ->
            new StaticAnimation(0.1F, true, accessor, Armatures.BIPED)
                .addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, IDLE_SPEED));

        // Layers and joint masks for this clip are in biped/living/data/divergent_fist_run.json.
        DIVERGENT_FIST_RUN = builder.nextAccessor("biped/living/divergent_fist_run", (accessor) ->
            new MovementAnimation(0.1F, true, accessor, Armatures.BIPED));

        // The three lab clips are registered last, so the ids Epic Fight gives the clips above do not move.
        // Their hit windows were measured from the fist path of each clip (docs/codex-intake.md, section 6)
        // and are a first guess for the in-game check, not tuned values.

        // Long left reach out of a coil. The left fist is within 15% of its full reach from 0.42 to 0.60 s;
        // the hit window opens a little earlier, at 0.40 s.
        LAB_FOLDING_REACH = builder.nextAccessor("biped/lab/folding_reach", (accessor) ->
            new AttackAnimation(0.1F, 0.3F, 0.4F, 0.6F, 0.8F, null, Armatures.BIPED.get().toolL, accessor, Armatures.BIPED)
                .addProperty(AttackPhaseProperty.PARTICLE, EpicFightParticles.AIR_BURST)
                .addProperty(AttackPhaseProperty.HIT_SOUND, EpicFightSounds.BLUNT_HIT.get())
                .addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, Animations.ReusableSources.CONSTANT_ONE));

        // Wide right swing over a planted left leg. The right fist crosses the body from 0.50 to 0.72 s;
        // the hit window is the middle of that, 0.52 to 0.70 s.
        LAB_BRACED_SWEEP = builder.nextAccessor("biped/lab/braced_sweep", (accessor) ->
            new AttackAnimation(0.1F, 0.37F, 0.52F, 0.7F, 1.05F, null, Armatures.BIPED.get().toolR, accessor, Armatures.BIPED)
                .addProperty(AttackPhaseProperty.PARTICLE, EpicFightParticles.AIR_BURST)
                .addProperty(AttackPhaseProperty.HIT_SOUND, EpicFightSounds.BLUNT_HIT.get())
                .addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, Animations.ReusableSources.CONSTANT_ONE));

        // Short right straight with a step. The clip moves the body 0.32 blocks forward; the fist is out from 0.2 to 0.28 s.
        LAB_STEP_IN_CROSS = builder.nextAccessor("biped/lab/step_in_cross", (accessor) ->
            new AttackAnimation(0.08F, 0.1F, 0.2F, 0.28F, 0.42F, null, Armatures.BIPED.get().toolR, accessor, Armatures.BIPED)
                .addProperty(AttackPhaseProperty.PARTICLE, EpicFightParticles.AIR_BURST)
                .addProperty(AttackPhaseProperty.HIT_SOUND, EpicFightSounds.BLUNT_HIT.get())
                .addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, Animations.ReusableSources.CONSTANT_ONE));

        // TEMPORARY cross guard, registered after everything else so no other id moves. Both clips are
        // written by tools/cross-guard/make_cross_guard.py from a pose table; they are not hand-animated.
        // The held pose loops. Its layer and joint mask are in biped/skill/data/cross_guard_temp.json:
        // the same mask Epic Fight's own guard poses use, "root_upper_joints". The clip decides where the
        // hips, torso, head and arms point; the height of the hips and the legs stay with whatever plays
        // below it. The hips have to be in the mask: Epic Fight's idle turns them 31 degrees to the right
        // and turns the head back, so a layer without the hips faced 31 degrees to the right (seen in the
        // author's test of Dec 20).
        TEMP_CROSS_GUARD = builder.nextAccessor("biped/skill/cross_guard_temp", (accessor) ->
            new StaticAnimation(0.15F, true, accessor, Armatures.BIPED));

        // The recoil of a blocked hit, 0.5 s. It is a whole-body clip, as Epic Fight's guard hits are.
        // The second number is how long the recoil locks walking and turning. Without it the whole clip
        // locks them, and the recoils of a mob in touch ran into each other (DashRules has the story).
        TEMP_CROSS_GUARD_HIT = builder.nextAccessor("biped/skill/cross_guard_temp_hit", (accessor) ->
            new GuardAnimation(0.05F, DashRules.GUARD_RECOIL_LOCK_SECONDS, accessor, Armatures.BIPED));

        // Stance, walk and run of the four fighting styles, registered after the older clips so none of their ids moves.
        // The walk and run clips are made for the speed Epic Fight plays them at: MovementAnimation
        // scales a clip by how fast the player moves, about 1.0 at a walk and 1.16 at a sprint, and at
        // those speeds the planted foot stays where it is on the ground. So they get no speed modifier.
        // The stances are slow by themselves and play at normal speed, unlike DIVERGENT_FIST_IDLE.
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
            new MovementAnimation(LIVING_BLEND, true, accessor, Armatures.BIPED));

        // The 24 ordinary hits of the four styles, after those. (The crouch, jump, fall and landing clips
        // come after the hits: registerAnimations above.)
        SorceryStyleHits.build(builder);
    }
}
