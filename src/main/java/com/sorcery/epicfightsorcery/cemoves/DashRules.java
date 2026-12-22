package com.sorcery.epicfightsorcery.cemoves;

/**
 * The rules of a Sorcerer's dash, in plain Java with no game classes, so they can be tested
 * without a running game.
 * <p>
 * The dash is Epic Fight's own dodge skill "Step" (key: Left Alt by default, 3 stamina).
 * {@link SorcererDodgeSkill} gives it to a Sorcerer; {@code client/DashOutOfGuard} sends it
 * backward when it is pressed out of a block with no movement key held.
 */
public final class DashRules {
    private DashRules() {}

    /**
     * How long the recoil of a blocked hit keeps a bare-handed Sorcerer in place, in seconds.
     * The recoil clip is 0.5 s long, and with Epic Fight's default the whole clip locks walking
     * and turning. A mob that stays in touch, such as a slime, lands a blocked hit every 0.5 s
     * (Epic Fight gives 10 ticks without a hit after a block), so one recoil ran into the next
     * and the player could neither walk away nor turn (the author's report of Dec 22). Epic
     * Fight uses 0.2 s for the recoils of its own Parrying skill; the same value here leaves
     * about half of every half second free (the short blend into the clip counts as locked too).
     * <p>
     * It is a constant and not a config value: Epic Fight reads it once, when the clip is
     * registered, long before a config file is loaded.
     */
    public static final float GUARD_RECOIL_LOCK_SECONDS = 0.2F;

    /**
     * True when a player should be given Epic Fight's Step skill ({@link SorcererDodgeSkill}):
     * a Sorcerer whose dodge slot is empty. A slot that already holds a dodge skill, such as
     * Roll, is never touched, and a Human learns the skill the Epic Fight way.
     */
    public static boolean shouldGiveDodgeSkill(boolean sorcerer, boolean dodgeSlotEmpty) {
        return sorcerer && dodgeSlotEmpty;
    }

    /**
     * True when a dodge goes backward although no movement key is held.
     * <p>
     * Epic Fight takes the direction of a dodge from the movement keys, and with no key held it
     * goes forward. Out of a block "forward" is into the mob that is being blocked, so for a
     * Sorcerer who is guarding the dodge with no key goes backward, away from it. With any key
     * held Epic Fight's own direction stands, and so does every dodge outside a block.
     *
     * @param sorcerer       the player is on the Sorcerer path
     * @param guarding       the guard is held, or the recoil of a blocked hit is playing
     * @param anyMovementKey a movement key (or the stick of a controller) points somewhere;
     *                       two opposite keys cancel each other
     */
    public static boolean goesBackwardWithNoKey(boolean sorcerer, boolean guarding, boolean anyMovementKey) {
        return sorcerer && guarding && !anyMovementKey;
    }
}
