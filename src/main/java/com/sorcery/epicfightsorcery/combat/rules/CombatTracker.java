package com.sorcery.epicfightsorcery.combat.rules;

import com.sorcery.epicfightsorcery.combat.rules.FightVerdict.Limit;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
import com.sorcery.epicfightsorcery.dev.testui.TestUi;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryTags;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The one answer to "is this player in a real fight?" (roadmap step 2.2). Cursed energy, feats
 * and the technique ladder ask here, so the rule is the same everywhere.
 * <p>
 * This class is the link to the game: it listens to three events, keeps one {@link CombatState}
 * per player, and counts combat time. The rules themselves are in {@link CombatState} (when a
 * fight starts and ends) and {@link CombatRules} (who can be in one).
 * <p>
 * The rules run on the server. A player's own client is told one thing, "you are in a fight"
 * or "you are not", so that it can show the combat indicator; nobody is told about other players.
 * It travels in the synced state ({@code SorceryView.inCombat}).
 * <p>
 * Debug mode lifts the limits of a real fight, and only here:
 * {@link #debugLifts}. Every feature that asks this class gets that with it.
 */
public final class CombatTracker {
    private CombatTracker() {}

    /** Game ticks in one second. */
    private static final int TICKS_PER_SECOND = 20;

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        // LOWEST and "true" (also receive cancelled events): Epic Fight cancels this event when
        // the player blocks or dodges the attack. A blocked or dodged attack is still an attack,
        // so this listener has to run after Epic Fight's and must not be skipped.
        gameBus.addListener(EventPriority.LOWEST, true, LivingIncomingDamageEvent.class, CombatTracker::onAttacked);
        gameBus.addListener(CombatTracker::onDamaged);
        gameBus.addListener(CombatTracker::onDeath);
        gameBus.addListener(CombatTracker::onPlayerTick);
    }

    // =====================================================================
    // Questions other features ask
    // =====================================================================

    /**
     * True while the player is in combat: a mob that attacked them is still near, a mob they
     * were fighting died a moment ago, or a mob that is after them is still close by after the
     * last fight. The combat icon, regeneration and the charge speed ask this.
     */
    public static boolean isInCombat(ServerPlayer player) {
        return state(player).inCombat();
    }

    /** Both sides, on a client only for its own player: nobody changes his skills or his vow in the middle of a fight. */
    public static boolean isInAFight(Player player) {
        return player instanceof ServerPlayer serverPlayer ? isInCombat(serverPlayer) : SorceryPlayers.view(player).own().filter(SorceryView.Own::inCombat).isPresent();
    }

    /**
     * The strict answer: true only while a fight with a mob that attacked the player is open.
     * Combat time for the technique ladder counts this, so that it cannot be collected by
     * waiting next to a mob that cannot reach the player. In debug mode the player's own hit opens a fight too.
     */
    public static boolean isInOpenFight(ServerPlayer player) {
        return state(player).inOpenFight();
    }

    /**
     * Is a mob that is after the player close by? "After the player" means the mob has the
     * player as its target, whatever kind of mob it is: a zombie that has seen them, a wolf
     * they made angry. A mob that can never be an opponent (from a spawner, on the exclusion
     * tag) does not count.
     *
     * @param radius how close, in blocks; 0 or less answers false
     */
    public static boolean isThreatened(ServerPlayer player, double radius) {
        if (!(radius > 0.0)) {
            return false;
        }
        // The box is only the first, cheap cut; the distance check below makes it a sphere.
        AABB box = player.getBoundingBox().inflate(radius);
        return !player.serverLevel().getEntitiesOfClass(Mob.class, box, mob ->
            mob.isAlive()
                && isAfter(mob, player)
                && mob.distanceToSqr(player) <= radius * radius
                && canBeOpponent(player, mob)).isEmpty();
    }

    /** How many ticks combat still goes on with no open fight; see {@link CombatState#lingerTicksLeft}. Only shown. */
    public static long lingerTicksLeft(ServerPlayer player) {
        return state(player).lingerTicksLeft();
    }

    /** How many mobs the player is fighting right now. */
    public static int opponents(ServerPlayer player) {
        return state(player).opponents();
    }

    /** True while {@code entity} is one of the mobs the player is fighting. */
    public static boolean isFighting(ServerPlayer player, Entity entity) {
        return state(player).isFighting(entity.getUUID());
    }

    /**
     * The style ladder has put the player on a new step: a fight that is open now began before
     * that, so its kill is not the "clean kill" the new step may ask for ({@link #isCleanFight}).
     */
    public static void cleanFightsStartOver(ServerPlayer player) {
        state(player).cleanFightsStartOver();
    }

    /**
     * Opens the fight with a mob that never attacks, or keeps it going: only for the training
     * dummy that can die ({@code dev/dummy/TrainingDummy}), a tool of the development run. The same
     * limits hold as for a real attacker: no fight in creative or on Peaceful, except in debug mode.
     */
    public static void fightWithDummy(ServerPlayer player, Entity dummy) {
        attacked(player, dummy);
    }

    /**
     * True while the fight with {@code entity} is open, the player has lost no health, to
     * anything, since that mob's first attack reached them, and the fight began after the style
     * ladder last put the player on a step ({@link #cleanFightsStartOver}). The step Mastery
     * asks for a kill in such a fight ({@code combat/fist/StyleLadder}).
     */
    public static boolean isCleanFight(ServerPlayer player, Entity entity) {
        return state(player).isCleanFight(entity.getUUID());
    }

    /** {@link #isCleanFight} with the reason when the answer is no; see {@link CombatState#cleanOf}. Only shown. */
    public static CombatState.Clean cleanOf(ServerPlayer player, Entity entity) {
        return state(player).cleanOf(entity.getUUID());
    }

    /** How many of the player's open fights are clean ones right now. Only shown. */
    public static int cleanFights(ServerPlayer player) {
        return state(player).cleanFights();
    }

    /**
     * True when the limits of a real fight are lifted for this player: debug mode is on, in the
     * development run. Then a fight counts in creative and on Peaceful, with every mob, also
     * one from a spawner, and the player's first hit opens it. What a goal itself asks for (a
     * kill by the second impact, no health lost, a Cursed mob) stays.
     * <p>
     * This is the one place where a rule of the mod asks for debug mode. Do not ask it anywhere
     * else: ask {@link #canFight}, {@link #canBeOpponent(ServerPlayer, Entity)}, {@link #isFighting} or {@link #verdict}.
     */
    private static boolean debugLifts(ServerPlayer player) {
        return TestUi.shows(player);
    }

    /**
     * Does a hit on, or the kill of, this mob count as part of a real fight of this player, and
     * why (not)? The ladder and the feats ask this; see {@code progress/feat/FeatGrants.counts}. A mob that is
     * after the player counts before its first blow, or whoever strikes first and well would earn nothing.
     */
    public static FightVerdict verdict(ServerPlayer player, Entity opponent) {
        return FightVerdict.of(debugLifts(player), limitOfPlayer(player), limitOfOpponent(opponent),
            state(player).isRealFight(opponent.getUUID()) || isAfter(opponent, player) ? Limit.NONE : Limit.NO_FIGHT);
    }

    /** True for a mob that has this player as its target: it began the fight, although no blow of it has reached him yet. */
    private static boolean isAfter(Entity entity, ServerPlayer player) {
        return entity instanceof Mob mob && mob.getTarget() == player;
    }

    /** {@link #canFight} with the reason. */
    public static FightVerdict verdict(ServerPlayer player) {
        return FightVerdict.of(debugLifts(player), limitOfPlayer(player));
    }

    /**
     * Can this entity count as an opponent of this player at all? A mob, not a player, not on
     * the exclusion tag and not from a spawner. It says nothing about whether a fight is going on.
     */
    public static boolean canBeOpponent(ServerPlayer player, Entity entity) {
        return FightVerdict.of(debugLifts(player), limitOfOpponent(entity)).counts();
    }

    /**
     * The same, but a mob out of a spawner counts too when the caller says so. The Focus asks this way ({@code energy/focus/FocusGain}): it holds
     * one bar at most and drains, so a spawner is no farm for it.
     */
    public static boolean canBeOpponent(ServerPlayer player, Entity entity, boolean alsoFromASpawner) {
        return FightVerdict.of(debugLifts(player), limitOfOpponent(entity, alsoFromASpawner)).counts();
    }

    /**
     * The one answer to "does a blow against him give something?": the cursed energy, the Focus and the gauge of Black Flash ask here
     * ({@link CombatRules#givesAGain}). A cow gives nothing until it fights back, but in debug mode, where every hit opens a fight.
     *
     * @param alsoFromASpawner true for a bar that holds little and drains, false for the pool of cursed energy
     */
    public static boolean givesAGain(ServerPlayer player, Entity target, boolean alsoFromASpawner) {
        // "Enemy" is vanilla's marker for mobs that are always hostile.
        return CombatRules.givesAGain(canBeOpponent(player, target, alsoFromASpawner), target instanceof Enemy, isFighting(player, target));
    }

    private static Limit limitOfOpponent(Entity entity) {
        return limitOfOpponent(entity, false);
    }

    private static Limit limitOfOpponent(Entity entity, boolean alsoFromASpawner) {
        return CombatRules.limitOfOpponent(
            entity instanceof Mob,
            entity instanceof Player,
            entity.getType().is(SorceryTags.FEAT_EXCLUDED),
            !alsoFromASpawner && entity instanceof Mob mob && isFromSpawner(mob));
    }

    /** Can this player be in a real fight? Not in creative, spectator or peaceful. */
    public static boolean canFight(ServerPlayer player) {
        return verdict(player).counts();
    }

    private static Limit limitOfPlayer(ServerPlayer player) {
        return CombatRules.limitOfPlayer(
            player.isCreative(),
            player.isSpectator(),
            player.level().getDifficulty() == Difficulty.PEACEFUL,
            player.isAlive());
    }

    /**
     * True for a mob that came out of a monster spawner or a trial spawner.
     * <p>
     * NeoForge remembers how every mob was spawned and saves it with the mob
     * ({@code Mob.getSpawnType()}), so the mod needs no flag of its own. The value is null for a
     * mob that was never "finalized", for example one built by another mod's code.
     */
    private static boolean isFromSpawner(Mob mob) {
        MobSpawnType spawnType = mob.getSpawnType();
        return spawnType == MobSpawnType.SPAWNER || spawnType == MobSpawnType.TRIAL_SPAWNER;
    }

    // =====================================================================
    // The three events
    // =====================================================================

    /**
     * Something attacked a living entity. NeoForge fires this first, before armor, blocking and
     * the short time of invulnerability after a hit, so it is the moment "the attack reached
     * the player". If the attacker can be an opponent, the fight with it starts or goes on. In
     * debug mode the player's own hit is enough too ({@link #debugLifts}).
     */
    private static void onAttacked(LivingIncomingDamageEvent event) {
        // getEntity() of a damage source is whoever is responsible: for an arrow, the skeleton.
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof ServerPlayer hitter && debugLifts(hitter) && event.getAmount() > 0.0F
                && canFight(hitter) && canBeOpponent(hitter, event.getEntity())) {
            state(hitter).opensInDebugMode(event.getEntity().getUUID());
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (attacker == null || !(event.getAmount() > 0.0F)) {
            return;
        }
        attacked(player, attacker);
    }

    /** An attack that opens the fight, or keeps it going, if both can be in one. */
    private static void attacked(ServerPlayer player, Entity attacker) {
        if (limitOfPlayer(player) == Limit.NONE && limitOfOpponent(attacker) == Limit.NONE) {
            state(player).opponentAttacked(attacker.getUUID());
        } else if (canFight(player) && canBeOpponent(player, attacker)) {
            // Only debug mode lets it count: the fight ends with it.
            state(player).opensInDebugMode(attacker.getUUID());
        }
    }

    /**
     * A living entity lost health. If a player did it to a mob they are already fighting, the
     * fight goes on. Hitting a mob that never attacked starts nothing here. If a player is the one
     * who lost the health, none of their open fights is a clean one any more
     * ({@link #isCleanFight}).
     */
    private static void onDamaged(LivingDamageEvent.Post event) {
        if (!(event.getNewDamage() > 0.0F)) {
            return;
        }
        if (event.getSource().getEntity() instanceof ServerPlayer player) {
            state(player).playerHit(event.getEntity().getUUID());
        }
        if (event.getEntity() instanceof ServerPlayer hurt) {
            // The attack that opened a fight was heard earlier, in onAttacked, so a first blow
            // that takes health already marks its own fight.
            state(hurt).playerLostHealth();
        }
    }

    /**
     * A living entity died. For every player who was fighting it, that fight is over and combat
     * lasts a little longer ({@code combat.lingerAfterKillSeconds}). It does not matter who or
     * what killed the mob.
     */
    private static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level) || dead instanceof Player) {
            return;
        }
        int lingerTicks = (int) Math.round(SorceryConfig.ENERGY.combatLingerAfterKillSeconds.get() * TICKS_PER_SECOND);
        for (ServerPlayer player : level.players()) {
            // opponentDied does nothing for a player who was not fighting this mob.
            state(player).opponentDied(dead.getUUID(), lingerTicks);
        }
    }

    /**
     * Once per tick per player: end the fights that are over and count combat time. This is the
     * player tick and not the level tick, which runs once for every loaded dimension.
     */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        CombatState state = state(player);
        if (state.inCombat()) {
            // A player at peace, the usual case, skips this block.
            tickFights(player, state);
        }
    }

    private static void tickFights(ServerPlayer player, CombatState state) {
        if (!canFight(player)) {
            state.clear();
            return;
        }
        if (!debugLifts(player)) {
            state.endFightsOfDebugMode();
        }

        double radius = SorceryConfig.ENERGY.combatNearRadius.get();
        int memoryTicks = (int) Math.round(SorceryConfig.ENERGY.combatMemorySeconds.get() * TICKS_PER_SECOND);
        double threatRadius = SorceryConfig.ENERGY.combatThreatRadius.get();
        ServerLevel level = player.serverLevel();
        state.tick(memoryTicks,
            opponent -> isNear(level, player, opponent, radius),
            () -> isThreatened(player, threatRadius));

        // An open fight only: the time after a kill, and the time a mob is merely still
        // coming, keep the player in combat but must not fill the ladder's clock.
        if (state.inOpenFight()) {
            SorceryData data = SorceryPlayers.get(player);
            if (data.isSorcerer()) {
                // Combat time is kept for each step of the style ladder: enough of it at a step
                // opens the next one (combat/fist/StyleLadder reads it).
                data.addStyleCombatTicks(data.getStyleStep(), 1);
            }
        }
    }

    /** Is the mob with this id alive, in the player's dimension and within the radius? */
    private static boolean isNear(ServerLevel level, ServerPlayer player, UUID opponent, double radius) {
        Entity entity = level.getEntity(opponent);
        return entity instanceof LivingEntity living
            && living.isAlive()
            // distanceToSqr is the squared distance; comparing squares avoids a square root.
            && living.distanceToSqr(player) <= radius * radius;
    }

    private static CombatState state(ServerPlayer player) {
        // getData creates an empty state the first time it is asked, so this is never null.
        return player.getData(SorceryAttachments.COMBAT_STATE);
    }
}
