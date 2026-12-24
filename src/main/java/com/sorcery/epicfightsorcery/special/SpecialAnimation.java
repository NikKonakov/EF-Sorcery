package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.hitstop.HitKind;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.registry.entries.EpicFightSounds;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;
import yesman.epicfight.world.damagesource.EpicFightDamageTypeTags;
import yesman.epicfight.world.damagesource.StunType;

/**
 * The clip of a special move. Epic Fight's own attack clip, with these differences:
 * <ul>
 *   <li>Each strike of the clip (Epic Fight calls it a "phase") is a {@link SpecialHit}: its damage
 *       comes from the config at the moment of the hit, and what it does to the enemy is done by
 *       {@link SpecialMoves}, not by Epic Fight's stun.</li>
 *   <li>Its {@link Aim} says who is hit: whoever the limb touches, as in every attack, or for a
 *       slam whoever stands near the spot.</li>
 *   <li>It plays at one speed whatever the attack speed is, because the enemy's clip and the
 *       moments of the drawing belong together.</li>
 *   <li>No other skill starts before the next punch may: a dodge out of the middle of a dropkick
 *       would leave the player in the air. The exception is a leap of Mahito's chase that has landed:
 *       from its own moment on the next leap, or any other skill, may follow.</li>
 *   <li>It also hurts an enemy who lies on the ground. Epic Fight's tag for that is "finisher".</li>
 * </ul>
 */
public class SpecialAnimation extends AttackAnimation {

    /** Finds and hits the targets in place of the clip's limbs. Runs on the server in every tick of the hit window. */
    @FunctionalInterface
    public interface Aim {
        void strike(ServerPlayerPatch player, SpecialAnimation clip, Phase phase);
    }

    private final List<SpecialHit> hits;
    @Nullable
    private final Aim aim;

    /**
     * @param hits   what each phase is, in order
     * @param aim    null = whoever the limb touches
     */
    public SpecialAnimation(float blend, AnimationAccessor<? extends SpecialAnimation> accessor, List<SpecialHit> hits,
                            @Nullable Aim aim, Phase... phases) {
        this(blend, accessor, hits, aim, Float.MAX_VALUE, phases);
    }

    /**
     * @param landedFrom seconds in the clip from which skills are open again when the blow has landed,
     *                   before the next punch may come: a leap of Mahito's chase leads into the next
     *                   one. {@code Float.MAX_VALUE} = never earlier than the next punch
     */
    public SpecialAnimation(float blend, AnimationAccessor<? extends SpecialAnimation> accessor, List<SpecialHit> hits,
                            @Nullable Aim aim, float landedFrom, Phase... phases) {
        super(blend, accessor, Armatures.BIPED, phases);
        this.hits = hits;
        this.aim = aim;
        for (Phase phase : phases) {
            phase.addProperty(AttackPhaseProperty.STUN_TYPE, StunType.NONE)
                .addProperty(AttackPhaseProperty.SOURCE_TAG, Set.of(EpicFightDamageTypeTags.FINISHER))
                .addProperty(AttackPhaseProperty.PARTICLE, EpicFightParticles.AIR_BURST)
                .addProperty(AttackPhaseProperty.HIT_SOUND, EpicFightSounds.BLUNT_HIT_HARD.get());
            // Epic Fight allows skills again as soon as the hit window closes.
            float closedUntil = Math.min(landedFrom, phase.recovery);
            this.stateSpectrumBlueprint.newTimePair(phase.contact, closedUntil).addState(EntityState.SKILL_EXECUTABLE, false);
            if (closedUntil < phase.recovery) {
                // Two spans must not overlap with different answers: Epic Fight takes them in no fixed order.
                this.stateSpectrumBlueprint.newConditionalTimePair(patch -> patch.isLastAttackSuccess() ? 1 : 0, closedUntil, phase.recovery)
                    .addConditionalState(0, EntityState.SKILL_EXECUTABLE, false)
                    .addConditionalState(1, EntityState.SKILL_EXECUTABLE, true);
            }
        }
        this.addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, Animations.ReusableSources.CONSTANT_ONE);
        // Jump and fall are the game's, not the clip's: nobody is lifted by a drawing.
        this.addProperty(ActionAnimationProperty.MOVE_VERTICAL, false);
    }

    /** Which blow this phase is. */
    public SpecialHit hitOf(Phase phase) {
        for (int index = 0; index < phases.length; index++) {
            if (phases[index] == phase) {
                return hits.get(index);
            }
        }
        return hits.get(hits.size() - 1);
    }

    /** Seconds from this time in the clip until its next blow has landed at the latest; 0 when no other one comes. */
    float untilNextBlow(float time) {
        int next = getPhaseOrderByTime(time) + 1;
        return next < phases.length ? phases[next].contact - time : 0.0F;
    }

    /** How long the picture is held when it hits: which kind of the hit-stop's list it is. */
    public HitKind hitStopKind() {
        return switch (hits.get(0)) {
            // Only leads into the kick.
            case SLIDE_TOUCH -> HitKind.COMBO;
            // The enemy rides on the forearms right after the hit; a long hold would hide that.
            case CRASH_RAM -> HitKind.SPRINT;
            // The next leap follows at once. The last one of a chase counts as a full special (HitStop asks).
            case CHASE_FORWARD, CHASE_UP, CHASE_DOWN, CHASE_ROUND, CHASE_OFF, CHASE_LOW -> HitKind.SPRINT;
            default -> HitKind.SPECIAL;
        };
    }

    @Override
    protected void hurtCollidingEntities(LivingEntityPatch<?> patch, float prevElapsedTime, float elapsedTime,
                                         EntityState prevState, EntityState state, Phase phase) {
        if (!(patch instanceof ServerPlayerPatch player)) {
            return;
        }
        if (aim != null) {
            aim.strike(player, this, phase);
            return;
        }
        SpecialMoves.during(player, hitOf(phase), () ->
            super.hurtCollidingEntities(patch, prevElapsedTime, elapsedTime, prevState, state, phase));
    }

    /** The damage of the blow, asked for each target. */
    @Override
    public EpicFightDamageSource getEpicFightDamageSource(LivingEntityPatch<?> patch, Entity target, Phase phase) {
        return super.getEpicFightDamageSource(patch, target, phase)
            .attachDamageModifier(ValueModifier.multiplier(SpecialMoves.damageOfBlow()));
    }
}
