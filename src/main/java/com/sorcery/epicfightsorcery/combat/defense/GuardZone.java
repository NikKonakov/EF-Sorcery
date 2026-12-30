package com.sorcery.epicfightsorcery.combat.defense;

import com.sorcery.epicfightsorcery.combat.fist.BlowPauseRules;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.special.SpecialProtection;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.energy.skills.Implosion;
import com.sorcery.epicfightsorcery.energy.skills.Outburst;
import com.sorcery.epicfightsorcery.energy.skills.OutburstForm;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Zone: the small sweep out of the raised guard with which he makes room in a crowd. It meets everybody close
 * around him, the same area for every style, however long the limb is that is drawn: so it asks who stands there, not what the limb touches.
 * Until it has landed a blow only hurts him and breaks nothing off ({@code combat/special/SpecialProtection.cannotBeBrokenOff}).
 * When it comes is decided in {@link StyleDefense}, how long it stuns in {@code combat/rules/HoldStun}, how far it pushes in
 * {@code combat/fist/FightingStyleEffects}. With cursed energy in it, it is an Outburst ({@code energy/skills/Outburst}): the same clip, a bigger area.
 */
public final class GuardZone extends ComboAttackAnimation {
    /** Shorter than that of a punch: he has to get out of the block. */
    private static final float BLEND = 0.05F;
    /** Epic Fight lets a bare hand hurt one enemy with a swing. */
    private static final float EVERYBODY = 100.0F;
    /** Whoever stands exactly at the edge, or in him, is in the area too. */
    private static final double ON_THE_EDGE = 1.0E-6;

    /**
     * @param opens  seconds in the clip at which it lands
     * @param closes whoever comes near until then is met too; from here on the next hit may begin
     * @param stands seconds in the clip at which he stops for the pause after a blow
     * @param limb   what is drawn to hit, for the moment in which the picture is held
     */
    public GuardZone(AnimationAccessor<GuardZone> clip, float opens, float closes, float stands, AttackAnimation.JointColliderPair... limb) {
        super(BLEND, clip, Armatures.BIPED, new Around(opens, closes, BlowPauseRules.freeAt(stands, closes), limb));
        this.addProperty(ActionAnimationProperty.RESET_PLAYER_COMBO_COUNTER, false);
        this.addProperty(AttackPhaseProperty.MAX_STRIKES_MODIFIER, ValueModifier.adder(EVERYBODY));
        // An escape comes as fast as it is drawn, with every attack speed.
        this.addProperty(AttackAnimationProperty.ATTACK_SPEED_FACTOR, 0.0F);
    }

    /** Is this player in a Zone that has not landed yet? */
    public static boolean isOnItsWay(LivingEntityPatch<?> patch) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return !playing.isEnd() && playing.getRealAnimation().get() instanceof GuardZone zone
            && (playing.getAnimation().get().isLinkAnimation() || playing.getElapsedTime() < zone.phases[0].contact);
    }

    /**
     * Everybody the Zone of this player meets now: enemies, or the nearest other one when there is none. Public for the GameTests.
     *
     * @param form with cursed energy in it the same sweep is an Outburst: further, all round, and it meets other players he may fight too, because it never does less than the Zone it replaces
     */
    public static List<LivingEntity> met(ServerPlayer player, float yaw, Optional<OutburstForm> form) {
        boolean outburst = form.isPresent();
        double toEachSide = Math.toRadians((outburst ? Outburst.degrees() : SorceryConfig.STYLE.zoneDegrees.get()) / 2.0);
        List<LivingEntity> there = FloorWave.inFrontOf(player, player.position(), yaw,
            form.map(OutburstForm::reach).orElseGet(SorceryConfig.STYLE.zoneReach::get), Math.cos(toEachSide) - ON_THE_EDGE);
        List<LivingEntity> enemies = there.stream().filter(other -> outburst ? BlowTargets.isMeant(player, other) : BlowTargets.isEnemy(player, other)).toList();
        // The plain Zone takes the nearest other one when no enemy is there. An Outburst reaches all round and far: it leaves a villager or a cow alone.
        return enemies.isEmpty() && !outburst ? there.stream().limit(1).toList() : enemies;
    }

    private static void isShown(ServerPlayer player, OutburstForm form, List<Entity> met) {
        if (form == OutburstForm.IMPLOSION) {
            SpecialFx.pullsTogether(player, met, Implosion.heap(player), form.reach());
        } else {
            SpecialFx.outburst(player, met, form.reach());
        }
    }

    /** The hit window: who stands in the area, in place of what the limb touches. */
    private static final class Around extends Phase {
        private Around(float opens, float closes, float next, AttackAnimation.JointColliderPair... limb) {
            super(0.0F, opens, opens, closes, next, Float.MAX_VALUE, InteractionHand.MAIN_HAND, limb);
        }

        @Override
        public List<Entity> getCollidingEntities(LivingEntityPatch<?> patch, AttackAnimation clip, float from, float to, float speed) {
            if (!(patch instanceof ServerPlayerPatch player)) {
                return List.of();
            }
            Optional<OutburstForm> form = StyleDefense.outburst(player.getOriginal());
            List<Entity> met = List.copyOf(met(player.getOriginal(), player.getYRot(), form));
            if (StyleDefense.outburstLands(player.getOriginal())) {
                form.ifPresent(which -> isShown(player.getOriginal(), which, met));
                EnergyVoice.burstsOut(player.getOriginal());
            }
            return met;
        }
    }
}
