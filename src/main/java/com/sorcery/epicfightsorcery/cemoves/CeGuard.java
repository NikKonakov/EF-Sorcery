package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.ce.CeModel;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.feat.FeatGrants;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fightlog.FightLogText;
import com.sorcery.epicfightsorcery.feat.Feats;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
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
 * with Epic Fight's guard, the Focus pays the stamina the block costs. The feat that opens it is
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
     * right now. Raising the guard costs 0 stamina, and a cost of 0 leaves the Focus alone, so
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
        float staminaPerFullFocus = SorceryConfig.GUARD_STAMINA_PER_FULL_FOCUS.get().floatValue();
        float cost = event.getAmount();
        float focusBefore = data.getFocus();
        // The armor rule (design section 3): cursed energy is weaker in heavy armor, so the
        // same Focus pays for less stamina. The curve is the one every CE feature uses.
        float ceStrength = CeModel.armorStrength(player.getArmorValue(), SorceryConfig.ceTuning());
        float staminaLeftToPay = CeGuardRules.payFromFocus(data, cost, staminaPerFullFocus, ceStrength);
        // setAmount is read back by Epic Fight right after the listeners ran.
        event.setAmount(staminaLeftToPay);

        if (cost > 0.0F) {
            // Remembered for the test panel. The payment above is done by now.
            GuardDebug.blockPaid(player, cost, focusBefore, data.getFocus(), staminaLeftToPay);
        }
        // Only for a player with debug mode on.
        if (cost > 0.0F && FightLog.reaches(player)) {
            FightLog.add(player, FightLogText.blockPaid(cost, focusBefore, data.getFocus()),
                GuardDebugText.payment(data.isSorcerer(), data.hasCeStep(CeStep.CE_GUARD),
                    cost, focusBefore, data.getFocus(), staminaLeftToPay));
        }
    }

    /**
     * Epic Fight fires this for every hit that is about to reach a living entity. A guard that
     * blocks the hit cancels the event and sets its result to BLOCKED; by then the Focus payment
     * above has already happened, so the block that earns the feat is never paid by the Focus.
     * A parry comes here too, with nothing paid: it is a block of its first moment, so a parried
     * hit that is big enough earns the feat as well.
     * <p>
     * The raised forearms of two special moves stop a blow as well and set the same result
     * ({@code special/SpecialMoves}, roadmap question 120). That is no block of a guard: it earns
     * nothing here, and the special writes its own line into the fight log.
     */
    private static void onDamageIncome(TakeDamageEvent.Income event, EventContext context) {
        if (event.getResult() != AttackResult.ResultType.BLOCKED
                || !(event.getEntityPatch().getOriginal() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getEntityPatch() instanceof ServerPlayerPatch playerPatch && SpecialMoves.shortBlockUp(playerPatch)) {
            return;
        }
        SorceryData data = SorceryPlayers.get(player);
        boolean hadCeGuard = data.hasCeStep(CeStep.CE_GUARD);
        // "earn" adds the rules every feat shares (a Sorcerer, not creative, spectator or
        // peaceful), opens the CE Guard step and shows the toast. True only the first time.
        boolean earnedNow = isFeatBlock(player, event) && FeatGrants.earn(player, Feats.CE_GUARD);

        // Only for a player with debug mode on.
        if (FightLog.reaches(player)) {
            Entity attacker = event.getDamageSource().getEntity();
            String attackerName = attacker == null ? "something" : attacker.getName().getString();
            float featThreshold = player.getMaxHealth() * SorceryConfig.GUARD_FEAT_HP_FRACTION.get().floatValue();
            Optional<ParryTimer.Result> parryCheck = GuardDebug.parryCheckOfThisHit(player);
            String shown = event.isParried()
                ? FightLogText.parried(attackerName, event.getDamage(), parryCheck.map(ParryTimer.Result::ticksHeld).orElse(-1))
                : FightLogText.blocked(attackerName, event.getDamage(), parryCheck.map(GuardDebugText::noParry).orElse(""));
            FightLog.add(player, shown,
                GuardDebugText.blocked(attackerName, event.getDamage(), data.isSorcerer(), hadCeGuard, earnedNow, featThreshold)
                    + parryCheck.map(check -> " Parry: " + GuardDebugText.parryCheck(check) + ".").orElse(""));
        }
    }

    /**
     * What is special about this feat: the hit came from a mob that can be an opponent (a mob,
     * not a player, not on the exclusion tag, not from a spawner) and was worth more than the
     * configured share of the player's maximum health.
     * <p>
     * It asks {@code canBeOpponent} and not {@code FeatGrants.counts}, which also wants the fight
     * with this mob to be going on already. The combat tracker notes an attack a moment after
     * this listener runs, so the first blocked hit of a fight would never count.
     */
    private static boolean isFeatBlock(ServerPlayer player, TakeDamageEvent.Income event) {
        Entity attacker = event.getDamageSource().getEntity();
        if (attacker == null || !CombatTracker.canBeOpponent(player, attacker)) {
            return false;
        }
        float hpFraction = SorceryConfig.GUARD_FEAT_HP_FRACTION.get().floatValue();
        return CeGuardRules.isFeatHit(event.getDamage(), player.getMaxHealth(), hpFraction);
    }
}
