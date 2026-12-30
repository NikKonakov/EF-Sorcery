package com.sorcery.epicfightsorcery.energy.focus;

import com.sorcery.epicfightsorcery.combat.hitstop.HitStop;
import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import com.sorcery.epicfightsorcery.combat.special.SpecialBlows;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.energy.skills.RiskVow;
import com.sorcery.epicfightsorcery.energy.vow.StillCore;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;

/**
 * Cursed energy in the running game (roadmap step 2.4): a Sorcerer gains it by landing hits,
 * gains less by taking them, and out of combat it creeps back up to the reserve. The skills of cursed energy
 * spend it ({@link #spend}, package {@code energy/skills/}).
 * <p>
 * This class only connects: it reads a hit or a tick from the game, asks {@link CeModel} for the
 * number and writes the result into the player data. All arithmetic is in {@link CeModel}.
 * <p>
 * Only Sorcerers gain or regenerate cursed energy. Everything runs on the server; the player
 * data sends the new amount to clients by itself.
 * <p>
 * {@link #hitDealt}, {@link #hitTaken} and {@link #regenerate} are public so that the GameTests
 * can call them with a stand-in player. Game code does not call them: the events above do.
 */
public final class CursedEnergy {
    private CursedEnergy() {}

    /** Regeneration runs once a second, not every tick, so clients get one update a second. */
    private static final int REGEN_INTERVAL_TICKS = 20;

    /**
     * The health a target had just before a Sorcerer's hit, kept from the "before" hook to the
     * "after" hook of the same hit. After the hit the game only knows the health that is left,
     * and a killing blow would otherwise count its full damage. A WeakHashMap forgets an entry
     * by itself once the mob is gone.
     */
    private static final Map<LivingEntity, Float> HEALTH_BEFORE_HIT = new WeakHashMap<>();

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        // Epic Fight's own hooks. They run on the server, and the "deliver" ones fire for attacks
        // made in Epic Fight's battle mode, and for arrows and tridents, which MeleeHits sorts out.
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_PRE.registerEvent(CursedEnergy::beforeHitDealt);
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(CursedEnergy::afterHitDealt);
        EpicFightEventHooks.Entity.TAKE_DAMAGE_POST.registerEvent(CursedEnergy::afterHitTaken);
        // A plain vanilla punch or swing, made outside battle mode, never reaches those two
        // "deliver" hooks. NeoForge's own damage events cover it, so cursed energy works the
        // same in both modes.
        gameBus.addListener(CursedEnergy::beforeVanillaHitDealt);
        gameBus.addListener(CursedEnergy::afterVanillaHitDealt);
        gameBus.addListener(CursedEnergy::onPlayerTick);
    }

    // =====================================================================
    // The reserve
    // =====================================================================

    /**
     * Raises the player's cursed energy to their reserve, if it is lower. Called at the two
     * moments the reserve is given: when a relic is eaten and when a player becomes a Sorcerer.
     * A plain Human has no reserve, so nothing happens for them.
     */
    public static void fillToReserve(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        data.setCursedEnergy(CeModel.fillToReserve(data.getCursedEnergy(), reserveOf(player)));
    }

    /** The level this player's cursed energy comes back to by itself; 0 for a Human who has eaten no relic. */
    public static float reserveOf(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        return CeModel.reserveOf(data.isSorcerer(), data.hasEatenRelic(), StillCore.reserveShare(player), SorceryConfig.ceTuning());
    }

    // =====================================================================
    // Hits
    // =====================================================================

    /** Epic Fight is about to work out the damage of an attack: remember the target's health. */
    private static void beforeHitDealt(DealDamageEvent.Pre event) {
        ServerPlayer player = MeleeHits.epicFightAttacker(event);
        if (player != null && SorceryPlayers.get(player).isSorcerer()) {
            HEALTH_BEFORE_HIT.put(event.getTarget(), event.getTarget().getHealth());
        }
    }

    /** The attack has landed and the target has lost the health. An arrow or a trident is no such attack (roadmap question 32). */
    private static void afterHitDealt(DealDamageEvent.Post event) {
        ServerPlayer player = MeleeHits.epicFightAttacker(event);
        if (player == null) {
            return;
        }
        LivingEntity target = event.getTarget();
        Float healthBefore = HEALTH_BEFORE_HIT.remove(target);
        // In the "post" event this is the final damage, after the target's armor.
        float damage = event.getModifiedDamage();
        // If the "before" hook did not run for this hit, the health left plus the damage is the
        // best guess. It is exact unless the hit killed.
        float ceBefore = SorceryPlayers.get(player).getCursedEnergy();
        hitDealt(player, target, damage, healthBefore != null ? healthBefore : target.getHealth() + damage);
        boolean charged = HitReport.landed(player, target, damage, ceBefore, SorceryPlayers.get(player).getCursedEnergy());
        // What everyone sees of the hit: both fighters stand still for a moment.
        HitStop.playerHitLanded(player, target, damage, charged);
    }

    /** NeoForge is about to apply a vanilla melee hit: remember the target's health, as above. */
    private static void beforeVanillaHitDealt(LivingDamageEvent.Pre event) {
        ServerPlayer player = MeleeHits.vanillaAttacker(event.getSource());
        if (player != null && SorceryPlayers.get(player).isSorcerer()) {
            HEALTH_BEFORE_HIT.put(event.getEntity(), event.getEntity().getHealth());
        }
    }

    /** A vanilla melee hit has landed. getNewDamage is the final damage, after the target's armor. */
    private static void afterVanillaHitDealt(LivingDamageEvent.Post event) {
        ServerPlayer player = MeleeHits.vanillaAttacker(event.getSource());
        if (player == null) {
            return;
        }
        LivingEntity target = event.getEntity();
        Float healthBefore = HEALTH_BEFORE_HIT.remove(target);
        float damage = event.getNewDamage();
        float ceBefore = SorceryPlayers.get(player).getCursedEnergy();
        hitDealt(player, target, damage, healthBefore != null ? healthBefore : target.getHealth() + damage);
        HitReport.landed(player, target, damage, ceBefore, SorceryPlayers.get(player).getCursedEnergy());
    }

    /**
     * A Sorcerer's hit gives cursed energy when its target counts ({@link CombatTracker#givesAGain}). A mob out of a spawner
     * does not, so that a mob farm fills no pool.
     */
    public static void hitDealt(ServerPlayer player, LivingEntity target, float damage, float targetHealthBefore) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer() || !CombatTracker.givesAGain(player, target, false) || !SpecialBlows.mayGiveEnergy(player) || isRunningDown(player)) {
            return;
        }
        CeTuning tuning = SorceryConfig.ceTuning();
        float gain = CeModel.underAVow(CeModel.gainOnHitDealt(damage, targetHealthBefore, strengthOf(player, tuning), tuning), RiskVow.gains(player) * StillCore.gains(player));
        data.setCursedEnergy(CeModel.add(data.getCursedEnergy(), gain, tuning));
    }

    /** Something with an owner (a mob, a mob's arrow) has damaged an entity that Epic Fight patches. */
    private static void afterHitTaken(TakeDamageEvent.Post event) {
        if (event.getEntityPatch().getOriginal() instanceof ServerPlayer player) {
            Entity attacker = event.getDamageSource().getEntity();
            float ceBefore = SorceryPlayers.get(player).getCursedEnergy();
            hitTaken(player, attacker, event.getDamage());
            // Remembered for the test panel, like the last hit given. The rule above is done by now.
            HitReport.taken(player, attacker, event.getDamage(), ceBefore, SorceryPlayers.get(player).getCursedEnergy());
        }
    }

    /**
     * A hit a Sorcerer took gives cursed energy when it came from a mob they are fighting. The
     * combat tracker opened that fight a moment earlier, when the attack reached the player, so
     * its rules (no players, no spawner mobs, no creative) apply here too.
     */
    public static void hitTaken(ServerPlayer player, Entity attacker, float damage) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer() || attacker == null || !CombatTracker.isFighting(player, attacker) || isRunningDown(player)) {
            return;
        }
        CeTuning tuning = SorceryConfig.ceTuning();
        // The health is already reduced here. Adding the damage back gives the health before,
        // capped at the maximum for the case that the hit killed.
        float healthBefore = Math.min(player.getMaxHealth(), player.getHealth() + damage);
        float gain = CeModel.underAVow(CeModel.gainOnHitTaken(damage, healthBefore, strengthOf(player, tuning), tuning), StillCore.gains(player));
        data.setCursedEnergy(CeModel.add(data.getCursedEnergy(), gain, tuning));
    }

    // =====================================================================
    // Spending
    // =====================================================================

    /**
     * How a skill of cursed energy is paid. Takes the whole price or nothing, and stops the pool from
     * refilling by itself for {@code energySkills.refillPauseSeconds}. It costs the same in creative, so that a
     * tester sees the bar move.
     *
     * @param price the price in points of cursed energy
     * @param what  what it is for, for the fight log
     * @return false for a Human and for a Sorcerer with too little, who keeps what he has
     */
    public static boolean spend(ServerPlayer player, float price, String what) {
        SorceryData data = SorceryPlayers.get(player);
        float before = data.getCursedEnergy();
        if (!data.isSorcerer() || !CeModel.canPay(before, price)) {
            return false;
        }
        take(player, data, price);
        if (price > 0.0F) {
            FightLog.note(player, what + " took " + NumberText.oneDecimal(price) + " CE, " + NumberText.oneDecimal(data.getCursedEnergy()) + " left.");
        }
        return true;
    }

    /**
     * Takes so much out of the pool, or what there is of it, as the block does, which leaves the rest to stamina, and a broken guard. The refill waits as after every payment. The caller writes the fight log.
     */
    public static void take(ServerPlayer player, float points) {
        take(player, SorceryPlayers.get(player), points);
    }

    /**
     * Gives a Sorcerer a share of the full pool at once, up to a full one. Nothing while the pool runs down as a clock.
     *
     * @return the cursed energy that came
     */
    public static float refill(ServerPlayer player, float share) {
        return give(player, CeModel.shareOf(share, SorceryConfig.ceTuning()));
    }

    /** The same in points, for a skill that gives cursed energy or takes nothing after all. */
    public static float give(ServerPlayer player, float points) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer() || isRunningDown(player)) {
            return 0.0F;
        }
        float before = data.getCursedEnergy();
        data.setCursedEnergy(CeModel.add(before, points, SorceryConfig.ceTuning()));
        return data.getCursedEnergy() - before;
    }

    private static void take(ServerPlayer player, SorceryData data, float price) {
        data.setCursedEnergy(CeModel.afterPaying(data.getCursedEnergy(), price));
        if (price > 0.0F) {
            player.setData(SorceryAttachments.ENERGY_PAID_AT, player.level().getGameTime());
        }
    }

    /** How full the pool is, 0 to 1. Always 0 for a Human. */
    public static float shareLeft(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        float full = SorceryConfig.ceTuning().capacity();
        return data.isSorcerer() && full > 0.0F ? Math.clamp(data.getCursedEnergy() / full, 0.0F, 1.0F) : 0.0F;
    }

    /**
     * One tick of a pool that runs down as a clock (borrowed time): it loses the same for everybody,
     * and while it runs nothing fills it, neither a hit nor time, so that whoever has more in the bar has more time and
     * nobody can stretch it.
     *
     * @param perSecond the cursed energy it loses in a second
     * @return what is left; 0 means the clock has run out
     */
    public static float runDown(ServerPlayer player, float perSecond) {
        SorceryData data = SorceryPlayers.get(player);
        data.setCursedEnergy(CeModel.afterRunningDown(data.getCursedEnergy(), perSecond, 1));
        long now = player.level().getGameTime();
        player.setData(SorceryAttachments.ENERGY_RAN_DOWN_AT, now);
        // And the refill by itself waits as after every payment.
        player.setData(SorceryAttachments.ENERGY_PAID_AT, now);
        return data.getCursedEnergy();
    }

    /** Did the pool run down as a clock in this tick or the one before? Then nothing fills it. */
    public static boolean isRunningDown(ServerPlayer player) {
        long at = player.getData(SorceryAttachments.ENERGY_RAN_DOWN_AT);
        long now = player.level().getGameTime();
        return at != CeModel.NEVER_PAID && now >= at && now - at <= 1L;
    }

    /** Could this player pay so much cursed energy right now? Asks only; {@link #spend} takes it. */
    public static boolean canPay(ServerPlayer player, float price) {
        SorceryData data = SorceryPlayers.get(player);
        return data.isSorcerer() && CeModel.canPay(data.getCursedEnergy(), price);
    }

    /** Does the pool stand still because something was paid a moment ago? */
    public static boolean isRefillPaused(ServerPlayer player) {
        return CeModel.refillPaused(player.level().getGameTime(), player.getData(SorceryAttachments.ENERGY_PAID_AT),
            SorceryConfig.ENERGY_SKILLS.refillPauseTicks());
    }

    // =====================================================================
    // Regeneration
    // =====================================================================

    /** The player tick, not the level tick, which runs once for every loaded dimension. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        // tickCount counts the ticks this player entity has lived; "% 20 == 0" is once a second.
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % REGEN_INTERVAL_TICKS == 0) {
            regenerate(player, REGEN_INTERVAL_TICKS);
        }
    }

    /** Out of combat, a Sorcerer's cursed energy below the reserve creeps back up to it. */
    public static void regenerate(ServerPlayer player, int ticks) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer() || isRefillPaused(player)) {
            return;
        }
        CeTuning tuning = SorceryConfig.ceTuning();
        data.setCursedEnergy(CeModel.regen(data.getCursedEnergy(), reserveOf(player), CombatTracker.isInCombat(player), ticks, tuning));
    }

    /** How strong the player's cursed energy is in the armor they wear right now. */
    private static float strengthOf(ServerPlayer player, CeTuning tuning) {
        // getArmorValue is the total of all armor pieces, so armor from other mods counts too.
        return CeModel.armorStrength(player.getArmorValue(), tuning);
    }
}
