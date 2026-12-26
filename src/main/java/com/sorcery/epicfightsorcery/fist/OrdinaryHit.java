package com.sorcery.epicfightsorcery.fist;

import com.sorcery.epicfightsorcery.fist.FightingStyleRules.HitSlot;
import java.util.Optional;

/**
 * The nine ordinary blows every fighting style has: the four hits of its series, the hit out of a sprint, the hit
 * in the air, the counter after a parry or a dodge, the Punish out of the raised guard and the Zone out of a block. Each has a damage of its own for every style
 * ({@code config/DamageKey}).
 * <p>
 * Plain Java without a Minecraft import.
 */
public enum OrdinaryHit {
    HIT_1("hit1", 1.0),
    HIT_2("hit2", 1.0),
    HIT_3("hit3", 1.0),
    /** The last of the series: the one that pushes. */
    HIT_4("hit4", 1.0),
    /** A tenth more than a punch: the number Epic Fight has for every attack out of a sprint. */
    SPRINT("sprintHit", 1.1),
    /** Half as much again: the number Epic Fight has for every attack in the air. */
    AIR("airHit", 1.5),
    COUNTER("counter", 1.0),
    /** Quick and safe, the guard stays up: a third of a punch (the author, Dec 26). */
    PUNISH("punish", 0.33),
    /** For everybody around him. A way out and no attack: half a punch (the author, Dec 26: small damage). */
    ZONE("zone", 0.5);

    private final String key;
    private final double defaultDamage;

    OrdinaryHit(String key, double defaultDamage) {
        this.key = key;
        this.defaultDamage = defaultDamage;
    }

    /** Its name in the config. */
    public String key() {
        return key;
    }

    /** What a new config file starts with, in plain punches, unless the style says otherwise ({@code config/DamageKey}). */
    public double defaultDamage() {
        return defaultDamage;
    }

    /**
     * Which hit stands at this place of a combo list of Epic Fight's (the series, then the hit out of a sprint, then
     * the one in the air). Empty for a place outside the list. The last three stand in no list.
     */
    public static Optional<OrdinaryHit> at(int index, int comboListSize) {
        HitSlot slot = FightingStyleRules.slotOf(index, comboListSize);
        if (slot == null) {
            return Optional.empty();
        }
        return Optional.of(switch (slot) {
            case DASH -> SPRINT;
            case AIR -> AIR;
            // A series longer than four would go on with the number of its last hit.
            case GROUND -> values()[Math.min(index, HIT_4.ordinal())];
        });
    }
}
