package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import net.minecraft.resources.ResourceLocation;

/**
 * The rules of CE Guard (roadmap step 6.1) as plain calculations, with no Epic Fight classes, so
 * that the unit tests can run them without starting the game. {@link CeGuard} connects them to
 * Epic Fight's events.
 * <p>
 * What CE Guard is in this mod: in Epic Fight a block already stops all of the hit's damage, and
 * what the block costs is stamina. A guard breaks when the stamina runs out. So CE Guard lets the
 * Buffer pay that stamina: every block draws on the Buffer first, and the guard breaks only when
 * the Buffer and the stamina are both used up.
 */
public final class CeGuardRules {
    private CeGuardRules() {}

    /** The feat that opens CE Guard. The book lists the same id in {@code book/BookFeats}. */
    public static final ResourceLocation FEAT = ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "ce_guard");

    /**
     * What one block costs after the Buffer has paid its share.
     *
     * @param bufferLeft  the Buffer after the block, from 0 to 1
     * @param staminaCost the stamina the player still pays; 0 when the Buffer covered it all
     */
    public record Payment(float bufferLeft, float staminaCost) {}

    /**
     * Splits the stamina cost of one block between the Buffer and the stamina bar. The Buffer
     * pays first.
     *
     * @param staminaCost          what Epic Fight wants for this block
     * @param buffer               the Buffer now, from 0 (empty) to 1 (full)
     * @param staminaPerFullBuffer how much stamina a full Buffer can pay for (config
     *                             {@code guard.staminaPerFullBuffer}); 0 switches the payment off
     * @param ceStrength           the armor rule: 1 in light armor, down to 0.3 in heavy armor. A
     *                             weaker Buffer pays for less stamina
     */
    public static Payment pay(float staminaCost, float buffer, float staminaPerFullBuffer, float ceStrength) {
        // "x > 0 ? x : 0" also turns NaN ("not a number") into 0, which Math.max would pass on.
        float cost = staminaCost > 0.0F ? staminaCost : 0.0F;
        float held = buffer > 0.0F ? buffer : 0.0F;
        // Stamina that one full Buffer is worth right now.
        float worth = staminaPerFullBuffer * ceStrength;
        if (cost == 0.0F || held == 0.0F || !(worth > 0.0F)) {
            return new Payment(held, cost);
        }
        float covered = Math.min(cost, held * worth);
        float bufferLeft = Math.max(0.0F, held - covered / worth);
        return new Payment(bufferLeft, cost - covered);
    }

    /**
     * True when a player may hold Epic Fight's guard without a weapon (the stand-in in
     * {@link BareHandGuard}). Only a Sorcerer may, and only with nothing in the hand.
     *
     * @param sorcerer the player is a Sorcerer
     * @param unknownToEpicFight Epic Fight has no weapon data for what is held: true for an empty
     *        hand, and also for bread, a torch or any other plain item. False for a weapon of the
     *        "fist" kind that Epic Fight knows, such as the Divergent Fist preset
     * @param mainHandEmpty the main hand holds nothing
     */
    public static boolean mayGuardBareHanded(boolean sorcerer, boolean unknownToEpicFight, boolean mainHandEmpty) {
        if (!sorcerer) {
            return false;
        }
        // A known "fist" weapon counts as bare hands. A plain item in the hand does not, so
        // eating and placing blocks with the right mouse button stay as they are.
        return !unknownToEpicFight || mainHandEmpty;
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
     * Lets a player's Buffer pay for a block and returns the stamina that is left to pay. Changes
     * nothing, and returns the full cost, for a Human and for a Sorcerer who has not opened CE
     * Guard yet.
     */
    public static float payFromBuffer(SorceryData data, float staminaCost, float staminaPerFullBuffer, float ceStrength) {
        if (!data.isSorcerer() || !data.hasCeStep(CeStep.CE_GUARD)) {
            return staminaCost;
        }
        Payment payment = pay(staminaCost, data.getBuffer(), staminaPerFullBuffer, ceStrength);
        data.setBuffer(payment.bufferLeft());
        return payment.staminaCost();
    }

    /**
     * Records the feat and opens the CE Guard step. Returns true only when this call opened the
     * step, so the caller can react once. A Human cannot earn it: the CE track belongs to
     * Sorcerers.
     */
    public static boolean grantFeat(SorceryData data) {
        if (!data.isSorcerer()) {
            return false;
        }
        data.grantFeat(FEAT);
        return data.unlockCeStep(CeStep.CE_GUARD);
    }
}
