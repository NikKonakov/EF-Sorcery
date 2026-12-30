package com.sorcery.epicfightsorcery.combat.guard;

import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.combat.rules.ForearmBlock;
import com.sorcery.epicfightsorcery.core.config.ProfileNumber;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLogText;
import com.sorcery.epicfightsorcery.dev.testui.Testers;
import com.sorcery.epicfightsorcery.energy.focus.CeCost;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.ChargeEffects;
import com.sorcery.epicfightsorcery.energy.focus.CursedEnergy;
import com.sorcery.epicfightsorcery.energy.skills.BorrowedTime;
import com.sorcery.epicfightsorcery.energy.skills.StartedSkills;
import com.sorcery.epicfightsorcery.progress.feat.FeatGrants;
import com.sorcery.epicfightsorcery.progress.feat.Feats;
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
 * CE Guard, the second step of the cursed energy track (roadmap step 6.1). Once the skill key was
 * on, cursed energy pays the stamina a block costs, and stamina only what the energy does not cover.
 * Every Sorcerer can do it from the start. The feat of the step is blocking a hit worth more than
 * half of your health.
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

    /** Testers whose blocks stamina pays, skill key or not. */
    private static final Testers OFF_FOR_TEST = new Testers();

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
     * right now. Raising the guard costs 0 stamina, so only a blocked hit is paid for.
     */
    private static void onConsumeSkill(SkillConsumeEvent event) {
        if (!(event.getEntityPatch() instanceof ServerPlayerPatch playerPatch)
                || !(event.getSkill() instanceof GuardSkill guard)
                || event.getResourceType() != Skill.Resource.STAMINA
                || !playerPatch.isHoldingSkill(guard)) {
            return;
        }
        ServerPlayer player = playerPatch.getOriginal();
        // The price of his style is in it already (StyleDefense listens before this).
        float cost = event.getAmount() * (SorceryPlayers.get(player).isSorcerer() ? SorceryConfig.BALANCE.number(ProfileNumber.BLOCK_COST) : 1.0F);
        event.setAmount(cost);
        if (!(cost > 0.0F)) {
            return;
        }
        float before = CursedEnergy.shareLeft(player);
        CeGuardRules.Payment payment = energyPays(player)
            ? CeGuardRules.pay(cost, SorceryPlayers.get(player).getCursedEnergy(), CeModel.priceOf(CeCost.flat(SorceryConfig.GUARD.energyPerStamina.get().floatValue()), SorceryConfig.ceTuning()))
            : new CeGuardRules.Payment(0.0F, cost);
        if (payment.energyPaid() > 0.0F) {
            // The one moment in which cursed energy stops a blow: what is to be seen of it begins here.
            CursedEnergy.take(player, payment.energyPaid());
            event.setAmount(payment.staminaCost());
        }
        float after = CursedEnergy.shareLeft(player);
        // Remembered for the test panel.
        GuardDebug.blockPaid(player, cost, before, after, payment.staminaCost());
        // Only for a player with debug mode on.
        if (FightLog.reaches(player)) {
            FightLog.add(player, FightLogText.blockPaid(cost, before, after),
                GuardDebugText.payment(StartedSkills.feedsHisGuard(player), cost, before, after, payment.staminaCost()));
        }
    }

    /**
     * Server. Does cursed energy pay for the next blow he blocks? It pays from the first moment with the skill key on until the guard comes down
     * ({@link StartedSkills}), as long as there is some left. Not on borrowed time:
     * the bar is his clock then, and a block that emptied it would kill him.
     */
    static boolean energyPays(ServerPlayer player) {
        return !BorrowedTime.debtOf(player).runs() && SorceryConfig.GUARD.energyPays.get() && !isOffForTest(player) && StartedSkills.feedsHisGuard(player) && CursedEnergy.shareLeft(player) > 0.0F;
    }

    /** Server. May everybody see that cursed energy pays for the next blow he blocks? It is told to every client, so that none has to work it out ({@code client/fx/EnergyWall}). */
    public static boolean showsThatEnergyPays(ServerPlayer player) {
        return energyPays(player) && !ChargeEffects.hidden(player);
    }

    /** For {@code dev/testui/TestSwitch}. */
    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.has(player);
    }

    public static void toggleForTest(ServerPlayer player) {
        OFF_FOR_TEST.toggle(player);
    }

    /**
     * Epic Fight fires this for every hit that is about to reach a living entity. A guard that
     * blocks the hit cancels the event and sets its result to BLOCKED; by then the block
     * is paid for.
     * A parry comes here too, with nothing paid: it is a block of its first moment, so a parried
     * hit that is big enough earns the feat as well.
     * <p>
     * The raised forearms of two special moves and of the plain style's dash stop a blow as well and
     * set the same result ({@link ForearmBlock}, roadmap question 120). That is no block of a guard: it
     * earns nothing here, and the move writes its own line into the fight log.
     */
    private static void onDamageIncome(TakeDamageEvent.Income event, EventContext context) {
        if (event.getResult() != AttackResult.ResultType.BLOCKED
                || !(event.getEntityPatch().getOriginal() instanceof ServerPlayer player)) {
            return;
        }
        if (ForearmBlock.stopped(event)) {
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
            float featThreshold = player.getMaxHealth() * SorceryConfig.GUARD.featHpFraction.get().floatValue();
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
        float hpFraction = SorceryConfig.GUARD.featHpFraction.get().floatValue();
        return CeGuardRules.isFeatHit(event.getDamage(), player.getMaxHealth(), hpFraction);
    }
}
