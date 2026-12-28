package com.sorcery.epicfightsorcery.combat.guard;

/**
 * The rules of CE Guard (roadmap step 6.1) as plain calculations, with no Epic Fight classes, so
 * that the unit tests can run them without starting the game. {@link CeGuard} connects them to
 * Epic Fight's events.
 * <p>
 * What CE Guard is in this mod: in Epic Fight a block already stops all of the hit's damage, and
 * what the block costs is stamina. A guard breaks when the stamina runs out. With the skill key on,
 * cursed energy pays that stamina first, and the guard breaks only when the energy and the stamina
 * together do not cover the blow.
 */
public final class CeGuardRules {
    private CeGuardRules() {}

    /**
     * What one block costs after cursed energy has paid its share.
     *
     * @param energyPaid  what the energy bar pays, as a share of the full bar
     * @param staminaCost the stamina the player still pays; 0 when the energy covered it all
     */
    public record Payment(float energyPaid, float staminaCost) {}

    /**
     * Splits the stamina cost of one block between cursed energy and the stamina bar. The energy
     * pays first, down to its last drop.
     *
     * @param staminaCost         what the block costs
     * @param energy              the energy now, as a share of the full bar
     * @param maxStamina          the player's full stamina bar
     * @param energyForAllStamina the share of the full energy bar that pays for as much as a full
     *                            stamina bar (config {@code guard.energy.shareForFullStamina})
     */
    public static Payment pay(float staminaCost, float energy, float maxStamina, float energyForAllStamina) {
        // "x > 0 ? x : 0" also turns NaN ("not a number") into 0, which Math.max would pass on.
        float cost = staminaCost > 0.0F ? staminaCost : 0.0F;
        float held = energy > 0.0F ? energy : 0.0F;
        // Stamina that one full energy bar is worth.
        float worth = energyForAllStamina > 0.0F ? maxStamina / energyForAllStamina : 0.0F;
        if (cost == 0.0F || held == 0.0F || !(worth > 0.0F)) {
            return new Payment(0.0F, cost);
        }
        float covered = Math.min(cost, held * worth);
        return new Payment(Math.min(held, covered / worth), cost - covered);
    }

    /**
     * True when the right mouse button should only guard and leave the held item alone
     * ({@code client/GuardUseBlocker}). All five must hold.
     *
     * @param sorcerer the player is a Sorcerer; for a Human, Epic Fight's own setting decides
     * @param battleMode Epic Fight's battle mode is on; in vanilla mode there is no guard
     * @param canGuard the Guard skill is there and accepts what is held
     * @param holdsShield a shield is in either hand; then the shield blocks, not the guard
     * @param guardOnUseKey guard and "use item" are on the same key
     */
    public static boolean guardWinsOverItemUse(boolean sorcerer, boolean battleMode, boolean canGuard,
            boolean holdsShield, boolean guardOnUseKey) {
        return sorcerer && battleMode && canGuard && !holdsShield && guardOnUseKey;
    }

    /**
     * True when a blocked hit is big enough for the feat: worth more than {@code hpFraction} of
     * the player's maximum health. {@code damage} is the hit before armor, as Epic Fight reports
     * it for a block.
     */
    public static boolean isFeatHit(float damage, float maxHealth, float hpFraction) {
        return maxHealth > 0.0F && damage > maxHealth * hpFraction;
    }
}
