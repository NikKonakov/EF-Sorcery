package com.sorcery.epicfightsorcery.combat;

import com.sorcery.epicfightsorcery.combat.FightVerdict.Limit;

/**
 * The anti-abuse rules of design doc section 9 that decide who can be part of a real fight,
 * as plain questions (roadmap step 2.2). {@link CombatTracker} gathers the facts from
 * the game and asks here, so {@code CombatRulesTest} can check every rule without the game.
 * Which of these limits debug mode lifts is in {@link Limit}.
 */
public final class CombatRules {
    private CombatRules() {}

    /**
     * What keeps this entity from being an opponent in a real fight?
     *
     * @param mob           it is a mob: a living creature the game steers, hostile or not
     * @param player        it is a player. Players never count, so nobody farms feats on a friend
     * @param excludedByTag its type is in the entity tag {@code epicfight_sorcery:feat_excluded}:
     *                      the list for mobs of other mods that only stand there and take hits
     * @param fromSpawner   it came out of a monster spawner or a trial spawner. Such mobs never
     *                      count, so a mob farm earns nothing
     */
    public static Limit limitOfOpponent(boolean mob, boolean player, boolean excludedByTag, boolean fromSpawner) {
        if (!mob || player) {
            return Limit.NOT_A_MOB;
        }
        if (excludedByTag) {
            return Limit.EXCLUDED;
        }
        return fromSpawner ? Limit.SPAWNER : Limit.NONE;
    }

    /**
     * What keeps this player from being in a real fight at all? Creative or spectator mode and
     * peaceful difficulty: there is no danger there, so nothing is earned. A dead player fights nobody.
     */
    public static Limit limitOfPlayer(boolean creative, boolean spectator, boolean peaceful, boolean alive) {
        if (!alive) {
            return Limit.DEAD;
        }
        if (spectator) {
            return Limit.SPECTATOR;
        }
        if (creative) {
            return Limit.CREATIVE;
        }
        return peaceful ? Limit.PEACEFUL : Limit.NONE;
    }
}
