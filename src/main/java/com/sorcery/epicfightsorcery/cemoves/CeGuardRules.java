package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;

/**
 * The rules of CE Guard (roadmap step 6.1) as plain calculations, with no Epic Fight classes, so
 * that the unit tests can run them without starting the game. {@link CeGuard} connects them to
 * Epic Fight's events.
 * <p>
 * What CE Guard is in this mod: in Epic Fight a block already stops all of the hit's damage, and
 * what the block costs is stamina. A guard breaks when the stamina runs out. So CE Guard lets the
 * Focus pay that stamina: every block draws on the Focus first, and the guard breaks only when
 * the Focus and the stamina are both used up.
 */
public final class CeGuardRules {
    private CeGuardRules() {}

    /**
     * What one block costs after the Focus has paid its share.
     *
     * @param focusLeft  the Focus after the block, from 0 to 1
     * @param staminaCost the stamina the player still pays; 0 when the Focus covered it all
     */
    public record Payment(float focusLeft, float staminaCost) {}

    /**
     * Splits the stamina cost of one block between the Focus and the stamina bar. The Focus
     * pays first.
     *
     * @param staminaCost          what Epic Fight wants for this block
     * @param focus               the Focus now, from 0 (empty) to 1 (full)
     * @param staminaPerFullFocus how much stamina a full Focus can pay for (config
     *                             {@code guard.staminaPerFullFocus}); 0 switches the payment off
     * @param ceStrength           the armor rule: 1 in light armor, down to 0.3 in heavy armor. A
     *                             weaker Focus pays for less stamina
     */
    public static Payment pay(float staminaCost, float focus, float staminaPerFullFocus, float ceStrength) {
        // "x > 0 ? x : 0" also turns NaN ("not a number") into 0, which Math.max would pass on.
        float cost = staminaCost > 0.0F ? staminaCost : 0.0F;
        float held = focus > 0.0F ? focus : 0.0F;
        // Stamina that one full Focus is worth right now.
        float worth = staminaPerFullFocus * ceStrength;
        if (cost == 0.0F || held == 0.0F || !(worth > 0.0F)) {
            return new Payment(held, cost);
        }
        float covered = Math.min(cost, held * worth);
        float focusLeft = Math.max(0.0F, held - covered / worth);
        return new Payment(focusLeft, cost - covered);
    }

    /**
     * True when a player should be given Epic Fight's basic Guard skill
     * ({@link SorcererGuardSkill}): a Sorcerer whose guard slot is empty. A slot that already
     * holds a guard skill is never touched, and a Human learns the skill the Epic Fight way.
     */
    public static boolean shouldGiveGuardSkill(boolean sorcerer, boolean guardSlotEmpty) {
        return sorcerer && guardSlotEmpty;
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

    /**
     * Lets a player's Focus pay for a block and returns the stamina that is left to pay. Changes
     * nothing, and returns the full cost, for a Human and for a Sorcerer who has not opened CE
     * Guard yet.
     */
    public static float payFromFocus(SorceryData data, float staminaCost, float staminaPerFullFocus, float ceStrength) {
        if (!data.isSorcerer() || !data.hasCeStep(CeStep.CE_GUARD)) {
            return staminaCost;
        }
        Payment payment = pay(staminaCost, data.getFocus(), staminaPerFullFocus, ceStrength);
        data.setFocus(payment.focusLeft());
        return payment.staminaCost();
    }
}
