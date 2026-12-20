package com.sorcery.epicfightsorcery.ce;

/**
 * The numbers for a charged hit made with a weapon, copied out of the config into plain values,
 * like {@link CeTuning}. A fist needs none of them.
 *
 * @param efficiency             {@code weapon.efficiency}: strength of a charged weapon hit compared with a charged fist hit, 0 to 1
 * @param extraDurabilityLoss    {@code weapon.extraDurabilityLoss}: extra durability the weapon loses on a charged hit
 * @param extraCeCost            {@code weapon.extraCeCost}: cursed energy a weapon takes on top, as a share of what the spent Buffer cost
 * @param unbreakableExtraCeCost {@code weapon.unbreakableExtraCeCost}: the same again for a weapon that cannot lose durability
 */
public record WeaponTuning(
    float efficiency,
    int extraDurabilityLoss,
    float extraCeCost,
    float unbreakableExtraCeCost) {
}
