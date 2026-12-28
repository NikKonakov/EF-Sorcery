package com.sorcery.epicfightsorcery.combat.rules;

/** Whom a blow or a skill of the mod may meet, without the game. {@link BlowTargets} reads somebody off the world and asks here. */
final class BlowTargetRules {
    private BlowTargetRules() {}

    /**
     * What counts of somebody.
     *
     * @param isHisOwn     the player himself, an animal of his, a mob of his team, or whoever rides with him
     * @param isAPlayer    another player
     * @param mayBeFought  the game lets the player hurt that other player
     * @param isAMonster   a hostile mob
     * @param isCalmAtHeart an enderman, a piglin: it fights only whom it is angry at
     * @param isAfterHim   a mob that goes for the player now
     */
    record Who(boolean isHisOwn, boolean isAPlayer, boolean mayBeFought, boolean isAMonster, boolean isCalmAtHeart, boolean isAfterHim) {}

    static boolean mayHurt(Who who) {
        return !who.isHisOwn() && (!who.isAPlayer() || who.mayBeFought());
    }

    static boolean isEnemy(Who who) {
        return mayHurt(who) && !who.isAPlayer() && (who.isAMonster() && !who.isCalmAtHeart() || who.isAfterHim());
    }

    static boolean isRival(Who who) {
        return mayHurt(who) && who.isAPlayer();
    }
}
