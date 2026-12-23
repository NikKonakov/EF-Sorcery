package com.sorcery.epicfightsorcery.ce;

import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.hitstop.HitStop;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/**
 * Cursed energy in the running game (roadmap step 2.4): a Sorcerer gains it by landing hits,
 * gains less by taking them, and out of combat it creeps back up to the reserve.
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
        // Epic Fight's own hooks. They run on the server, and the "deliver" ones fire only for
        // attacks made in Epic Fight's battle mode.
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
        CeTuning tuning = SorceryConfig.ceTuning();
        float reserve = CeModel.reserveOf(data.isSorcerer(), data.hasEatenRelic(), tuning);
        data.setCursedEnergy(CeModel.fillToReserve(data.getCursedEnergy(), reserve));
    }

    // =====================================================================
    // Hits
    // =====================================================================

    /** Epic Fight is about to work out the damage of an attack: remember the target's health. */
    private static void beforeHitDealt(DealDamageEvent.Pre event) {
        if (event.getEntityPatch().getOriginal() instanceof ServerPlayer player && SorceryPlayers.get(player).isSorcerer()) {
            HEALTH_BEFORE_HIT.put(event.getTarget(), event.getTarget().getHealth());
        }
    }

    /** The attack has landed and the target has lost the health. */
    private static void afterHitDealt(DealDamageEvent.Post event) {
        LivingEntity target = event.getTarget();
        Float healthBefore = HEALTH_BEFORE_HIT.remove(target);
        if (!(event.getEntityPatch().getOriginal() instanceof ServerPlayer player)) {
            return;
        }
        // In the "post" event this is the final damage, after the target's armor.
        float damage = event.getModifiedDamage();
        // If the "before" hook did not run for this hit, the health left plus the damage is the
        // best guess. It is exact unless the hit killed.
        float ceBefore = SorceryPlayers.get(player).getCursedEnergy();
        hitDealt(player, target, damage, healthBefore != null ? healthBefore : target.getHealth() + damage);
        boolean charged = HitReport.landed(player, target, damage, ceBefore, SorceryPlayers.get(player).getCursedEnergy());
        // What everyone sees of the hit: both fighters stand still for a moment. Only when the
        // player touched the target: an arrow shot earlier can land in the middle of a punch.
        if (event.getDamageSource().getDirectEntity() == player) {
            HitStop.playerHitLanded(player, target, damage, charged);
        }
    }

    /**
     * The player behind a plain vanilla melee hit, or null when the damage is anything else.
     * <p>
     * Epic Fight wraps the attacks of its battle mode in its own damage source class; those are
     * handled by Epic Fight's hooks and must not be counted twice. For a vanilla punch or sword
     * swing the player is both the cause and the "direct" cause; for an arrow the direct cause
     * is the arrow.
     */
    public static ServerPlayer vanillaMeleeAttacker(DamageSource source) {
        if (source instanceof EpicFightDamageSource || !source.is(DamageTypes.PLAYER_ATTACK)) {
            return null;
        }
        return source.getEntity() instanceof ServerPlayer player && source.getDirectEntity() == player ? player : null;
    }

    /** NeoForge is about to apply a vanilla melee hit: remember the target's health, as above. */
    private static void beforeVanillaHitDealt(LivingDamageEvent.Pre event) {
        ServerPlayer player = vanillaMeleeAttacker(event.getSource());
        if (player != null && SorceryPlayers.get(player).isSorcerer()) {
            HEALTH_BEFORE_HIT.put(event.getEntity(), event.getEntity().getHealth());
        }
    }

    /** A vanilla melee hit has landed. getNewDamage is the final damage, after the target's armor. */
    private static void afterVanillaHitDealt(LivingDamageEvent.Post event) {
        ServerPlayer player = vanillaMeleeAttacker(event.getSource());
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
     * A Sorcerer's hit gives cursed energy when its target counts: a mob that can be an opponent
     * (not a player, not from a spawner, not on the exclusion tag) and is either a hostile kind
     * of mob or one the player is already fighting. Punching a cow gives nothing.
     */
    public static void hitDealt(ServerPlayer player, LivingEntity target, float damage, float targetHealthBefore) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer() || !CombatTracker.canBeOpponent(target)) {
            return;
        }
        // "Enemy" is vanilla's marker for mobs that are always hostile, like a zombie.
        if (!(target instanceof Enemy) && !CombatTracker.isFighting(player, target)) {
            return;
        }
        CeTuning tuning = SorceryConfig.ceTuning();
        float gain = CeModel.gainOnHitDealt(damage, targetHealthBefore, strengthOf(player, tuning), tuning);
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
        if (!data.isSorcerer() || attacker == null || !CombatTracker.isFighting(player, attacker)) {
            return;
        }
        CeTuning tuning = SorceryConfig.ceTuning();
        // The health is already reduced here. Adding the damage back gives the health before,
        // capped at the maximum for the case that the hit killed.
        float healthBefore = Math.min(player.getMaxHealth(), player.getHealth() + damage);
        float gain = CeModel.gainOnHitTaken(damage, healthBefore, strengthOf(player, tuning), tuning);
        data.setCursedEnergy(CeModel.add(data.getCursedEnergy(), gain, tuning));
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
        if (!data.isSorcerer()) {
            return;
        }
        CeTuning tuning = SorceryConfig.ceTuning();
        float reserve = CeModel.reserveOf(true, data.hasEatenRelic(), tuning);
        data.setCursedEnergy(CeModel.regen(data.getCursedEnergy(), reserve, CombatTracker.isInCombat(player), ticks, tuning));
    }

    /** How strong the player's cursed energy is in the armor they wear right now. */
    private static float strengthOf(ServerPlayer player, CeTuning tuning) {
        // getArmorValue is the total of all armor pieces, so armor from other mods counts too.
        return CeModel.armorStrength(player.getArmorValue(), tuning);
    }
}
