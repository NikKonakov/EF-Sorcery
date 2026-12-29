package com.sorcery.epicfightsorcery.combat.rules;

import java.util.function.Supplier;
import net.minecraft.world.entity.LivingEntity;

/**
 * The one way to hit somebody in spite of the half second after a hit in which the game lets nothing weaker through: a wave on the floor
 * ({@link FloorWave}), the energy that goes in with or after a fist ({@code combat/divergent/DivergentFist}) and the skills that hurt
 * ({@code energy/skills/Prick}).
 * <p>
 * Epic Fight does the same around its own blows ({@code AttackAnimation}). The time is put back afterwards: such a hit is neither swallowed by it nor
 * starts it, else it would eat the player's own next punch.
 */
public final class ThroughProtection {
    private ThroughProtection() {}

    /** @param hit deals the damage; @return what it answers. The time is back also when another mod throws out of the hit */
    public static <T> T hit(LivingEntity target, Supplier<T> hit) {
        int before = target.invulnerableTime;
        target.invulnerableTime = 0;
        try {
            return hit.get();
        } finally {
            target.invulnerableTime = before;
        }
    }
}
