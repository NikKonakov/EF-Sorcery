package com.sorcery.epicfightsorcery.ce;

/**
 * The numbers for a charged hit made with a weapon, copied out of the config into plain values,
 * like {@link CeTuning}. A fist needs none of them. Until Dec 25 a weapon also took extra cursed energy;
 * that fell away with charging, which gave the Focus its price.
 *
 * @param efficiency             {@code efficiency} of the balance profile ({@code config/DamageKey}): strength of a charged weapon hit compared with a charged fist hit, 0 to 1
 * @param extraDurabilityLoss    {@code weapon.extraDurabilityLoss}: extra durability the weapon loses on a charged hit
 */
public record WeaponTuning(
    float efficiency,
    int extraDurabilityLoss) {
}
