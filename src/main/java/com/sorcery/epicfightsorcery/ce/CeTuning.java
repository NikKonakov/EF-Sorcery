package com.sorcery.epicfightsorcery.ce;

/**
 * The cursed energy numbers of a server, copied out of the config into plain values.
 * <p>
 * It exists so that {@link CeModel} needs no Minecraft class: the game builds one of these from
 * the config ({@code SorceryConfig.ceTuning()}), a unit test builds one by hand. Each field is
 * one config key, named in its comment.
 *
 * @param armorFreePoints            {@code armor.freePoints}: armor points up to which cursed energy keeps full strength
 * @param armorFullPenaltyPoints     {@code armor.fullPenaltyPoints}: armor points at which the penalty is at its maximum
 * @param armorMaxPenalty            {@code armor.maxPenalty}: share of strength lost at that point, 0 to 1
 * @param gainPerDamageDealt         {@code ceGainOnHitDealt} of the balance profile in use: cursed energy per point of damage dealt
 * @param gainPerDamageTaken         {@code ceGainOnHitTaken} of the balance profile in use: cursed energy per point of damage taken
 * @param regenPerSecond             {@code ce.regenOutOfCombat}: cursed energy per second, out of combat, from the reserve up to the capacity (the slow part)
 * @param fastRegenPerSecond         {@code ce.regenToReserve}: cursed energy per second, out of combat, below the reserve (the fast part)
 * @param capacity                   {@code ce.capacity}: the most cursed energy a Sorcerer can hold
 * @param reserve                    {@code ce.reserve}: the amount cursed energy comes back to fast, out of combat
 * @param focusLeakPerSecond        {@code focus.leakPerSecond}: share of a full Focus lost per second
 * @param chargePerSecondInCombat    {@code focus.chargeSpeedInCombat}: share of a full Focus charged per second in combat
 * @param chargePerSecondOutOfCombat {@code focus.chargeSpeedOutOfCombat}: the same, out of combat
 * @param ceCostOfFullFocus         {@code focus.ceCostFull}: cursed energy it costs to charge an empty Focus to full
 * @param chargedHitDamage           {@code focus.chargedHitDamage}: base of the damage a weapon hit adds when it spends a full Focus; a fist adds none
 */
public record CeTuning(
    int armorFreePoints,
    int armorFullPenaltyPoints,
    float armorMaxPenalty,
    float gainPerDamageDealt,
    float gainPerDamageTaken,
    float regenPerSecond,
    float fastRegenPerSecond,
    float capacity,
    float reserve,
    float focusLeakPerSecond,
    float chargePerSecondInCombat,
    float chargePerSecondOutOfCombat,
    float ceCostOfFullFocus,
    float chargedHitDamage) {

    /** Game ticks in one second. Per-second config values are divided by this for one tick. */
    public static final int TICKS_PER_SECOND = 20;
}
