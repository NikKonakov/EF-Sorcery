package com.sorcery.epicfightsorcery.combat;

/**
 * The anti-abuse rules of design doc section 9 that decide who can be part of a real fight,
 * as plain yes-or-no questions (roadmap step 2.2). {@link CombatTracker} gathers the facts from
 * the game and asks here, so {@code CombatRulesTest} can check every rule without the game.
 */
public final class CombatRules {
    private CombatRules() {}

    /**
     * Can this entity be an opponent in a real fight?
     *
     * @param mob           it is a mob: a living creature the game steers, hostile or not
     * @param player        it is a player. Players never count, so nobody farms feats on a friend
     * @param excludedByTag its type is in the entity tag {@code epicfight_sorcery:feat_excluded}:
     *                      the list for mobs of other mods that only stand there and take hits
     * @param fromSpawner   it came out of a monster spawner or a trial spawner. Such mobs never
     *                      count, so a mob farm earns nothing
     */
    public static boolean canBeOpponent(boolean mob, boolean player, boolean excludedByTag, boolean fromSpawner) {
        return mob && !player && !excludedByTag && !fromSpawner;
    }

    /**
     * Can this player be in a real fight at all? Not in creative or spectator mode and not on
     * peaceful difficulty: there is no danger there, so nothing is earned. A dead player fights nobody.
     */
    public static boolean canFight(boolean creative, boolean spectator, boolean peaceful, boolean alive) {
        return alive && !creative && !spectator && !peaceful;
    }
}
