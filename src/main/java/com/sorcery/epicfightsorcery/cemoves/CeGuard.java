package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.EventContext;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.api.event.types.player.SkillConsumeEvent;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * CE Guard, the second step of the cursed energy track (roadmap step 6.1): when a Sorcerer blocks
 * with Epic Fight's guard, the Buffer pays the stamina the block costs. The feat that opens it is
 * blocking a hit worth more than half of your health.
 * <p>
 * This class only listens to Epic Fight and checks who is asking; the numbers are in
 * {@link CeGuardRules}. Everything here runs on the server.
 * <p>
 * How an Epic Fight block works (read in {@code skill/guard/GuardSkill.java} of Epic Fight
 * 21.17.3): while the guard key is held, a blockable hit from the front is cancelled completely,
 * so the player takes no damage. The guard then charges stamina for the block. If the stamina is
 * not enough the hit is still stopped, but the guard breaks and the player is stunned.
 */
public final class CeGuard {
    private CeGuard() {}

    /**
     * Epic Fight runs listeners with a higher number first. Its guard listens at 1, so a negative
     * number puts the feat check after the guard has decided.
     */
    private static final int AFTER_THE_GUARD = -100;

    /**
     * The armor rule (design section 3) weakens cursed energy in heavy armor. Its curve is part of
     * the CE maths of step 2.1, which is not in main yet, so CE Guard runs at full strength until
     * that step can be called here.
     */
    private static final float FULL_CE_STRENGTH = 1.0F;

    /** Called once from the mod constructor. Both hooks belong to Epic Fight's own event system. */
    public static void init() {
        EpicFightEventHooks.Player.CONSUME_SKILL.registerEvent(CeGuard::onConsumeSkill);
        // A "context aware" listener also runs after another listener has cancelled the event.
        // The guard cancels the event to stop the damage, and that is the moment to look at.
        EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME.registerContextAwareEvent(
            CeGuard::onDamageIncome, "epicfight_sorcery:ce_guard_feat", AFTER_THE_GUARD);
    }

    /**
     * Epic Fight fires this whenever a skill is about to take stamina (or another resource) from
     * a player, and uses the amount the listeners leave in the event
     * ({@code PlayerPatch.consumeForSkill}). The hook also fires on clients, where the patch is
     * not a {@link ServerPlayerPatch}, so the first check keeps this on the server.
     * <p>
     * A block is recognised by three things together: the skill is a guard (parry and impact
     * guard extend {@link GuardSkill}), it asks for stamina, and the player is holding that guard
     * right now. Raising the guard costs 0 stamina, and a cost of 0 leaves the Buffer alone, so
     * only a blocked hit draws on it.
     */
    private static void onConsumeSkill(SkillConsumeEvent event) {
        if (!(event.getEntityPatch() instanceof ServerPlayerPatch playerPatch)
                || !(event.getSkill() instanceof GuardSkill guard)
                || event.getResourceType() != Skill.Resource.STAMINA
                || !playerPatch.isHoldingSkill(guard)) {
            return;
        }
        ServerPlayer player = playerPatch.getOriginal();
        SorceryData data = SorceryPlayers.get(player);
        float staminaPerFullBuffer = SorceryConfig.GUARD_STAMINA_PER_FULL_BUFFER.get().floatValue();
        float cost = event.getAmount();
        float bufferBefore = data.getBuffer();
        float staminaLeftToPay = CeGuardRules.payFromBuffer(data, cost, staminaPerFullBuffer, FULL_CE_STRENGTH);
        // setAmount is read back by Epic Fight right after the listeners ran.
        event.setAmount(staminaLeftToPay);

        // Only for a player who typed /sorcery debug guard.
        if (cost > 0.0F && GuardDebug.isWatching(player)) {
            GuardDebug.tell(player, GuardDebugText.payment(data.isSorcerer(), data.hasCeStep(CeStep.CE_GUARD),
                cost, bufferBefore, data.getBuffer(), staminaLeftToPay));
        }
    }

    /**
     * Epic Fight fires this for every hit that is about to reach a living entity. A guard that
     * blocks the hit cancels the event and sets its result to BLOCKED; by then the Buffer payment
     * above has already happened, so the block that earns the feat is never paid by the Buffer.
     */
    private static void onDamageIncome(TakeDamageEvent.Income event, EventContext context) {
        if (event.getResult() != AttackResult.ResultType.BLOCKED
                || !(event.getEntityPatch().getOriginal() instanceof ServerPlayer player)) {
            return;
        }
        SorceryData data = SorceryPlayers.get(player);
        boolean hadCeGuard = data.hasCeStep(CeStep.CE_GUARD);
        boolean featBlock = isFeatBlock(player, event);
        if (featBlock) {
            CeGuardRules.grantFeat(data);
        }

        // Only for a player who typed /sorcery debug guard.
        if (GuardDebug.isWatching(player)) {
            Entity attacker = event.getDamageSource().getEntity();
            String attackerName = attacker == null ? "something" : attacker.getName().getString();
            float featThreshold = player.getMaxHealth() * SorceryConfig.GUARD_FEAT_HP_FRACTION.get().floatValue();
            GuardDebug.tell(player, GuardDebugText.blocked(attackerName, event.getDamage(), data.isSorcerer(),
                hadCeGuard, featBlock && data.hasCeStep(CeStep.CE_GUARD), featThreshold));
        }
    }

    /**
     * The feat rules (design sections 5 and 9): the hit came from a hostile mob, in a real fight
     * (not creative, not peaceful), the player is alive after it, and the hit was worth more than
     * the configured share of the player's maximum health.
     */
    private static boolean isFeatBlock(ServerPlayer player, TakeDamageEvent.Income event) {
        // "Enemy" is the vanilla marker for hostile mobs. Players do not carry it, so another
        // player's hit never counts.
        if (!(event.getDamageSource().getEntity() instanceof Enemy)) {
            return false;
        }
        if (player.isCreative() || player.isSpectator() || !player.isAlive()
                || player.level().getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        float hpFraction = SorceryConfig.GUARD_FEAT_HP_FRACTION.get().floatValue();
        return CeGuardRules.isFeatHit(event.getDamage(), player.getMaxHealth(), hpFraction);
    }
}
