package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.energy.skills.AirPushes;
import com.sorcery.epicfightsorcery.energy.skills.CursedJump;
import com.sorcery.epicfightsorcery.energy.skills.CursedJumpAnimation;
import com.sorcery.epicfightsorcery.energy.skills.JumpAtEnemy;
import com.sorcery.epicfightsorcery.energy.skills.RubbleAnimation;
import com.sorcery.epicfightsorcery.energy.skills.RubbleForm;
import java.util.EnumMap;
import java.util.Map;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationManager.AnimationBuilder;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.types.DodgeAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.gameasset.Armatures;

/**
 * What the body does with a skill of cursed energy ({@code energy/skills/}). One drawing each for every style and every
 * weapon; the stance of the style takes over at its end.
 */
public final class SorceryBodyClips {
    private SorceryBodyClips() {}

    /** Off the back and onto the feet in one movement ({@code energy/skills/BreakFree}). */
    public static AnimationAccessor<DodgeAnimation> KIP_UP;

    /** He tears a stone out of the ground, heaves it over his head and throws it ({@code energy/skills/Rubble}): a drawing for each form. */
    private static final Map<RubbleForm, AnimationAccessor<RubbleAnimation>> RUBBLE = new EnumMap<>(RubbleForm.class);

    public static AnimationAccessor<RubbleAnimation> rubble(RubbleForm form) {
        return RUBBLE.get(form);
    }

    /** The cursed jump ({@code energy/skills/CursedJump}): he sinks and waits, he jumps, he lands. */
    public static AnimationAccessor<CursedJumpAnimation> JUMP_CHARGE;
    public static AnimationAccessor<CursedJumpAnimation> JUMP;
    public static AnimationAccessor<CursedJumpAnimation> JUMP_LAND;
    /** The crouch with the hand at an enemy above him, and the one he goes back into when there is none any more. */
    public static AnimationAccessor<CursedJumpAnimation> JUMP_CHARGE_AIMED;
    public static AnimationAccessor<CursedJumpAnimation> JUMP_CHARGE_ON;
    /** The jump at that enemy ({@code energy/skills/JumpAtEnemy}), and the blow at its end. */
    public static AnimationAccessor<CursedJumpAnimation> JUMP_AT_ENEMY;
    public static AnimationAccessor<CursedJumpAnimation> JUMP_AT_ENEMY_BLOW;
    /** One push off the air with each leg ({@code energy/skills/AirPushes}). */
    public static AnimationAccessor<CursedJumpAnimation> AIR_PUSH_RIGHT;
    public static AnimationAccessor<CursedJumpAnimation> AIR_PUSH_LEFT;

    /** So long the clip of the charge is; after that he stands up and has paid nothing. */
    private static final float JUMP_WAITS = 5.0F;
    /** Longer than any flight at an enemy. */
    private static final float FLIES_AT_HIM = 2.6F;
    /** So long he stands bound after the start of the blow, hit or not: about a third of a second behind the fist. */
    private static final float BLOW_BINDS = 0.50F;

    /** Seconds the body takes from however he lies into the first picture, which lies flat. */
    private static final float KIP_UP_BLEND = 0.05F;
    /** Both feet are on the floor again: from here on he is free, and blows find him. */
    private static final float KIP_UP_LANDS = 0.63F;
    /** The room he takes up meanwhile: Epic Fight's own numbers for its Step. */
    private static final float WIDTH = 0.6F;
    private static final float HEIGHT = 1.65F;

    /** Called once, from the mod's one animation builder, at the end, so that no other clip's id moves. */
    static void build(AnimationBuilder builder) {
        KIP_UP = builder.nextAccessor("biped/skill/energy_b_kip_up", clip -> {
            DodgeAnimation kipUp = new DodgeAnimation(KIP_UP_BLEND, KIP_UP_LANDS, clip, WIDTH, HEIGHT, Armatures.BIPED);
            // Epic Fight's dodge protects to its last picture.
            kipUp.removeState(EntityState.ATTACK_RESULT);
            kipUp.removeState(EntityState.PROJECTILE_IMPACT_RESULT);
            kipUp.newTimePair(0.0F, KIP_UP_LANDS);
            kipUp.addState(EntityState.ATTACK_RESULT, DodgeAnimation.DODGEABLE_SOURCE_VALIDATOR);
            kipUp.addState(EntityState.PROJECTILE_IMPACT_RESULT, DodgeAnimation.IGNORE_ALL_PROJECTILES);
            // It goes as far as drawn, whatever his speed, and not over an edge.
            kipUp.addProperty(ActionAnimationProperty.AFFECT_SPEED, false);
            kipUp.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
            return kipUp;
        });
    }

    /** Called once, after every other clip, for the same reason. */
    static void buildRubble(AnimationBuilder builder) {
        RUBBLE.put(RubbleForm.BLOCK, builder.nextAccessor("biped/skill/energy_b_rubble_block", clip -> new RubbleAnimation(clip, RubbleForm.BLOCK)));
        RUBBLE.put(RubbleForm.CHUNK, builder.nextAccessor("biped/skill/energy_b_rubble_chunk", clip -> new RubbleAnimation(clip, RubbleForm.CHUNK)));
    }

    /** Called once, after every other clip, for the same reason. */
    static void buildJump(AnimationBuilder builder) {
        JUMP_CHARGE = builder.nextAccessor("biped/skill/energy_b_jump_charge", clip -> new CursedJumpAnimation(clip, CursedJumpAnimation.BLENDS_IN, JUMP_WAITS, 0.0F, null));
        JUMP = builder.nextAccessor("biped/skill/energy_b_jump", clip -> new CursedJumpAnimation(clip, CursedJumpAnimation.GOES_OVER, CursedJumpAnimation.PUSHES, CursedJumpAnimation.PUSHES, CursedJump::leavesTheGround));
        JUMP_LAND = builder.nextAccessor("biped/skill/energy_b_jump_land", clip -> new CursedJumpAnimation(clip, CursedJumpAnimation.GOES_OVER, 0.0F, 0.0F, null));
        JUMP_CHARGE_AIMED = builder.nextAccessor("biped/skill/energy_b_jump_charge_aimed", clip -> new CursedJumpAnimation(clip, CursedJumpAnimation.TURNS_TO_HIM, JUMP_WAITS, 0.0F, null));
        JUMP_CHARGE_ON = builder.nextAccessor("biped/skill/energy_b_jump_charge_on", clip -> new CursedJumpAnimation(clip, CursedJumpAnimation.TURNS_TO_HIM, JUMP_WAITS, 0.0F, null));
        JUMP_AT_ENEMY = builder.nextAccessor("biped/skill/energy_b_jump_at_enemy",
            clip -> new CursedJumpAnimation(clip, CursedJumpAnimation.GOES_OVER, FLIES_AT_HIM, CursedJumpAnimation.PUSHES, CursedJump::leavesTheGround).staysTurned());
        JUMP_AT_ENEMY_BLOW = builder.nextAccessor("biped/skill/energy_b_jump_at_enemy_blow",
            clip -> new CursedJumpAnimation(clip, CursedJumpAnimation.GOES_OVER, BLOW_BINDS, CursedJumpAnimation.FIST_MEETS, JumpAtEnemy::strikes).staysTurned());
        AIR_PUSH_RIGHT = builder.nextAccessor("biped/skill/energy_b_air_push_right", clip -> new CursedJumpAnimation(clip, CursedJumpAnimation.GOES_OVER, 0.0F, CursedJumpAnimation.MEETS_THE_AIR, AirPushes::meetsTheAir));
        AIR_PUSH_LEFT = builder.nextAccessor("biped/skill/energy_b_air_push_left", clip -> new CursedJumpAnimation(clip, CursedJumpAnimation.GOES_OVER, 0.0F, CursedJumpAnimation.MEETS_THE_AIR, AirPushes::meetsTheAir));
    }
}
