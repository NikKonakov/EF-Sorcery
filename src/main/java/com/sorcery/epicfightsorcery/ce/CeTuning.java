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
 * @param gainPerDamageDealt         {@code ce.gainOnHitDealt}: cursed energy per point of damage dealt
 * @param gainPerDamageTaken         {@code ce.gainOnHitTaken}: cursed energy per point of damage taken
 * @param regenPerSecond             {@code ce.regenOutOfCombat}: cursed energy per second, out of combat, below the reserve
 * @param capacity                   {@code ce.capacity}: the most cursed energy a Sorcerer can hold
 * @param reserve                    {@code ce.reserve}: the amount cursed energy regenerates back to out of combat
 * @param bufferLeakPerSecond        {@code buffer.leakPerSecond}: share of a full Buffer lost per second
 * @param chargePerSecondInCombat    {@code buffer.chargeSpeedInCombat}: share of a full Buffer charged per second in combat
 * @param chargePerSecondOutOfCombat {@code buffer.chargeSpeedOutOfCombat}: the same, out of combat
 * @param ceCostOfFullBuffer         {@code buffer.ceCostFull}: cursed energy it costs to charge an empty Buffer to full
 * @param chargedHitBonus            {@code buffer.chargedHitBonus}: extra damage of a hit that spends a full Buffer; 1.0 means +100%
 */
public record CeTuning(
    int armorFreePoints,
    int armorFullPenaltyPoints,
    float armorMaxPenalty,
    float gainPerDamageDealt,
    float gainPerDamageTaken,
    float regenPerSecond,
    float capacity,
    float reserve,
    float bufferLeakPerSecond,
    float chargePerSecondInCombat,
    float chargePerSecondOutOfCombat,
    float ceCostOfFullBuffer,
    float chargedHitBonus) {

    /** Game ticks in one second. Per-second config values are divided by this for one tick. */
    public static final int TICKS_PER_SECOND = 20;
}
