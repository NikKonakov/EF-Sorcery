package com.sorcery.epicfightsorcery.energy.focus;

import static com.sorcery.epicfightsorcery.core.text.NumberText.twoDecimals;

import com.sorcery.epicfightsorcery.combat.fist.HitSplash;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.combat.rules.ForearmBlock;
import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import com.sorcery.epicfightsorcery.combat.rules.OncePerSwing;
import com.sorcery.epicfightsorcery.combat.special.SpecialBlows;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.energy.skills.RiskVow;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.EventContext;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Good fighting fills the Focus (the author's idea, the first step of the new rules of the
 * Focus): a blow that lands, a parry, a blow he slipped and a block each give a piece of the bar, more when he
 * attacks and defends in turn.
 * <p>
 * This class only connects, like {@link FocusCharge}: how big a piece is comes from {@link FocusGainRules}.
 * It decides who counts as an opponent and which blows are none: the second impact and every other late hit,
 * a splash, a blow that carried energy itself, a second enemy of the same swing.
 * <p>
 * A blow is heard here. The defences are reported by who knows them: a parry and the raised guard by
 * {@code combat/guard/CeGuardSkill}, a slipped blow and the beginning of a dodge by {@code combat/defense/StyleDefense}.
 * Everything runs on the server.
 */
public final class FocusGain {
    private FocusGain() {}

    /** Epic Fight's guard listens at 1 and has decided by then, as {@code combat/defense/StyleDefense} knows too. */
    private static final int AFTER_THE_GUARD = -100;

    /**
     * One entry per player, used from the server thread only. A WeakHashMap forgets a player who left. A
     * respawned player is handed the dead one's entry (the same id makes the two equal); it holds two moments
     * and two yes or no, so that does no harm.
     */
    private static final Map<ServerPlayer, FocusGainRules.Memory> MEMORIES = new WeakHashMap<>();

    /** A swing that meets several enemies fills once. */
    private static final OncePerSwing FILLED = new OncePerSwing();

    /** How much his last blow that filled has filled. Read within the same moments by the timed hit, which pays for the blow afterwards. */
    private static final Map<ServerPlayer, Float> FILLED_BY = new WeakHashMap<>();

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        // Epic Fight posts this on the server after an attack of its battle mode has dealt its damage.
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(FocusGain::afterHitDealt);
        // A plain vanilla punch, made outside battle mode, never reaches that hook.
        gameBus.addListener(FocusGain::afterVanillaHitDealt);
        EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME.registerContextAwareEvent(
            FocusGain::afterTheGuard, "epicfight_sorcery:focus_gain", AFTER_THE_GUARD);
    }

    private static FocusGainRules.Memory memoryOf(ServerPlayer player) {
        return MEMORIES.computeIfAbsent(player, key -> new FocusGainRules.Memory());
    }

    /** Forgets this player's last seconds. For a GameTest: the game keeps a stand-in player between tests. */
    public static void forget(ServerPlayer player) {
        MEMORIES.remove(player);
        blowIsOver(player);
    }

    /** The next hit is a new blow. For a GameTest that deals several blows within one tick of the world, and with no clip. */
    public static void blowIsOver(ServerPlayer player) {
        FILLED.forget(player);
        FILLED_BY.remove(player);
    }

    /**
     * How much the Focus grew by the blow of this player that landed at {@code gameTime}; 0 when no blow filled it
     * then. A blow with energy fills nothing, because it was paid from the same bar. The timed hit
     * ({@code combat/divergent/TimedHit}) turns a plain punch into a blow with energy a moment after it has filled the
     * Focus, and asks here what to take back with its share.
     */
    public static float gainOfBlowAt(ServerPlayer player, long gameTime) {
        return FILLED.wasDoneAt(player, gameTime) ? FILLED_BY.getOrDefault(player, 0.0F) : 0.0F;
    }

    /** Has this player attacked and defended within the time of the mix? For the test panel, and for whatever shows it later. */
    public static boolean isMixing(ServerPlayer player) {
        return memoryOf(player).isMixing(player.level().getGameTime(), SorceryConfig.ENERGY.focusGainTuning());
    }

    /** How many ticks this player's mix still runs; 0 when it does not. For the display ({@link FocusSignals}). */
    public static int mixTicksLeft(ServerPlayer player) {
        return memoryOf(player).mixTicksLeft(player.level().getGameTime(), SorceryConfig.ENERGY.focusGainTuning());
    }

    // =====================================================================
    // A blow that lands
    // =====================================================================

    private static void afterHitDealt(DealDamageEvent.Post event) {
        ServerPlayer player = MeleeHits.epicFightAttacker(event);
        if (player != null) {
            // In the "post" event this is the final damage, after the target's armor.
            blowLanded(player, event.getTarget(), event.getModifiedDamage(), event.getDamageSource().getUsedItem());
        }
    }

    private static void afterVanillaHitDealt(LivingDamageEvent.Post event) {
        // Null for everything but a vanilla punch or swing, also for the second impact: it has its own damage type.
        ServerPlayer player = MeleeHits.vanillaAttacker(event.getSource());
        if (player != null) {
            blowLanded(player, event.getEntity(), event.getNewDamage(), player.getMainHandItem());
        }
    }

    /**
     * A melee hit of the player has dealt its damage. It fills the Focus when it took health from somebody who
     * counts, and when it is the blow itself: not a splash, not a second enemy of the same swing, not a blow
     * that carried energy (that was paid from the same bar), and of a special only the first.
     * Public so that a GameTest can call it with a stand-in player.
     *
     * @param damage   the final damage of the hit
     * @param usedItem the item the hit was made with; {@code ItemStack.EMPTY} for a bare hand
     * @return how much the Focus grew, 0 to 1
     */
    public static float blowLanded(ServerPlayer player, LivingEntity target, float damage, ItemStack usedItem) {
        if (!(damage > 0.0F) || !SorceryPlayers.get(player).isSorcerer() || !CombatTracker.givesAGain(player, target, spawnerMobsCount())) {
            return 0.0F;
        }
        if (HitSplash.isStriking() || !SpecialBlows.mayGiveEnergy(player) || FocusCharge.spentInThisSwing(player)) {
            return 0.0F;
        }
        if (FILLED.isDone(player)) {
            return 0.0F;
        }
        if (SpecialBlows.isStriking(player) && !SpecialBlows.fillsFocusNow(player)) {
            return 0.0F;
        }
        FILLED.done(player);
        boolean weapon = FocusCharge.carrierOf(usedItem) != CeModel.Carrier.FIST;
        float gained = give(player, FocusGainRules.Action.BLOW, weapon);
        FILLED_BY.put(player, gained);
        if (SpecialBlows.isStriking(player)) {
            SpecialBlows.focusGained(player, gained);
        }
        return gained;
    }

    // =====================================================================
    // The defences
    // =====================================================================

    /** Epic Fight's guard has had its say. A parry is reported by the guard skill itself; a guard that broke is no block. */
    private static void afterTheGuard(TakeDamageEvent.Income event, EventContext context) {
        if (event.getResult() != AttackResult.ResultType.BLOCKED || event.isParried() || ForearmBlock.stopped(event)
                || !(event.getEntityPatch() instanceof ServerPlayerPatch patch)
                || !(patch.getHoldingSkill() instanceof GuardSkill) || patch.getEntityState().hurt()) {
            return;
        }
        blocked(patch.getOriginal(), event.getDamageSource().getEntity());
    }

    /** The guard of this player goes up: the first blow it stops counts again. */
    public static void guardRaised(ServerPlayer player) {
        memoryOf(player).guardRaised();
    }

    /** A dash or a dodge of this player begins: the first blow it slips counts again. */
    public static void dodgeBegins(ServerPlayer player) {
        memoryOf(player).dodgeBegins();
    }

    /**
     * A blow was stopped by the raised guard, with no parry.
     *
     * @param opponent who dealt it: for an arrow the archer, not the arrow
     * @return how much the Focus grew, 0 to 1
     */
    public static float blocked(ServerPlayer player, @Nullable Entity opponent) {
        return defended(player, FocusGainRules.Action.BLOCK, opponent);
    }

    /** A blow was parried. @return how much the Focus grew, 0 to 1 */
    public static float parried(ServerPlayer player, @Nullable Entity opponent) {
        return defended(player, FocusGainRules.Action.PARRY, opponent);
    }

    /** A blow that would have hit him went past, because he had left the place. @return how much the Focus grew, 0 to 1 */
    public static float dodged(ServerPlayer player, @Nullable Entity opponent) {
        return defended(player, FocusGainRules.Action.DODGE, opponent);
    }

    /**
     * "Can be an opponent" and not "is fought": the first blow of a fight comes here before the fight is open.
     */
    private static float defended(ServerPlayer player, FocusGainRules.Action action, @Nullable Entity opponent) {
        if (opponent == null || !SorceryPlayers.get(player).isSorcerer() || !CombatTracker.canBeOpponent(player, opponent, spawnerMobsCount())) {
            return 0.0F;
        }
        return give(player, action, false);
    }

    // =====================================================================
    // Shared
    // =====================================================================

    /** {@code focus.gain.spawnerMobs}: the Focus holds one bar at most and drains, so there is no farm to close. */
    private static boolean spawnerMobsCount() {
        return SorceryConfig.ENERGY.focusGainSpawnerMobs.get();
    }

    private static float give(ServerPlayer player, FocusGainRules.Action action, boolean weapon) {
        FocusGainRules.Gain gain = FocusGainRules.gain(action, weapon, memoryOf(player), player.level().getGameTime(),
            SorceryConfig.ENERGY.focusGainTuning());
        if (!(gain.amount() > 0.0F)) {
            return 0.0F;
        }
        if (action == FocusGainRules.Action.PARRY || action == FocusGainRules.Action.DODGE) {
            // A defence that counts here counts for the gauge of Black Flash too. His blows it hears itself: it also takes those with energy.
            FlashGauge.defended(player);
        }
        SorceryData data = SorceryPlayers.get(player);
        float before = data.getFocus();
        // A parry stands outside the vow: whoever has given up his guard makes none.
        float vow = action == FocusGainRules.Action.PARRY ? 1.0F : RiskVow.gains(player);
        float cells = gain.amount() * SorceryConfig.BALANCE.numbers().focusGainFactor() * vow;
        float share = FocusCharge.shareOf(player, cells);
        float after = FocusGainRules.after(before, share);
        data.setFocus(after);
        // The time before the Focus drains is counted from the last gain, also when the bar was full already.
        FocusCharge.heldFromNow(player);
        FightLog.note(player, "Focus +" + twoDecimals(cells) + " cells for a " + action.words()
            + (gain.isDoubled() ? ", doubled: attack and defence within " + SorceryConfig.ENERGY.focusGainMixSeconds.get() + " s" : "")
            + (gain.mix() == FocusGainRules.Mix.DEFENCE_ONLY ? ", a part only: no blow of his own landed before it" : "")
            + ": " + FocusCharge.inCells(player, before) + " -> " + FocusCharge.inCells(player, after) + ".");
        // His own game is told also when the bar was full already: the good action is seen all the same.
        FocusSignals.gained(player, share, gain.isDoubled());
        return after - before;
    }

    /**
     * Cells that a skill of cursed energy gives him, outside of the rules for good actions: nothing doubles or shortens them. The caller writes the fight log.
     *
     * @return how much the Focus grew, as a share of the full one
     */
    public static float fill(ServerPlayer player, float cells) {
        SorceryData data = SorceryPlayers.get(player);
        float before = data.getFocus();
        float share = FocusCharge.shareOf(player, cells);
        data.setFocus(FocusGainRules.after(before, share));
        FocusCharge.heldFromNow(player);
        FocusSignals.gained(player, share, false);
        return data.getFocus() - before;
    }
}
