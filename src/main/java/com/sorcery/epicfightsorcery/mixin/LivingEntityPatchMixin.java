package com.sorcery.epicfightsorcery.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.fist.SorcererFist;
import com.sorcery.epicfightsorcery.energy.skills.ShockSlow;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

/**
 * Changes three answers of Epic Fight's {@code LivingEntityPatch}, the object Epic Fight keeps next
 * to every living entity it animates, on both sides. All mixins of the mod are listed in
 * {@code epicfight_sorcery.mixins.json}, and each says for itself what it changes.
 * <p>
 * A mixin is code that is woven into another mod's class when the game loads that class. It is
 * the last resort, used only where Epic Fight has no hook.
 * <p>
 * <b>1. A Sorcerer's empty main hand is a weapon with the Divergent Fist moveset</b> (roadmap
 * step 3.1). An empty hand has no item, so Epic Fight gives it the one shared "nothing"
 * capability, whose fist moves are fixed in code ({@code CapabilityItem.EMPTY};
 * {@code docs/research/bare-hand-divergent-fist.md} has the dead ends that were tried first).
 * Epic Fight asks "what does this entity hold in this hand?" in exactly one method,
 * {@code LivingEntityPatch.getHoldingItemCapability}. Combos, the standing and running clips and
 * the guard all go through it. The mixin runs at the end of that method and swaps the answer in
 * one case only: the main hand, the answer was "nothing", and the entity is a player whose bare
 * hands use Divergent Fist. Everything else passes through untouched, so a Human, a mob and a
 * Sorcerer with a sword are exactly as before. The method runs every tick and every frame for
 * every living entity, so the test is ordered from cheap to less cheap and the real work is in
 * {@link SorcererFist}, which keeps the built weapon data ready.
 * <p>
 * <b>2. The second impact of Divergent Fist reaches a target that lies knocked down</b> (roadmap
 * question 84). {@code LivingEntityPatch.tryHurt} is where Epic Fight decides whether a hit
 * deals damage at all. While a target plays the knockdown clip, the clip answers "blocked" to
 * every hit a fighter causes ({@code KnockdownAnimation}), and the mod's charged dash punch
 * knocks its target down for longer than the second impact waits. Epic Fight's event before
 * that decision can only cancel a hit, never let one through, so there is no hook. The mixin
 * runs at the end of the method and turns "blocked" into "success" in one case only: the
 * damage is of the second impact's own type and the target is knocked down.
 * <p>
 * <b>3. A mob with the Shock slow on it strikes slower.</b> {@code LivingEntityPatch.getAttackSpeed} is the pace Epic Fight plays a blow at. For a body
 * without the {@code ATTACK_SPEED} value, which is every mob of the game, it answers 1 before its event for this is posted, so there is neither a
 * value nor a hook to change. The mixin takes the mark's share from that answer.
 * <p>
 * {@code remap = false}: the target is a class of Epic Fight, not of Minecraft, so its names are
 * never translated. The mixin is listed in {@code epicfight_sorcery.mixins.json}, which
 * {@code neoforge.mods.toml} names.
 */
@Mixin(value = LivingEntityPatch.class, remap = false)
public abstract class LivingEntityPatchMixin {

    @Inject(method = "getHoldingItemCapability", at = @At("RETURN"), cancellable = true)
    private void sorcery$bareHandMoveset(InteractionHand hand, CallbackInfoReturnable<CapabilityItem> callback) {
        if (hand != InteractionHand.MAIN_HAND || !callback.getReturnValue().isEmpty()) {
            return;
        }
        // "this" is the Epic Fight patch the method was called on. The double cast is how a mixin
        // refers to the object it is woven into.
        LivingEntityPatch<?> patch = (LivingEntityPatch<?>) (Object) this;
        if (patch.getOriginal() instanceof Player player) {
            CapabilityItem fist = SorcererFist.capabilityFor(player);
            if (fist != null) {
                callback.setReturnValue(fist);
            }
        }
    }

    @ModifyReturnValue(method = "getAttackSpeed(Lnet/minecraft/world/InteractionHand;)F", at = @At("RETURN"))
    private float sorcery$strikesSlowerInAShock(float pace) {
        return pace * ShockSlow.paceOfAMob(((LivingEntityPatch<?>) (Object) this).getOriginal());
    }

    /**
     * Only "blocked" is changed. A hit that an Epic Fight event cancelled stays "missed", and
     * the mobs with a rule of their own (a wither that deflects arrows, a zombified piglin hit
     * by its own kind) answer before Epic Fight's general method runs and are not touched.
     */
    @Inject(method = "tryHurt", at = @At("RETURN"), cancellable = true)
    private void sorcery$secondImpactReachesAKnockedDownTarget(DamageSource damageSource, float amount,
                                                               CallbackInfoReturnable<AttackResult> callback) {
        AttackResult result = callback.getReturnValue();
        if (result == null || result.resultType != AttackResult.ResultType.BLOCKED
            || !damageSource.is(DivergentFist.DAMAGE_TYPE)) {
            return;
        }
        LivingEntityPatch<?> patch = (LivingEntityPatch<?>) (Object) this;
        if (patch.getEntityState() != null && patch.getEntityState().knockDown()) {
            callback.setReturnValue(AttackResult.success(result.damage));
        }
    }
}
