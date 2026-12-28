package com.sorcery.epicfightsorcery.energy.focus;

/**
 * The numbers for a charged hit made with a weapon, copied out of the config into plain values,
 * like {@link CeTuning}. A fist needs none of them.
 *
 * @param efficiency             {@code efficiency} of the balance profile ({@code core/config/DamageKey}): strength of a charged weapon hit compared with a charged fist hit, 0 to 1
 * @param extraDurabilityLoss    {@code weapon.extraDurabilityLoss}: extra durability the weapon loses on a charged hit
 */
public record WeaponTuning(
    float efficiency,
    int extraDurabilityLoss) {
}
