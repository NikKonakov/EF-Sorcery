package com.sorcery.epicfightsorcery.combat.weapon;

import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.combat.special.Vanishing;
import com.sorcery.epicfightsorcery.registry.SorceryWeaponHits;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.DodgeAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.player.ComboAttackEvent;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.skill.SkillDataManager;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The fourth hit of the Trickster's two daggers: out of the kick he rushes at the enemy, is gone for a moment, comes out behind him and
 * strikes with both. It comes only when that kick has landed; after a kick into the air the series begins anew.
 * <p>
 * Whom he kicked is Epic Fight's own list of the last strike. It is emptied when the next strike begins, and that is the one behind him.
 * It also holds whoever blocked the kick or was gone before it hurt him.
 * The place behind an enemy and what the player's view does are those of the Brawler ({@link Vanishing}).
 */
public final class RushBehind {
    private RushBehind() {}

    /** Seconds in the clip of the rush at which he is gone. The clip is a little longer, or nobody would ask any more. */
    private static final float GOES = 0.340F;
    /** Blocks from the middle of the enemy to where he comes out: from there the drawn step brings both blades to him. */
    private static final double COMES_OUT = 1.7;
    /** Seconds of the rush, the moment he is gone and the wind-up behind the enemy: an enemy held for the next hit is held until then. */
    private static final float UNTIL_HE_STRIKES = 0.76F;
    /** Blocks between the two at most. The kick throws him less far; an enderman or a player with a pearl may be anywhere. */
    private static final double REACHES = 6.0;
    private static final float ROUNDING = 0.001F;

    /** Called once from the mod constructor. */
    public static void register() {
        EpicFightEventHooks.Player.COMBO_ATTACK.registerEvent(RushBehind::beforeTheNextHit);
    }

    /** Epic Fight reads right after this event which hit of the series is next. */
    private static void beforeTheNextHit(ComboAttackEvent event) {
        ServerPlayerPatch patch = event.getPlayerPatch();
        // With the switch off nothing of Epic Fight's own counting is touched, for no weapon and no hand.
        if (!StyleWithWeapon.isOnForTest(patch.getOriginal())) {
            return;
        }
        SkillDataManager series = patch.getSkill(SkillSlots.COMBO_ATTACKS).getDataManager();
        int next = series.getDataValue(EpicFightSkillDataKeys.COMBO_COUNTER);
        List<AnimationAccessor<? extends AttackAnimation>> hits = patch.getPrimaryItemCapability().getAutoAttackMotion(patch);
        if (hits == null || next <= 0) {
            return;
        }
        // With another weapon in the hand, or in another style, the list is another one: past its series stand the hits out of a run and the air.
        boolean isOver = next >= hits.size() - 2;
        if (isOver || hits.get(next).registryName().equals(SorceryWeaponHits.DAGGERS_RUSH.registryName())
                && !(patch.isLastAttackSuccess() && whomHeKicked(patch).isPresent())) {
            series.setData(EpicFightSkillDataKeys.COMBO_COUNTER, 0);
        }
    }

    private static Optional<LivingEntity> whomHeKicked(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        return patch.getCurrentlyActuallyHitEntities().stream()
            .filter(enemy -> enemy.isAlive() && enemy.level() == player.level() && enemy.distanceToSqr(player) <= REACHES * REACHES).findFirst();
    }

    private static float secondsIn(LivingEntityPatch<?> patch, AnimationAccessor<? extends DynamicAnimation> clip) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(clip);
        return playing == null || playing.getAnimation().get().isLinkAnimation() ? 0.0F : playing.getElapsedTime();
    }

    /** The rush strikes nobody by itself. */
    public static final class Rush extends ComboAttackAnimation {

        public Rush(float blend, AnimationAccessor<ComboAttackAnimation> clip) {
            // The strike lies behind the end of the clip: Epic Fight wants one, and an enemy is held as long as it takes.
            super(blend, clip, Armatures.BIPED, new Phase(0.0F, UNTIL_HE_STRIKES, UNTIL_HE_STRIKES, UNTIL_HE_STRIKES, UNTIL_HE_STRIKES, Float.MAX_VALUE,
                InteractionHand.MAIN_HAND, Armatures.BIPED.get().toolR, null));
        }

        @Override
        public void begin(LivingEntityPatch<?> patch) {
            super.begin(patch);
            if (patch instanceof ServerPlayerPatch player) {
                // He must not walk away while the other comes at him.
                whomHeKicked(player).ifPresent(enemy -> {
                    HoldStun.halfABlow(player.getOriginal(), enemy, UNTIL_HE_STRIKES);
                    Stuns.prolong(enemy, UNTIL_HE_STRIKES);
                });
            }
        }

        @Override
        public void tick(LivingEntityPatch<?> patch) {
            super.tick(patch);
            if (patch instanceof ServerPlayerPatch player && secondsIn(player, getAccessor()) >= GOES - ROUNDING) {
                goes(player);
            }
        }

        /** With no room anywhere round the enemy he strikes from where he is. */
        private static void goes(ServerPlayerPatch patch) {
            ServerPlayer player = patch.getOriginal();
            LivingEntity enemy = whomHeKicked(patch).orElse(null);
            Vec3 place = enemy == null ? null : Vanishing.placeAt(player, enemy, SpecialPaths.yawTo(player, enemy), COMES_OUT).orElse(null);
            // First the clip: whoever sees him jump must know already that he is gone.
            patch.playAnimationInstantly(place != null ? SorceryWeaponHits.DAGGERS_GONE : SorceryWeaponHits.DAGGERS_BEHIND);
            if (place != null) {
                Vanishing.takesHimTo(player, enemy, place);
            }
        }
    }

    /** Nobody sees or hits him. */
    public static final class Gone extends ActionAnimation {

        public Gone(AnimationAccessor<Gone> clip) {
            super(0.0F, clip, Armatures.BIPED);
            this.newTimePair(0.0F, Float.MAX_VALUE);
            this.addState(EntityState.ATTACK_RESULT, source -> AttackResult.ResultType.MISSED);
            this.addState(EntityState.PROJECTILE_IMPACT_RESULT, DodgeAnimation.IGNORE_ALL_PROJECTILES);
        }

        @Override
        public void tick(LivingEntityPatch<?> patch) {
            super.tick(patch);
            if (patch instanceof ServerPlayerPatch player && secondsIn(player, getAccessor()) >= Vanishing.IS_GONE_FOR - ROUNDING) {
                // Before the clip: the player's view turns by as much as the body has when it begins.
                whomHeKicked(player).ifPresent(enemy -> player.setModelYRot(SpecialPaths.yawTo(player.getOriginal(), enemy), true));
                player.playAnimationInstantly(SorceryWeaponHits.DAGGERS_BEHIND);
            }
        }
    }
}
